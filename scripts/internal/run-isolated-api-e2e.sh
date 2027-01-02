#!/usr/bin/env bash

set -euo pipefail

root="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
api="${root}/api"
gradle=("${api}/gradlew" -p "${api}" --console=plain)
image="$(docker compose -f "${api}/docker-compose.yml" config --images)"
scratch="$(mktemp -d)"
container=""
api_pid=""

cleanup() {
    local status=$?
    trap - EXIT
    if [[ -n "${api_pid}" ]]; then
        kill "${api_pid}" 2>/dev/null || true
        wait "${api_pid}" 2>/dev/null || true
    fi
    if [[ -f "${scratch}/api.log" && "${status}" -ne 0 ]]; then
        cat "${scratch}/api.log" >&2
    fi
    if [[ -n "${container}" ]]; then
        docker rm -fv "${container}" || status=1
    fi
    rm -rf "${scratch}"
    exit "${status}"
}
trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM

container="$(docker run -d -p 127.0.0.1::5432 \
    -e POSTGRES_DB=e2e -e POSTGRES_USER=e2e -e POSTGRES_PASSWORD=e2e "${image}")"
db_address="$(docker port "${container}" 5432/tcp)"
export FLYWAY_URL="jdbc:postgresql://${db_address}/e2e"
export FLYWAY_USER=e2e FLYWAY_PASSWORD=e2e
export SPRING_DATASOURCE_URL="${FLYWAY_URL}" SPRING_DATASOURCE_USERNAME=e2e SPRING_DATASOURCE_PASSWORD=e2e

for ((attempt = 1; attempt <= 60; attempt++)); do
    if docker exec "${container}" pg_isready -h 127.0.0.1 -U e2e -d e2e; then
        break
    fi
    if [[ "${attempt}" -eq 60 ]]; then
        docker logs "${container}" >&2
        exit 1
    fi
    sleep 1
done
"${gradle[@]}" flywayMigrate bootJar
docker exec -i "${container}" psql -v ON_ERROR_STOP=1 -U e2e -d e2e < "${api}/scripts/db/book_item_data.sql"

set -- "${api}"/build/libs/*.jar
boot_jar=""
for jar in "$@"; do
    if [[ -f "${jar}" && "${jar}" != *-plain.jar ]]; then
        if [[ -n "${boot_jar}" ]]; then
            printf '実行可能な API JAR を一意に特定できません。\n' >&2
            exit 1
        fi
        boot_jar="${jar}"
    fi
done
[[ -n "${boot_jar}" ]]
java -jar "${boot_jar}" --server.address=127.0.0.1 --server.port=0 > "${scratch}/api.log" 2>&1 &
api_pid=$!

for ((attempt = 1; attempt <= 60; attempt++)); do
    kill -0 "${api_pid}"
    port="$(sed -nE 's/.*Tomcat started on port ([0-9]+).*/\1/p' "${scratch}/api.log" | tail -n 1)"
    if [[ -n "${port}" ]] && curl -fsS --max-time 2 "http://127.0.0.1:${port}/actuator/health" | grep -q '"status":"UP"'; then
        API_BASE_URL="http://127.0.0.1:${port}" "${gradle[@]}" e2eTest --rerun-tasks
        exit 0
    fi
    sleep 1
done
printf 'API のヘルスチェックがタイムアウトしました。\n' >&2
exit 1
