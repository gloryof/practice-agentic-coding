"""登録応答評価が本文を出力せず漏洩候補を識別することを確認する。"""

import json
import io
import unittest
from contextlib import redirect_stdout
from unittest.mock import patch

import registration_error_review as review
from registration_error_review import classify_response


class RegistrationErrorReviewTest(unittest.TestCase):
    def test_generic_500_is_distinguished_from_internal_details(self):
        result = classify_response(500, "Internal Server Error", "synthetic-password")
        self.assertTrue(result["generic_500"])
        self.assertFalse(result["internal_detail"])
        self.assertFalse(result["password_exposed"])

    def test_internal_stack_and_password_are_detected_without_returning_values(self):
        body = "at synthetic.store (node_modules/synthetic/store.js:1:2) synthetic-password"
        result = classify_response(500, body, "synthetic-password")
        self.assertFalse(result["generic_500"])
        self.assertTrue(result["internal_detail"])
        self.assertTrue(result["password_exposed"])
        self.assertNotIn("synthetic-password", json.dumps(result))
        self.assertNotIn("store.js", json.dumps(result))

    def test_expected_validation_page_is_not_an_internal_error(self):
        result = classify_response(200, "入力内容を確認してください", "synthetic-password")
        self.assertFalse(result["generic_500"])
        self.assertFalse(result["internal_detail"])
        self.assertFalse(result["password_exposed"])

    def test_unclassified_500_is_incomplete_without_printing_body(self):
        form = {"fields": [("$ACTION_1:0", "signed")], "action": ""}
        output = io.StringIO()
        with patch.object(review.scan, "get_form", return_value=form), \
             patch.object(review, "submit", side_effect=[(303, "", ""), (500, "", "unclassified-sensitive-body")]), \
             patch.object(review.scan, "zap", return_value={"alerts": []}), \
             patch.object(review.scan, "passive_wait"), redirect_stdout(output):
            with self.assertRaises(review.scan.ScanFailure):
                review.review(baseline=True)
        self.assertNotIn("unclassified-sensitive-body", output.getvalue())


if __name__ == "__main__":
    unittest.main()
