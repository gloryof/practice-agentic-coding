package jp.glory.practice.agentic.shared.spring

import ch.qos.logback.classic.Logger
import ch.qos.logback.classic.spi.ILoggingEvent
import ch.qos.logback.core.read.ListAppender
import jakarta.servlet.FilterChain
import org.junit.jupiter.api.Nested
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.NullAndEmptySource
import org.junit.jupiter.params.provider.ValueSource
import org.slf4j.LoggerFactory
import org.slf4j.MDC
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import java.util.UUID
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TraceIdFilterTest {
    @AfterTest
    fun tearDown() {
        MDC.remove(TraceIdFilter.TRACE_ID_MDC_KEY)
    }

    @Nested
    inner class DoFilter {
        @ParameterizedTest
        @ValueSource(strings = ["12345678-1234-1234-1234-123456789abc", "ABCDEF12-ABCD-ABCD-ABCD-ABCDEF123456"])
        fun `given UUID header when filtering then preserves ID in response and MDC`(traceId: String) {
            val request = MockHttpServletRequest()
            request.addHeader(TraceIdFilter.TRACE_ID_HEADER, traceId)
            val response = MockHttpServletResponse()
            val chain =
                FilterChain { _, _ ->
                    assertEquals(traceId, MDC.get(TraceIdFilter.TRACE_ID_MDC_KEY))
                    assertEquals(traceId, response.getHeader(TraceIdFilter.TRACE_ID_HEADER))
                }

            TraceIdFilter(TraceIdValidator()).doFilter(request, response, chain)

            assertEquals(traceId, response.getHeader(TraceIdFilter.TRACE_ID_HEADER))
            assertNull(MDC.get(TraceIdFilter.TRACE_ID_MDC_KEY))
        }

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(
            strings = [
                " ", "reader@example.com", "trace\r\nforged", "12345678123412341234123456789abc",
                "12345678-1234-1234-1234-123456789abg", "12345678-1234-1234-1234-123456789abc ",
            ],
        )
        fun `given invalid header when filtering then uses generated UUID for errors and response`(input: String?) {
            verifyReplacement(input)
        }

        @Test
        fun `given oversized header when filtering then replaces it before handling`() {
            verifyReplacement("a".repeat(8192))
        }

        @Test
        fun `given email header when error is logged then logs replacement without external value`() {
            val logger = LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME) as Logger
            val appender = ListAppender<ILoggingEvent>()
            appender.start()
            logger.addAppender(appender)
            try {
                verifyReplacement("reader@example.com")

                assertTrue(appender.list.any { it.formattedMessage.contains("traceId=") })
                assertFalse(appender.list.any { it.formattedMessage.contains("reader@example.com") })
            } finally {
                logger.detachAppender(appender)
                appender.stop()
            }
        }

        @Test
        fun `given downstream exception when filtering then clears MDC and propagates exception`() {
            val response = MockHttpServletResponse()
            val failure = IllegalStateException("synthetic failure")
            val chain =
                FilterChain { _, _ ->
                    assertEquals(response.getHeader(TraceIdFilter.TRACE_ID_HEADER), MDC.get(TraceIdFilter.TRACE_ID_MDC_KEY))
                    throw failure
                }

            assertEquals(
                failure,
                assertFailsWith<IllegalStateException> {
                    TraceIdFilter(TraceIdValidator()).doFilter(MockHttpServletRequest(), response, chain)
                },
            )
            assertNull(MDC.get(TraceIdFilter.TRACE_ID_MDC_KEY))
        }

        private fun verifyReplacement(input: String?) {
            val request = MockHttpServletRequest()
            if (input != null) request.addHeader(TraceIdFilter.TRACE_ID_HEADER, input)
            val response = MockHttpServletResponse()
            var invoked = false
            val chain =
                FilterChain { _, _ ->
                    invoked = true
                    val traceId = assertNotNull(response.getHeader(TraceIdFilter.TRACE_ID_HEADER))
                    assertEquals(traceId, UUID.fromString(traceId).toString())
                    assertNotEquals(input, traceId)
                    assertEquals(traceId, MDC.get(TraceIdFilter.TRACE_ID_MDC_KEY))
                    val error = GlobalExceptionHandler().handleUnexpectedException(IllegalStateException(), request)
                    assertEquals(traceId, error.body?.traceId)
                }

            TraceIdFilter(TraceIdValidator()).doFilter(request, response, chain)

            assertEquals(true, invoked)
            assertNull(MDC.get(TraceIdFilter.TRACE_ID_MDC_KEY))
        }
    }
}
