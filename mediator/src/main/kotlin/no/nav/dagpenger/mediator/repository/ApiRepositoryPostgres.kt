package no.nav.dagpenger.mediator.repository

import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import kotliquery.queryOf
import no.nav.dagpenger.mediator.Behovssporer
import no.nav.dagpenger.mediator.Metrikk.tidBruktPerEndring
import no.nav.dagpenger.mediator.db.DatabaseSession
import no.nav.dagpenger.modell.Behandling.TilstandType
import no.nav.dagpenger.modell.Behandling.TilstandType.ForslagTilVedtak
import no.nav.dagpenger.modell.Behandling.TilstandType.TilGodkjenning
import no.nav.dagpenger.regelverk.melding.Melding
import no.nav.dagpenger.regelverk.melding.MeldingRepository
import no.nav.dagpenger.uuid.UUIDv7
import java.time.LocalDateTime
import java.util.UUID
import java.util.concurrent.TimeoutException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private val logger = KotlinLogging.logger {}

internal class ApiMelding(
    val ident: String,
) : Melding {
    override val id = UUIDv7.ny()

    override fun lagreMelding(repository: MeldingRepository) {
        repository.lagreMelding(this, ident, id, "{}")
    }
}

internal class EndringFeiletException(
    melding: String,
) : RuntimeException(melding)

internal class ApiRepositoryPostgres(
    private val dbSession: DatabaseSession,
    private val meldingRepository: MeldingRepository,
    private val behovssporer: Behovssporer,
    private val timout: Duration = 15.seconds,
    private val pollIntervalMs: Duration = 50.milliseconds,
) {
    fun behandle(
        melding: ApiMelding,
        block: () -> Unit,
    ) {
        melding.lagreMelding(meldingRepository)
        block()
        meldingRepository.markerSomBehandlet(melding.id)
    }

    suspend fun endreOpplysning(
        behandlingId: UUID,
        behov: String,
        block: () -> Unit,
    ) {
        val start = tidBruktPerEndring.labelValues(behov).startTimer()

        // 1. Register behov via Behovssporer
        logger.info { "Oppretter behov som uløst for behandlingId=$behandlingId, behov=$behov" }
        behovssporer.behovSendt(behandlingId, listOf(behov), Behovssporer.Kilde.Api)

        // Hent ut når tilstanden var endret før, så vi ikke henter samme tilstand igjen
        val sistEndret = hentBehandlingSistEndret(behandlingId)

        // 2. Execute the block that publishes to Kafka.
        try {
            logger.info { "Utfører endring for behandlingId=$behandlingId, behov=$behov" }
            block()
        } catch (e: Exception) {
            logger.info { "Fikk feil under endring for behandlingId=$behandlingId, behov=$behov" }
            behovssporer.behovFeilet(behandlingId, listOf(behov), e.message)
            throw e
        }

        logger.info { "Venter på ferdig endring for behandlingId=$behandlingId, behov=$behov" }
        // 3. Poll until the active change row is removed or marked as 'completed'.
        if (!ventEndringFerdig(behandlingId, behov)) {
            logger.info { "Endring timeout for behandlingId=$behandlingId, behov=$behov" }
            throw TimeoutException("Active change not completed in time for behandlingId: $behandlingId")
        }

        logger.info { "Venter på riktig tilstand for behandlingId=$behandlingId, behov=$behov" }
        // 4. Poll until the aggregate reaches the desired state.
        if (!ventBehandlingTilstand(behandlingId, sistEndret)) {
            logger.info { "Tilstand timeout for behandlingId=$behandlingId, behov=$behov" }
            throw TimeoutException("Aggregate did not reach desired state for behandlingId: $behandlingId")
        }

        start.observeDuration()
    }

    /** Polls the active_changes table for removal or a status change */
    private suspend fun ventEndringFerdig(
        behandlingId: UUID,
        behov: String,
    ) = try {
        withTimeout(timout) {
            while (true) {
                val (status, feilmelding) = hentStatus(behandlingId, behov) ?: return@withTimeout true
                if (status == "failed") {
                    fjernBehov(behandlingId, behov)
                    throw EndringFeiletException(feilmelding ?: "Endringen feilet for behandlingId: $behandlingId")
                }
                delay(pollIntervalMs)
            }
            @Suppress("UNREACHABLE_CODE")
            true
        }
    } catch (e: TimeoutException) {
        false
    }

    private suspend fun ventBehandlingTilstand(
        behandlingId: UUID,
        sistEndret: LocalDateTime,
    ) = try {
        withTimeout(timout) {
            while (hentBehandlingTilstand(behandlingId, sistEndret)?.erFerdig() != true) {
                delay(pollIntervalMs)
            }
            return@withTimeout true
        }
    } catch (e: TimeoutException) {
        false
    }

    private fun hentStatus(
        behandlingId: UUID,
        behov: String,
    ) = dbSession.session { session ->
        session.run(
            queryOf(
                // language=PostgreSQL
                """
                SELECT status, feilmelding
                FROM behandling_aktive_behov
                WHERE behandling_id = :behandlingId AND behov = :behov
                """.trimIndent(),
                mapOf("behandlingId" to behandlingId, "behov" to behov),
            ).map { it.string("status") to it.stringOrNull("feilmelding") }.asSingle,
        )
    }

    private fun fjernBehov(
        behandlingId: UUID,
        behov: String,
    ) = dbSession.session { session ->
        session.run(
            queryOf(
                // language=PostgreSQL
                "DELETE FROM behandling_aktive_behov WHERE behandling_id = :behandlingId AND behov = :behov",
                mapOf("behandlingId" to behandlingId, "behov" to behov),
            ).asUpdate,
        )
    }

    private fun hentBehandlingSistEndret(behandlingId: UUID) =
        dbSession.session { session ->
            session
                .run(
                    queryOf(
                        // language=PostgreSQL
                        """
                        SELECT sist_endret_tilstand 
                        FROM behandling
                        WHERE behandling_id = :behandlingId
                        """.trimIndent(),
                        mapOf("behandlingId" to behandlingId),
                    ).map { it.localDateTime("sist_endret_tilstand") }.asSingle,
                ) ?: throw IllegalArgumentException("BehandlingId=$behandlingId not found")
        }

    private fun hentBehandlingTilstand(
        behandlingId: UUID,
        sistEndret: LocalDateTime,
    ) = dbSession.session { session ->
        session
            .run(
                queryOf(
                    // language=PostgreSQL
                    """
                    SELECT tilstand, sist_endret_tilstand
                    FROM behandling
                    WHERE behandling_id = :behandlingId AND sist_endret_tilstand > :sistEndret
                    """.trimIndent(),
                    mapOf("behandlingId" to behandlingId, "sistEndret" to sistEndret),
                ).map { TilstandType.valueOf(it.string("tilstand")) }.asSingle,
            )
    }

    private fun TilstandType.erFerdig(): Boolean = this == ForslagTilVedtak || this == TilGodkjenning
}
