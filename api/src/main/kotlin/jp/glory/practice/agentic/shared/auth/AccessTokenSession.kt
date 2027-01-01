package jp.glory.practice.agentic.shared.auth

import java.time.Clock
import java.time.Instant

data class AccessTokenSession(
    val token: String,
    val libraryUserId: String,
    val expiresAt: Instant,
) {
    fun isExpiredAt(now: Instant): Boolean = !expiresAt.isAfter(now)
}

internal fun AccessTokenSession?.isActive(clock: Clock): Boolean = this != null && !isExpiredAt(clock.instant())
