package jp.glory.practice.agentic.shared.spring

import io.mockk.every
import io.mockk.mockk
import io.mockk.verifyOrder
import org.apache.catalina.Valve
import org.apache.catalina.connector.Request
import org.apache.catalina.connector.Response
import kotlin.test.Test

class SecurityHeadersValveTest {
    @Test
    fun `given request when invoking then sets security headers before downstream processing`() {
        val request = mockk<Request>()
        val response = mockk<Response>(relaxed = true)
        val downstream = mockk<Valve>()
        every { downstream.invoke(request, response) } returns Unit
        val valve = SecurityHeadersValve()
        valve.next = downstream

        valve.invoke(request, response)

        verifyOrder {
            response.setHeader("X-Content-Type-Options", "nosniff")
            response.setHeader("Content-Security-Policy", "default-src 'none'; frame-ancestors 'none'; base-uri 'none'")
            downstream.invoke(request, response)
        }
    }
}
