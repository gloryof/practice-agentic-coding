package jp.glory.practice.agentic.shared.spring

import org.apache.catalina.connector.Request
import org.apache.catalina.connector.Response
import org.apache.catalina.valves.ValveBase

class SecurityHeadersValve : ValveBase(true) {
    override fun invoke(
        request: Request,
        response: Response,
    ) {
        response.setHeader("X-Content-Type-Options", "nosniff")
        response.setHeader("Content-Security-Policy", "default-src 'none'; frame-ancestors 'none'; base-uri 'none'")
        next.invoke(request, response)
    }
}
