"""署名済みAction情報を含めて過去の能動検査2ルールを再確認する。"""

import json
import secrets
import statistics
import sys
import time

import registration_error_review as runtime
import zap_scan as scan

STAGE = "startup"


def replay():
    password = secrets.token_urlsafe(24) + "Aa1!"
    values = {"email": "replay-" + secrets.token_hex(12) + "@example.com", "password": password}
    form = scan.get_form("/register", "email")
    status, _, _ = runtime.submit(form, values, scan.BFF)
    if status != 303:
        raise scan.ScanFailure("再送対照の登録が成立しない")
    keys = [key for key, _ in form["fields"] if key.startswith("$ACTION_") and key.endswith(":0")]
    if len(keys) != 1:
        raise scan.ScanFailure("Action情報を特定できない")
    key = keys[0]
    original = dict(form["fields"])[key]
    cases = {"invalid_serialization": original + "invalid",
             "boolean_true": original + "' AND 1=1 -- ",
             "boolean_false": original + "' AND 1=2 -- ",
             "oversized_metadata": "a" * 2100}
    bodies = []
    for label, replacement in cases.items():
        elapsed = []
        statuses = []
        selected = {"action": "", "fields": [(name, replacement if name == key else value)
                                               for name, value in form["fields"]]}
        for _ in range(3):
            start = time.monotonic()
            status, _, body = runtime.submit(selected, values, scan.BFF)
            elapsed.append((time.monotonic() - start) * 1000)
            classified = runtime.classify_response(status, body, password)
            if status not in (400, 500) or classified["internal_detail"] or classified["password_exposed"]:
                raise scan.ScanFailure("再送応答の追加評価が必要")
            if status == 500:
                if not classified["generic_500"]:
                    raise scan.ScanFailure("汎用応答以外の500は追加評価が必要")
                bodies.append(body)
            statuses.append(status)
            if scan.message("GET", scan.BFF + "/register")[0] != 200:
                raise scan.ScanFailure("再送後のBFF応答が不正")
        print("Action再送: " + json.dumps({"case": label, "statuses": statuses,
              "median_ms": round(statistics.median(elapsed), 2), "health_ok": True}), flush=True)
    if runtime.submit(form, values, scan.BFF)[0] != 200:
        raise scan.ScanFailure("再送後の正常なActionが成立しない")
    print("Action再送: " + json.dumps({"generic_500_bodies_equal": len(set(bodies)) == 1,
          "valid_actions_completed": 2}), flush=True)
    return 0

def review():
    global STAGE
    STAGE = "remove_exclusions"
    excluded = scan.zap("ascan", "view", "excludedParams")["excludedParams"]
    for index in reversed(range(len(excluded))):
        scan.zap("ascan", "action", "removeExcludedParam", idx=index)
    if scan.zap("ascan", "view", "excludedParams")["excludedParams"]:
        raise scan.ScanFailure("再現用検査の除外解除に失敗")
    policy = "action-metadata-review"
    STAGE = "configure_policy"
    scan.zap("ascan", "action", "addScanPolicy", scanPolicyName=policy)
    scan.zap("ascan", "action", "disableAllScanners", scanPolicyName=policy)
    scan.zap("ascan", "action", "enableScanners", ids="40018,30001", scanPolicyName=policy)
    for rule in ("40018", "30001"):
        scan.zap("ascan", "action", "setScannerAttackStrength", id=rule, attackStrength="LOW", scanPolicyName=policy)
        scan.zap("ascan", "action", "setScannerAlertThreshold", id=rule, alertThreshold="MEDIUM", scanPolicyName=policy)
    password = secrets.token_urlsafe(24) + "Aa1!"
    email = "metadata-" + secrets.token_hex(12) + "@example.com"
    form = scan.get_form("/register", "email")
    STAGE = "seed_form"
    status, _, _ = runtime.submit(form, {"email": email, "password": password}, scan.BFF)
    if status != 303:
        raise scan.ScanFailure("登録の対照要求が成立しない")
    scan.zap("core", "action", "deleteAllAlerts")
    STAGE = "active_scan"
    context_id = scan.zap("context", "view", "context", contextName="BFF")["context"]["id"]
    scan_id = scan.zap("ascan", "action", "scan", contextId=context_id,
                       recurse="true", inScopeOnly="true", scanPolicyName=policy)["scan"]
    scan.wait_scan("ascan", scan_id)
    STAGE = "verify_completion"
    scans = scan.zap("ascan", "view", "scans")["scans"]
    result = next(item for item in scans if item["id"] == scan_id)
    if result.get("state") != "FINISHED" or int(result.get("reqCount", "0")) == 0:
        raise scan.ScanFailure("能動検査が未完了")
    scan.verify_sender()
    scan.passive_wait()
    alerts = scan.zap("core", "view", "alerts", baseurl=scan.BFF, start=0, count=10000)["alerts"]
    selected = [alert for alert in alerts if alert["pluginId"] in ("40018", "30001")]
    print("Action能動検査: " + json.dumps({"completed": True, "requests": int(result["reqCount"]),
          "alerts": [{"rule": alert["pluginId"], "risk": alert["risk"],
                      "parameter_is_action_metadata": alert.get("param", "").startswith("$ACTION")}
                     for alert in selected]}), flush=True)
    for alert in selected:
        # 生の要求・攻撃値・検出本文は端末へ出さない。
        details = scan.zap("core", "view", "message", id=alert["messageId"])["message"]
        header = details["responseHeader"]
        status = int(header.split()[1])
        body = details["responseBody"]
        print("候補応答: " + json.dumps({"rule": alert["pluginId"], "status": status,
              "generic_500": status == 500 and body.strip() == "Internal Server Error",
              "connection_close": "connection: close" in header.lower()}), flush=True)
    health_status, _, _ = scan.message("GET", scan.BFF + "/register")
    if health_status != 200:
        raise scan.ScanFailure("検査後のBFF応答が不正")
    print("Action能動検査: 検査後のBFF正常応答を確認", flush=True)
    return 1 if selected else 0


if __name__ == "__main__":
    try:
        replay_only = sys.argv[1:] == ["--replay-only"]
        if sys.argv[1:] and not replay_only:
            raise scan.ScanFailure("不正な引数")
        if replay_only:
            sys.argv = sys.argv[:1]
        sys.exit(runtime.main(review_callback=replay if replay_only else review, seconds=900))
    except (Exception, KeyboardInterrupt) as error:
        known_codes = ("url_not_found", "url_not_in_scope", "bad_action", "bad_parameter", "does_not_exist")
        code = next((value for value in known_codes if value in str(error)), "unclassified")
        print(f"Action能動検査: 失敗・未完了 stage={STAGE} code={code}（通信本文は非表示）", flush=True)
        sys.exit(2)
