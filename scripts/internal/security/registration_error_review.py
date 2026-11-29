"""固定ZAPで登録応答を評価する。通信本文・資格情報・検出文字列は出力しない。"""

from pathlib import Path
import json
import os
import re
import secrets
import subprocess
import sys
import tempfile
import time

import requests

import zap_scan as scan


def classify_response(status, body, password):
    return {
        "status": status,
        "generic_500": status == 500 and body.strip() == "Internal Server Error",
        "internal_detail": bool(re.search(
            r"node:internal|node_modules/|/(?:Users|home|workspace)/|"
            r"\bat [\w.$<>]+\([^\n]+:\d+:\d+\)|java\.[\w.]+Exception", body)),
        "password_exposed": password in body,
    }


def submit(form, values, origin):
    fields = [(key, values.get(key, value)) for key, value in form["fields"]]
    fields.extend((key, value) for key, value in values.items() if key not in dict(fields))
    boundary = "review-" + secrets.token_hex(16)
    body = "".join(f'--{boundary}\r\nContent-Disposition: form-data; name="{key}"\r\n\r\n{value}\r\n'
                   for key, value in fields) + f"--{boundary}--\r\n"
    headers = {"Content-Type": f"multipart/form-data; boundary={boundary}"}
    if origin is not None:
        headers["Origin"] = origin
    return scan.message("POST", scan.BFF + "/register", body, headers)


def review(baseline=False):
    password = secrets.token_urlsafe(24) + "Aa1!"
    values = {"email": "review-" + secrets.token_hex(12) + "@example.com", "password": password}
    form = scan.get_form("/register", "email")
    status, _, _ = submit(form, values, scan.BFF)
    if status != 303:
        raise scan.ScanFailure("対照の登録成功を確認できない")
    bound_keys = [key for key, _ in form["fields"] if key.startswith("$ACTION_") and key.endswith(":0")]
    if len(bound_keys) != 1:
        raise scan.ScanFailure("署名済みAction情報を特定できない")
    malformed = {"action": "", "fields": [
        (key, "{}" if key == bound_keys[0] else value) for key, value in form["fields"]]}
    cases = [
        ("invalid_origin", form, values, "http://invalid.example", {500} if baseline else {403}),
        ("missing_origin", form, values, None, {200} if baseline else {403}),
        ("invalid_input", form, {"email": "", "password": ""}, scan.BFF, {200}),
        ("duplicate_registration", form, values, scan.BFF, {200}),
        ("malformed_action_metadata", malformed, values, scan.BFF, {400, 500}),
    ]
    findings = False
    for label, selected_form, selected_values, origin, expected in cases:
        scan.zap("core", "action", "deleteAllAlerts")
        status, _, body = submit(selected_form, selected_values, origin)
        if status not in expected:
            raise scan.ScanFailure("登録応答の期待状態と一致しない: " + label)
        result = classify_response(status, body, password)
        scan.passive_wait()
        alerts = scan.zap("core", "view", "alerts", baseurl=scan.BFF, start=0, count=10000)["alerts"]
        result["case"] = label
        result["variant"] = "before_origin_guard" if baseline else "current"
        result["alerts"] = [{"rule": alert["pluginId"], "risk": alert["risk"],
                             "evidence_is_generic": alert.get("evidence", "").strip() in
                             ("Internal Server Error", "HTTP/1.1 500 Internal Server Error")}
                            for alert in alerts if alert["pluginId"] in ("10023", "90022")]
        findings |= bool(result["alerts"])
        print("登録応答評価: " + json.dumps(result), flush=True)
        if result["internal_detail"] or result["password_exposed"]:
            raise scan.ScanFailure("登録応答に情報露出の候補がある（値は非表示）")
        if status == 500 and not result["generic_500"]:
            raise scan.ScanFailure("汎用応答以外の500は追加評価が必要（値は非表示）")
    return 1 if findings else 0


def main(review_callback=None, seconds=300):
    os.umask(0o077)
    baseline = sys.argv[1:] == ["--baseline-port-13000"]
    if sys.argv[1:] and not baseline:
        raise scan.ScanFailure("不正な引数")
    if baseline:
        scan.BFF = "http://host.docker.internal:13000"
    scan.DEADLINE = time.monotonic() + seconds
    with tempfile.TemporaryDirectory(prefix="registration-review-") as directory:
        with (Path(directory) / "zap.log").open("w") as log:
            process = subprocess.Popen([
                "/zap/zap.sh", "-daemon", "-host", "127.0.0.1", "-port", "8090",
                "-dir", directory, "-config", "api.disablekey=true",
                "-config", "start.checkForUpdates=false", "-config", "start.checkAddonUpdates=false",
                "-config", "start.installAddonUpdates=false", "-config", "start.installScannerRules=false",
            ], stdout=log, stderr=log)
            try:
                for _ in range(180):
                    if process.poll() is not None:
                        raise scan.ScanFailure("ZAP起動失敗")
                    try:
                        if requests.get(scan.ZAP + "/JSON/core/view/version/", timeout=1).status_code == 200:
                            break
                    except requests.RequestException:
                        pass
                    time.sleep(0.5)
                else:
                    raise scan.ScanFailure("ZAP起動未完了")
                scan.setup_zap()
                if baseline:
                    # 旧版比較だけに使う固定ポート。通常の検査入口の制限は変更しない。
                    scan.zap("script", "action", "disable", scriptName="security-sender")
                return review_callback() if review_callback else review(baseline)
            finally:
                process.terminate()
                try:
                    process.wait(timeout=10)
                except subprocess.TimeoutExpired:
                    process.kill()
                    process.wait()


if __name__ == "__main__":
    try:
        sys.exit(main())
    except (Exception, KeyboardInterrupt):
        print("登録応答評価: 失敗・未完了（本文・資格情報は非表示）", flush=True)
        sys.exit(2)
