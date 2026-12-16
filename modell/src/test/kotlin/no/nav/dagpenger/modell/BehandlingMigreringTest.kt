package no.nav.dagpenger.modell

import io.kotest.matchers.shouldBe
import no.nav.dagpenger.modell.Behandling.TilstandType
import no.nav.dagpenger.modell.hendelser.ManuellId
import no.nav.dagpenger.modell.hendelser.StartHendelse
import no.nav.dagpenger.modell.hendelser.StartHendelseResultat
import no.nav.dagpenger.opplysning.Boolsk
import no.nav.dagpenger.opplysning.Faktum
import no.nav.dagpenger.opplysning.Forretningsprosess
import no.nav.dagpenger.opplysning.LesbarOpplysninger
import no.nav.dagpenger.opplysning.Migrering
import no.nav.dagpenger.opplysning.OpplysningMigreringer
import no.nav.dagpenger.opplysning.Opplysninger
import no.nav.dagpenger.opplysning.Opplysningstype
import no.nav.dagpenger.opplysning.Prosesskontekst
import no.nav.dagpenger.opplysning.Regelverk
import no.nav.dagpenger.opplysning.RegelverkType
import no.nav.dagpenger.opplysning.TemporalCollection
import no.nav.dagpenger.opplysning.regelkjøring.Regelkjøring
import no.nav.dagpenger.uuid.UUIDv7
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.LocalDateTime

class BehandlingMigreringTest {
    @Test
    fun `kjører migreringer når behandlingen rehydreres`() {
        val behandling = rehydrer(TilstandType.UnderBehandling)

        behandling.opplysninger().har(migrertOpplysning) shouldBe true
    }

    @Test
    fun `migrerer ikke avbrutte behandlinger`() {
        val behandling = rehydrer(TilstandType.Avbrutt)

        behandling.opplysninger().har(migrertOpplysning) shouldBe false
    }

    @Test
    fun `migrerer ikke ferdig behandlinger`() {
        val behandling = rehydrer(TilstandType.Ferdig)

        behandling.opplysninger().har(migrertOpplysning) shouldBe false
    }

    @Test
    fun `en feilende migrering stopper hverken lastingen eller de andre migreringene`() {
        val feiler =
            object : Migrering {
                override fun migrer(kontekst: Prosesskontekst) {
                    error("Noe gikk galt")
                }

                override fun skalMigrere(kontekst: Prosesskontekst): Boolean = true
            }
        val regelverk =
            Regelverk(RegelverkType("Test"), opplysningMigrering = OpplysningMigreringer(feiler))
        val behandling = rehydrer(TilstandType.UnderBehandling, regelverk)

        behandling.opplysninger().har(migrertOpplysning) shouldBe false
    }

    private fun rehydrer(
        tilstand: TilstandType,
        regelverk: Regelverk = regelverk1,
    ) = Behandling.rehydrer(
        behandlingId = UUIDv7.ny(),
        behandler = TestStartHendelse(Testprosess(regelverk)),
        gjeldendeOpplysninger = Opplysninger(),
        opprettet = LocalDateTime.now(),
        tilstand = tilstand,
        sistEndretTilstand = LocalDateTime.now(),
        avklaringer = emptyList(),
    )

    private class TestStartHendelse(
        override val forretningsprosess: Forretningsprosess,
    ) : StartHendelse(UUIDv7.ny(), "12312312311", ManuellId(UUIDv7.ny()), LocalDate.now(), LocalDateTime.now()) {
        override fun behandling(
            forrigeBehandling: Behandling?,
            rettighetstatus: TemporalCollection<Rettighetstatus>,
        ): StartHendelseResultat = TODO("Ikke i bruk")
    }

    private companion object {
        val migrertOpplysning = Opplysningstype.boolsk(Opplysningstype.Id(UUIDv7.ny(), Boolsk), "migrert")
        val leggerTilOpplysning =
            object : Migrering {
                override fun migrer(kontekst: Prosesskontekst) {
                    kontekst.opplysninger.leggTil(Faktum(migrertOpplysning, true))
                }

                override fun skalMigrere(kontekst: Prosesskontekst): Boolean = true
            }

        val regelverk1 =
            Regelverk(RegelverkType("Test"), opplysningMigrering = OpplysningMigreringer(leggerTilOpplysning))
    }

    private class Testprosess(
        regelverk: Regelverk = regelverk1,
    ) : Forretningsprosess(regelverk) {
        override fun regelkjøring(opplysninger: Opplysninger): Regelkjøring = TODO("Ikke i bruk")

        override fun virkningsdato(opplysninger: LesbarOpplysninger): LocalDate = TODO("Ikke i bruk")
    }
}
