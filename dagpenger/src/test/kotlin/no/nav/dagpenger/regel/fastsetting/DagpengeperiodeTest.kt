package no.nav.dagpenger.regel.fastsetting

import io.kotest.matchers.shouldBe
import no.nav.dagpenger.opplysning.Faktum
import no.nav.dagpenger.opplysning.Gyldighetsperiode
import no.nav.dagpenger.opplysning.Opplysninger
import no.nav.dagpenger.opplysning.Saksbehandler
import no.nav.dagpenger.opplysning.Saksbehandlerkilde
import no.nav.dagpenger.opplysning.Systemkilde
import no.nav.dagpenger.regel.regelsett.fastsetting.Dagpengeperiode
import no.nav.dagpenger.regel.regelsett.vilkår.Verneplikt.skalBrukeVerneplikt
import org.junit.jupiter.api.Test
import java.time.LocalDateTime
import java.util.UUID

class DagpengeperiodeTest {
    private val regelsett = Dagpengeperiode.regelsett

    @Test
    fun `revurderer ikke ferdig fastsatt periode`() {
        regelsett.skalRevurderes(ferdigFastsatt(Systemkilde(UUID.randomUUID(), LocalDateTime.now()))) shouldBe false
    }

    @Test
    fun `revurderer periode når saksbehandler endrer valget om verneplikt`() {
        regelsett.skalRevurderes(ferdigFastsatt(Saksbehandlerkilde(UUID.randomUUID(), Saksbehandler("Z123456")))) shouldBe true
    }

    private fun ferdigFastsatt(vernepliktValgKilde: no.nav.dagpenger.opplysning.Kilde) =
        Opplysninger.med(
            Faktum(Dagpengeperiode.ordinærPeriode, 52),
            Faktum(Dagpengeperiode.antallStønadsdager, 260),
            Faktum(Dagpengeperiode.periodeFraMinsteinntekt, 52),
            Faktum(skalBrukeVerneplikt, true, Gyldighetsperiode(), kilde = vernepliktValgKilde),
        )
}
