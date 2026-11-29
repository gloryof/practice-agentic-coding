package jp.glory.practice.agentic.shared.spring

import org.junit.jupiter.api.Nested
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TraceIdValidatorTest {
    @Nested
    inner class IsValid {
        @ParameterizedTest
        @ValueSource(strings = ["12345678-1234-1234-1234-123456789abc", "ABCDEF12-ABCD-ABCD-ABCD-ABCDEF123456"])
        fun `given UUID when validating then accepts either hex letter case`(traceId: String) {
            assertTrue(TraceIdValidator().isValid(traceId))
        }

        @ParameterizedTest
        @ValueSource(
            strings = [
                "", " ", "reader@example.com", "trace\r\nforged", "12345678123412341234123456789abc",
                "12345678-1234-1234-1234-123456789abg", "12345678-1234-1234-1234-123456789ab",
                "12345678-1234-1234-1234-123456789abcd", "12345678-1234-1234-1234-123456789abc ",
                "１２３４５６７８-1234-1234-1234-123456789abc",
            ],
        )
        fun `given invalid format or length when validating then rejects ID`(traceId: String) {
            assertFalse(TraceIdValidator().isValid(traceId))
        }

        @Test
        fun `given oversized ID when validating then rejects ID`() {
            assertFalse(TraceIdValidator().isValid("a".repeat(8192)))
        }
    }
}
