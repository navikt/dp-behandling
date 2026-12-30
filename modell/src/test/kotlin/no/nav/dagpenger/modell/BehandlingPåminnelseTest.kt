package no.nav.dagpenger.modell

import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import no.nav.dagpenger.modell.Behandling.TilstandType.UnderBehandling
import no.nav.dagpenger.modell.hendelser.ManuellId
import no.nav.dagpenger.modell.hendelser.PåminnelseHendelse
import no.nav.dagpenger.modell.hendelser.StartHendelse
import no.nav.dagpenger.modell.hendelser.StartHendelseResultat
import no.nav.dagpenger.opplysning.Boolsk
import no.nav.dagpenger.opplysning.Faktum
import no.nav.dagpenger.opplysning.Forretningsprosess
import no.nav.dagpenger.opplysning.LesbarOpplysninger
import no.nav.dagpenger.opplysning.Opplysninger
import no.nav.dagpenger.opplysning.Opplysningstype
import no.nav.dagpenger.opplysning.Regelverk
import no.nav.dagpenger.opplysning.RegelverkType
import no.nav.dagpenger.opplysning.Saksbehandler
import no.nav.dagpenger.opplysning.Saksbehandlerkilde
import no.nav.dagpenger.opplysning.TemporalCollection
import no.nav.dagpenger.opplysning.Testprosess.Companion.lagTestprosess
import no.nav.dagpenger.opplysning.dsl.vilkår
import no.nav.dagpenger.opplysning.regel.enAv
import no.nav.dagpenger.opplysning.regel.innhentes
import no.nav.dagpenger.uuid.UUIDv7
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.LocalDateTime

class BehandlingPåminnelseTest {
    private val ident = "12312312311"

    @Test
    fun `påminnelse setter i gang regelkjøring når behandlingen står i UnderBehandling uten å vente på noe`() {
        // Behovet behandlingen ventet på er borte etter en regelendring, og svaret er allerede registrert.
        // Saksbehandlerkilden sørger for at behandlingen ikke ferdigstilles automatisk
        val behandling =
            rehydrerUnderBehandling(
                Opplysninger.med(Faktum(behov, true, kilde = Saksbehandlerkilde(UUIDv7.ny(), Saksbehandler("Z123456")))),
            )
        val observatør = TestObservatør().also { behandling.registrer(it) }

        behandling.håndter(PåminnelseHendelse(UUIDv7.ny(), ident, behandling.behandlingId, LocalDateTime.now()))

        observatør.endretTilstand shouldHaveSize 1
        observatør.endretTilstand.single().forrigeTilstand shouldBe UnderBehandling
        observatør.endretTilstand.single().gjeldendeTilstand shouldNotBe UnderBehandling
    }

    @Test
    fun `påminnelse lar behandlingen stå når den fortsatt venter på et behov`() {
        val behandling = rehydrerUnderBehandling(Opplysninger())
        val observatør = TestObservatør().also { behandling.registrer(it) }

        behandling.håndter(PåminnelseHendelse(UUIDv7.ny(), ident, behandling.behandlingId, LocalDateTime.now()))

        observatør.endretTilstand shouldHaveSize 0
        behandling.harTilstand(UnderBehandling) shouldBe true
    }

    private fun rehydrerUnderBehandling(opplysninger: Opplysninger) =
        Behandling.rehydrer(
            behandlingId = UUIDv7.ny(),
            behandler = TestStartHendelse(),
            gjeldendeOpplysninger = opplysninger,
            opprettet = LocalDateTime.now(),
            tilstand = UnderBehandling,
            sistEndretTilstand = LocalDateTime.now(),
            avklaringer = emptyList(),
        )

    private inner class TestStartHendelse :
        StartHendelse(UUIDv7.ny(), ident, ManuellId(UUIDv7.ny()), LocalDate.now(), LocalDateTime.now()) {
        override val forretningsprosess: Forretningsprosess =
            object : Forretningsprosess(Regelverk(RegelverkType("Test"), regelsett = arrayOf(regelsett))) {
                override fun regelkjøring(opplysninger: Opplysninger) = lagTestprosess(LocalDate.now(), opplysninger, regelsett)

                override fun virkningsdato(opplysninger: LesbarOpplysninger): LocalDate = LocalDate.now()
            }

        override fun behandling(
            forrigeBehandling: Behandling?,
            rettighetstatus: TemporalCollection<Rettighetstatus>,
        ): StartHendelseResultat = TODO("Ikke i bruk")
    }

    private class TestObservatør : BehandlingObservatør {
        val endretTilstand = mutableListOf<BehandlingObservatør.BehandlingEndretTilstand>()

        override fun endretTilstand(event: BehandlingObservatør.BehandlingEndretTilstand) {
            endretTilstand.add(event)
        }
    }

    private companion object {
        val behov = Opplysningstype.boolsk(Opplysningstype.Id(UUIDv7.ny(), Boolsk), "behov")
        val resultat = Opplysningstype.boolsk(Opplysningstype.Id(UUIDv7.ny(), Boolsk), "resultat")
        val regelsett =
            vilkår("test") {
                regel(behov) { innhentes }
                regel(resultat) { enAv(behov) }
            }
    }
}
