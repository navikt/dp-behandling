package no.nav.dagpenger.mediator.repository

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotliquery.queryOf
import no.nav.dagpenger.mediator.Behovssporer
import no.nav.dagpenger.mediator.db.DatabaseSession
import no.nav.dagpenger.mediator.db.withMigratedDb
import no.nav.dagpenger.modell.Behandling.TilstandType
import org.junit.jupiter.api.Test
import java.util.UUID
import kotlin.time.Duration.Companion.milliseconds

class ApiRepositoryPostgresTest {
    @Test
    fun `kan vente på endringer i tilstand`() {
        withMigratedDb {
            val behandling = Behandling(dbSession, UUID.randomUUID())
            behandling.endreTilstand(TilstandType.ForslagTilVedtak)

            val behovssporer = Behovssporer(dbSession)
            val repo = ApiRepositoryPostgres(dbSession, io.mockk.mockk(), behovssporer)

            runBlocking {
                repo.endreOpplysning(
                    behandling.id,
                    "Fødselsdato",
                ) {
                    // Simulerer mottak av melding fra Kafka.
                    behandling.endreTilstand(TilstandType.Redigert)

                    // Simulerer en asynkron prosess som tar litt tid.
                    CoroutineScope(IO).launch {
                        delay(200)
                        // Simulerer at behovet løses (som MessageMediator gjør)
                        behovssporer.behovLøst(behandling.id, "Fødselsdato")
                        behandling.endreTilstand(TilstandType.ForslagTilVedtak)
                    }
                }
            }
        }
    }

    @Test
    fun `feilmelding fra behandling av hendelse sendes tilbake til api`() {
        withMigratedDb {
            val behandling = Behandling(dbSession, UUID.randomUUID())
            behandling.endreTilstand(TilstandType.ForslagTilVedtak)

            val behovssporer = Behovssporer(dbSession)
            val repo = ApiRepositoryPostgres(dbSession, io.mockk.mockk(), behovssporer)

            val feil =
                shouldThrow<EndringFeiletException> {
                    runBlocking {
                        repo.endreOpplysning(behandling.id, "Fødselsdato") {
                            // Simulerer at MessageMediator fanger exception og melder fra via Behovssporer
                            CoroutineScope(IO).launch {
                                delay(200.milliseconds)
                                behovssporer.behovFeilet(behandling.id, listOf("Fødselsdato"), "Noe gikk galt")
                            }
                        }
                    }
                }

            feil.message shouldBe "Noe gikk galt"
            behovssporer.hentAktiveBehov(behandling.id) shouldBe emptyList()
        }
    }

    private class Behandling(
        val dbSession: DatabaseSession,
        val id: UUID,
    ) {
        fun endreTilstand(tilstand: TilstandType) =
            dbSession.session {
                it.run(
                    queryOf(
                        //language=PostgreSQL
                        """
                        INSERT INTO behandling(behandling_id, tilstand)
                        VALUES (:id, :tilstand)
                        ON CONFLICT (behandling_id) DO UPDATE SET tilstand = :tilstand, sist_endret_tilstand = NOW()
                        """.trimIndent(),
                        mapOf(
                            "id" to id,
                            "tilstand" to tilstand.name,
                        ),
                    ).asUpdate,
                )
            }
    }
}
