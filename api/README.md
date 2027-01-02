# API ローカルセットアップ

## 目的
- 本ドキュメントは、APIをローカルで起動して疎通確認する手順を定義する。
- 本ドキュメントは、API テストを Testcontainers で実行するためのローカル事前準備を定義する。
- 特に Rancher Desktop 利用時の前提設定を示す。

## ローカル起動
リポジトリルートで次を実行する。

```bash
./.codex/skills/run-api-e2e/scripts/run.sh start
```

このコマンドはローカルの`agentic`データベースを削除して再作成し、migrationと標準seedを適用してからAPIを起動する。  
既存のローカルデータを残す必要がある場合は実行しない。

### 起動後のURL
- APIベースURL: `http://localhost:8080`
- health: `http://localhost:8080/actuator/health`

APIを停止する場合は起動中のターミナルで`Ctrl-C`を入力する。  
その後、PostgreSQLコンテナとローカルデータを削除する場合は、リポジトリルートの別ターミナルで次を実行する。

```bash
./.codex/skills/run-api-e2e/scripts/run.sh stop
```

## macOS で Rancher Desktop を使う場合

Docker CLI を利用できる状態にし、Rancher Desktop のコンテナエンジンを `moby`、仮想マシンの種類を `VZ` に設定する。  
Rancher Desktop の起動後に `rdctl info --field ip-address` を実行し、VM の IP アドレスが表示されることを確認する。  
IP アドレスを取得できない場合は、Rancher Desktop で VM の稼働状態を確認し、起動が完了してから再実行する。

ターミナルから API テストを実行する場合は、[Rancher Desktop の公式手順](https://docs.rancherdesktop.io/how-to-guides/using-testcontainers/)に沿って `~/.zshrc` に次を追加する。

```zsh
export DOCKER_HOST="unix://$HOME/.rd/docker.sock"
export TESTCONTAINERS_DOCKER_SOCKET_OVERRIDE=/var/run/docker.sock
export TESTCONTAINERS_HOST_OVERRIDE="$(rdctl info --field ip-address)"
```

新しいターミナルで `docker --host "$DOCKER_HOST" version` を実行し、サーバーのバージョンが表示されることを確認する。

### TAKT から API を検査する場合

TAKT 0.83.0 の検査コマンドには、起動元のシェルで設定した上記の環境変数が渡らない。  
TAKT の API 検査では標準の Docker ソケットを利用するため、TAKT を起動する環境で次を実行し、サーバーのバージョンが表示されることを確認する。

```bash
docker --host unix:///var/run/docker.sock version
```

標準ソケットが存在しない場合は、Rancher Desktop の [Administrative Access](https://docs.rancherdesktop.io/ui/preferences/application/general/#administrative-access) を有効にすると、Rancher Desktop が標準パスにソケットを用意する。

## 実行例
- リポジトリルートからAPI全体を検証:
  - `./api/scripts/run-api-check.sh`
- リポジトリルートから通常実行:
  - `./api/scripts/run-api-tests.sh`
- リポジトリルートから対象を限定して実行:
  - `./api/scripts/run-api-tests.sh --tests jp.glory.practice.agentic.auth.command.domain.model.EmailTest`
  - `./api/scripts/run-api-tests.sh --tests '*RepositoryTest'`

テスト用ラッパーはAPIの`test`タスクだけを実行し、`--tests`以外の追加引数を拒否する。  
既存の`./scripts/run-api-tests.sh`は互換用の入口として維持する。  
`check`と`test`の出力は`work/logs/api/`へ保存し、端末には結果とログパスだけを表示する。  
`ktlintFormat`、`bootRun`、Flywayなど、他のGradleタスクは従来どおり目的に応じて直接実行する。

## トラブルシュート
- `Could not find a valid Docker environment` が表示された場合は、実行経路に対応する上記の `docker --host … version` でソケットへの接続を確認する。
- `~/.testcontainers.properties` に `docker.host=...` が残っている場合は削除する。
