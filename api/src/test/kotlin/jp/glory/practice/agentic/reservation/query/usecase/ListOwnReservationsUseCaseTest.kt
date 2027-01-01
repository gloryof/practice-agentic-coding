package jp.glory.practice.agentic.reservation.query.usecase

import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.getOrThrow
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import jp.glory.practice.agentic.shared.auth.AccessTokenSession
import jp.glory.practice.agentic.shared.usecase.UsecaseError
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

class ListOwnReservationsUseCaseTest {
    private val now = Instant.parse("2026-10-02T00:00:00Z")
    private val earlier = now.minusSeconds(60)
    private val session = AccessTokenSession("session-token", "reader-a", now.plusSeconds(60))
    private val query = mockk<OwnReservationsQuery>()
    private val useCase = ListOwnReservationsUseCase(query, Clock.fixed(now, ZoneOffset.UTC))

    @Nested
    inner class ListReservations {
        @Test
        fun `given no session when listing then requires login before reading reservations`() {
            assertEquals(Err(UsecaseError.AuthenticationFailed), useCase.list(null))
            verify(exactly = 0) { query.findByLibraryUserId(any()) }
        }

        @Test
        fun `given session expiring now when listing then requires login before reading reservations`() {
            assertEquals(Err(UsecaseError.AuthenticationFailed), useCase.list(session.copy(expiresAt = now)))
            verify(exactly = 0) { query.findByLibraryUserId(any()) }
        }

        @Test
        fun `given mixed reservations when listing then returns all held own reservations in order`() {
            val queryResults =
                listOf(
                    reservation("2", "旧刊二", "9780000000002", earlier),
                    reservation("1", "対象外", null, now).copy(isHeld = false),
                    reservation("10", "旧刊十", "9780000000010", earlier),
                    reservation("3", null, null, now).copy(libraryUserId = "reader-b"),
                    reservation("4", "新刊", "9780000000004", now),
                )
            every { query.findByLibraryUserId(session.libraryUserId) } returns queryResults

            val results = useCase.list(session).getOrThrow { error("Expected successful listing, got $it") }

            assertEquals(listOf("新刊", "旧刊十", "旧刊二"), results.map { it.title })
            assertEquals(listOf("9780000000004", "9780000000010", "9780000000002"), results.map { it.isbn })
            assertEquals(listOf(now, earlier, earlier), results.map { it.reservedAt })
            assertEquals(List(3) { "予約済み" }, results.map { it.status })
        }

        @Test
        fun `given no reservations when listing then succeeds with an empty list`() {
            every { query.findByLibraryUserId(session.libraryUserId) } returns emptyList()

            assertEquals(Ok(emptyList<OwnReservationResult>()), useCase.list(session))
        }

        @Test
        fun `given only ineligible reservations without bibliography when listing then returns an empty list`() {
            val queryResult = reservation("1", null, null, earlier)
            every { query.findByLibraryUserId(session.libraryUserId) } returns
                listOf(queryResult.copy(isHeld = false), queryResult.copy(libraryUserId = "reader-b"))

            assertEquals(Ok(emptyList<OwnReservationResult>()), useCase.list(session))
        }

        @Test
        fun `given a temporary reservation read failure when retrying then reads the current reservations`() {
            val failure = IllegalStateException("Reservation read failed")
            val recovered = reservation("1", "新刊", "9780000000001", now)
            every { query.findByLibraryUserId(session.libraryUserId) } throws failure andThen listOf(recovered)

            assertSame(failure, assertFailsWith<IllegalStateException> { useCase.list(session) })
            assertEquals(
                Ok(listOf(OwnReservationResult("新刊", "9780000000001", now, "予約済み"))),
                useCase.list(session),
            )
        }

        @Test
        fun `given a held reservation without a title when listing then fails the entire read`() {
            val complete = reservation("1", "新刊", "9780000000001", now)
            val incomplete = reservation("2", null, "9780000000002", earlier)
            every { query.findByLibraryUserId(session.libraryUserId) } returns listOf(complete, incomplete)

            assertFailsWith<IllegalStateException> { useCase.list(session) }
        }

        @Test
        fun `given a held reservation without ISBN when listing then fails and can retry`() {
            val complete = reservation("1", "新刊", "9780000000001", now)
            val incomplete = reservation("2", "旧刊", null, earlier)
            every { query.findByLibraryUserId(session.libraryUserId) } returnsMany
                listOf(listOf(complete, incomplete), listOf(complete, incomplete.copy(isbn = "9780000000002")))

            assertFailsWith<IllegalStateException> { useCase.list(session) }
            assertEquals(
                Ok(
                    listOf(
                        OwnReservationResult("新刊", "9780000000001", now, "予約済み"),
                        OwnReservationResult("旧刊", "9780000000002", earlier, "予約済み"),
                    ),
                ),
                useCase.list(session),
            )
        }
    }

    private fun reservation(
        id: String,
        title: String?,
        isbn: String?,
        reservedAt: Instant,
    ): OwnReservationQueryResult = OwnReservationQueryResult(id, session.libraryUserId, reservedAt, isHeld = true, title = title, isbn = isbn)
}
