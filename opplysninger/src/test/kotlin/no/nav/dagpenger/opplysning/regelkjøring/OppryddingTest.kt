package no.nav.dagpenger.opplysning.regelkjøring

import io.kotest.matchers.shouldBe
import no.nav.dagpenger.opplysning.Faktum
import no.nav.dagpenger.opplysning.Opplysninger
import no.nav.dagpenger.opplysning.TestOpplysningstyper.a
import no.nav.dagpenger.opplysning.TestOpplysningstyper.b
import no.nav.dagpenger.opplysning.TestOpplysningstyper.boolskA
import no.nav.dagpenger.opplysning.TestOpplysningstyper.c
import no.nav.dagpenger.opplysning.Testprosess
import no.nav.dagpenger.opplysning.dsl.vilkår
import no.nav.dagpenger.opplysning.mai
import no.nav.dagpenger.opplysning.regel.enAv
import no.nav.dagpenger.opplysning.regel.innhentes
import org.junit.jupiter.api.Test

class OppryddingTest {
    private val regelsett =
        vilkår("regelsett") {
            regel(a) { innhentes }
            regel(b) { enAv(a) }
            regel(c) { enAv(b) }
            regel(boolskA) { enAv(a) }
        }
    private val dato = 1.mai

    // boolskA er utledet, men ikke en del av ønsket resultat
    private fun opplysningerMedAlleUtledet(): Opplysninger {
        val opplysninger = Opplysninger.med(Faktum(a, true))
        val alt = Testprosess.lagProsess(regelsett, ønsketResultat = setOf(c, boolskA))
        Regelkjører(dato, opplysninger).kjør(Dagsplanlegger(dato, dato, opplysninger, alt).planlegg())
        Regelkjører(dato, opplysninger).kjør(Dagsplanlegger(dato, dato, opplysninger, alt).planlegg())
        return opplysninger
    }

    private val ønskerBareC = Testprosess.lagProsess(regelsett, ønsketResultat = setOf(c))

    @Test
    fun `fjerner utledede opplysninger som ikke trengs for ønsket resultat`() {
        val opplysninger = opplysningerMedAlleUtledet()

        Opprydding(dato, ønskerBareC, opplysninger).fjernUtlededeSomIkkeTrengs(dato, eksterneRegler = emptySet())

        opplysninger.har(boolskA) shouldBe false
        opplysninger.har(b) shouldBe true
        opplysninger.har(c) shouldBe true
    }

    @Test
    fun `beholder inndata fra hendelser og saksbehandler selv om det ikke trengs`() {
        val opplysninger = opplysningerMedAlleUtledet()
        val ønskerBareB = Testprosess.lagProsess(regelsett, ønsketResultat = setOf(b))

        Opprydding(dato, ønskerBareB, opplysninger).fjernUtlededeSomIkkeTrengs(dato, eksterneRegler = emptySet())

        opplysninger.har(c) shouldBe false
        opplysninger.har(a) shouldBe true
    }

    @Test
    fun `rydder ikke når det finnes uløste informasjonsbehov`() {
        val opplysninger = opplysningerMedAlleUtledet()
        val uløst = regelsett.regler().filter { it.produserer == a }.toSet()

        Opprydding(dato, ønskerBareC, opplysninger).fjernUtlededeSomIkkeTrengs(dato, uløst)

        opplysninger.har(boolskA) shouldBe true
    }
}
