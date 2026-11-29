package jp.glory.practice.agentic.e2e.security

import io.restassured.RestAssured.given
import org.hamcrest.Matchers.equalTo
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class SecurityHeadersE2ETest {
    @ParameterizedTest
    @CsvSource("/actuator/health,200", "/api/v1/book-items,401", "/api/v1/%00,400")
    fun `given normal or rejected request when responding then includes security headers`(
        path: String,
        status: Int,
    ) {
        given()
            .baseUri(System.getenv("API_BASE_URL") ?: "http://localhost:8080")
            .urlEncodingEnabled(false)
            .disableCsrf()
            .get(path)
            .then()
            .statusCode(status)
            .header("X-Content-Type-Options", equalTo("nosniff"))
            .header("Content-Security-Policy", equalTo("default-src 'none'; frame-ancestors 'none'; base-uri 'none'"))
    }
}
