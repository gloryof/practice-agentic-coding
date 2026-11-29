"""再現用の能動検査が未完了を成功扱いせず、値を出力しないことを確認する。"""

from contextlib import ExitStack, redirect_stdout
import io
import unittest
from unittest.mock import patch

import action_metadata_review as review


class ActionMetadataReviewTest(unittest.TestCase):
    def run_scan(self, state="FINISHED", requests=51):
        exclusions = iter(([{"name": "metadata"}], []))

        def control(component, operation, action, **parameters):
            if action == "excludedParams":
                return {"excludedParams": next(exclusions)}
            if action == "context":
                return {"context": {"id": "context-id"}}
            if action == "scan":
                self.assertEqual(parameters["contextId"], "context-id")
                return {"scan": "1"}
            if action == "scans":
                return {"scans": [{"id": "1", "state": state, "reqCount": str(requests)}]}
            if action == "alerts":
                return {"alerts": [{"pluginId": "40018", "risk": "High", "param": "$ACTION_1:0",
                                    "attack": "synthetic-sensitive-input", "messageId": "2"}]}
            if action == "message":
                return {"message": {"responseHeader": "HTTP/1.1 500 Internal Server Error\r\nConnection: close",
                                    "responseBody": "Internal Server Error"}}
            return {}

        output = io.StringIO()
        with ExitStack() as stack:
            zap = stack.enter_context(patch.object(review.scan, "zap", side_effect=control))
            stack.enter_context(patch.object(review.scan, "get_form", return_value={"fields": []}))
            stack.enter_context(patch.object(review.runtime, "submit", return_value=(303, "", "")))
            stack.enter_context(patch.object(review.scan, "message", return_value=(200, "", "")))
            stack.enter_context(patch.object(review.scan, "wait_scan"))
            stack.enter_context(patch.object(review.scan, "verify_sender"))
            stack.enter_context(patch.object(review.scan, "passive_wait"))
            stack.enter_context(redirect_stdout(output))
            result = review.review()
        return result, zap, output.getvalue()

    def test_candidates_remain_findings_and_values_are_not_printed(self):
        result, control, output = self.run_scan()
        self.assertEqual(result, 1)
        self.assertNotIn("synthetic-sensitive-input", output)
        self.assertIn('"parameter_is_action_metadata": true', output)
        control.assert_any_call("ascan", "action", "disableAllScanners", scanPolicyName="action-metadata-review")
        control.assert_any_call("ascan", "action", "enableScanners", ids="40018,30001", scanPolicyName="action-metadata-review")

    def test_stopped_or_empty_scan_is_incomplete(self):
        for state, requests in (("STOPPED", 51), ("FINISHED", 0)):
            with self.subTest(state=state, requests=requests):
                with self.assertRaises(review.scan.ScanFailure):
                    self.run_scan(state, requests)

    def test_replay_accepts_rejection_but_not_unclassified_server_errors(self):
        form = {"action": "", "fields": [("$ACTION_1:0", "signed")]}
        responses = [(303, "", "")] + [(500, "", "Internal Server Error")] * 9
        responses += [(400, "", "Bad Request")] * 3 + [(200, "", "")]
        with patch.object(review.scan, "get_form", return_value=form), \
             patch.object(review.runtime, "submit", side_effect=responses), \
             patch.object(review.scan, "message", return_value=(200, "", "")), redirect_stdout(io.StringIO()):
            self.assertEqual(review.replay(), 0)
        with patch.object(review.scan, "get_form", return_value=form), \
             patch.object(review.runtime, "submit", side_effect=[(303, "", ""), (500, "", "unclassified")]):
            with self.assertRaises(review.scan.ScanFailure):
                review.replay()


if __name__ == "__main__":
    unittest.main()
