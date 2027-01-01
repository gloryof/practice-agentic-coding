package jp.glory.practice.agentic.reservation.query.usecase

import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result
import jp.glory.practice.agentic.shared.auth.AccessTokenSession
import jp.glory.practice.agentic.shared.auth.isActive
import jp.glory.practice.agentic.shared.usecase.UsecaseError
import java.time.Clock
import java.time.Instant

class ListOwnReservationsUseCase(
    private val query: OwnReservationsQuery,
    private val clock: Clock,
) {
    /**
     * The session must come from the authentication boundary, which checks revocation.
     */
    fun list(session: AccessTokenSession?): Result<List<OwnReservationResult>, UsecaseError> {
        val activeSession =
            session.takeIf { it.isActive(clock) }
                ?: return Err(UsecaseError.AuthenticationFailed)

        val libraryUserId = activeSession.libraryUserId
        val reservations = query.findByLibraryUserId(libraryUserId)
        return Ok(buildResults(reservations, libraryUserId))
    }

    private fun buildResults(
        reservations: List<OwnReservationQueryResult>,
        libraryUserId: String,
    ): List<OwnReservationResult> =
        reservations
            .filter { it.libraryUserId == libraryUserId && it.isHeld }
            .sortedWith(compareByDescending<OwnReservationQueryResult> { it.reservedAt }.thenBy { it.reservationId })
            .map { reservation ->
                OwnReservationResult(
                    title = checkNotNull(reservation.title) { "Missing title for a held reservation" },
                    isbn = checkNotNull(reservation.isbn) { "Missing ISBN for a held reservation" },
                    reservedAt = reservation.reservedAt,
                    status = "予約済み",
                )
            }
}

interface OwnReservationsQuery {
    /**
     * Reads reservations scoped to the session owner. Preserve reservations with missing bibliography
     * as null fields so incomplete data can be distinguished from an empty result.
     * Read exceptions propagate to the caller.
     */
    fun findByLibraryUserId(libraryUserId: String): List<OwnReservationQueryResult>
}

data class OwnReservationQueryResult(
    val reservationId: String,
    val libraryUserId: String,
    val reservedAt: Instant,
    val isHeld: Boolean,
    val title: String?,
    val isbn: String?,
)

data class OwnReservationResult(
    val title: String,
    val isbn: String,
    val reservedAt: Instant,
    val status: String,
)
