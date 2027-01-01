package jp.glory.practice.agentic.shared.auth

import org.junit.jupiter.api.Nested
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AccessTokenSessionTest {
    @Nested
    inner class IsActive {
        private val now = Instant.parse("2027-01-01T00:00:00Z")
        private val clock = Clock.fixed(now, ZoneOffset.UTC)

        @Test
        fun `given no session when checking activity then it is inactive`() {
            val session: AccessTokenSession? = null

            assertFalse(session.isActive(clock))
        }

        @Test
        fun `given a session before expiration when checking activity then it is active`() {
            val session = AccessTokenSession("token", "reader", now.plusNanos(1))

            assertTrue(session.isActive(clock))
        }

        @Test
        fun `given a session at expiration when checking activity then it is inactive`() {
            val session = AccessTokenSession("token", "reader", now)

            assertFalse(session.isActive(clock))
        }
    }

    @Nested
    inner class IsExpiredAt {
        private val expiresAt = Instant.parse("2027-01-01T00:00:00Z")
        private val session = AccessTokenSession("token", "reader", expiresAt)

        @Test
        fun `given a time before expiration when checking the session then it is active`() {
            assertFalse(session.isExpiredAt(expiresAt.minusNanos(1)))
        }

        @Test
        fun `given the expiration time when checking the session then it is expired`() {
            assertTrue(session.isExpiredAt(expiresAt))
        }

        @Test
        fun `given a time after expiration when checking the session then it is expired`() {
            assertTrue(session.isExpiredAt(expiresAt.plusNanos(1)))
        }
    }
}
