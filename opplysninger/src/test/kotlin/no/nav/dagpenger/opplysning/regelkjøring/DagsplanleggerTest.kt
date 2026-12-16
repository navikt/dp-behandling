package no.nav.dagpenger.opplysning.regelkjøring

import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import no.nav.dagpenger.opplysning.Faktum
import no.nav.dagpenger.opplysning.Opplysninger
import no.nav.dagpenger.opplysning.Opplysningstype
import no.nav.dagpenger.opplysning.TestOpplysningstyper.a
import no.nav.dagpenger.opplysning.TestOpplysningstyper.b
import no.nav.dagpenger.opplysning.TestOpplysningstyper.c
import no.nav.dagpenger.opplysning.Testprosess
import no.nav.dagpenger.opplysning.dsl.vilkår
import no.nav.dagpenger.opplysning.mai
import no.nav.dagpenger.opplysning.regel.Regel
import no.nav.dagpenger.opplysning.regel.enAv
import no.nav.dagpenger.opplysning.regel.innhentes
import org.junit.jupiter.api.Test

class DagsplanleggerTest {
    private val regelsett =
        vilkår("regelsett") {
            regel(a) { innhentes }
            regel(b) { enAv(a) }
            regel(c) { enAv(b) }
        }
    private val dato = 1.mai
    private val prosess = Testprosess.lagProsess(regelsett, ønsketResultat = setOf(c))

    private fun typer(regler: Collection<Regel<*>>): List<Opplysningstype<*>> = regler.map { it.produserer }

    @Test
    fun `planlegger innhenting av manglende opplysning og utsetter reglene som avhenger av den`() {
        val plan = Dagsplanlegger(dato, dato, Opplysninger(), prosess).planlegg()

        typer(plan.ekstern) shouldContainExactly listOf(a)
        plan.skalKjøres shouldBe false
    }

    @Test
    fun `planlegger bare regler med inndata som finnes nå`() {
        val opplysninger = Opplysninger.med(Faktum(a, true))

        val plan = Dagsplanlegger(dato, dato, opplysninger, prosess).planlegg()

        typer(plan.intern) shouldContainExactly listOf(b)
        plan.ekstern shouldBe emptySet()
    }

    @Test
    fun `ser resultatet av kjørte regler ved neste planlegging`() {
        val opplysninger = Opplysninger.med(Faktum(a, true))
        val planlegger = Dagsplanlegger(dato, dato, opplysninger, prosess)

        Regelkjører(dato, opplysninger).kjør(planlegger.planlegg())
        typer(planlegger.planlegg().intern) shouldContainExactly listOf(c)

        Regelkjører(dato, opplysninger).kjør(planlegger.planlegg())
        planlegger.planlegg().skalKjøres shouldBe false
    }

    @Test
    fun `planlegger avhengige regler i samme plan når oppstrøms regel må kjøres på nytt`() {
        val opprinnelige = Opplysninger.med(Faktum(a, false))
        val planlegger = Dagsplanlegger(dato, dato, opprinnelige, prosess)
        repeat(2) { Regelkjører(dato, opprinnelige).kjør(planlegger.planlegg()) }

        val opplysninger = Opplysninger.basertPå(opprinnelige)
        opplysninger.leggTil(Faktum(a, true))

        val plan = Dagsplanlegger(dato, dato, opplysninger, prosess).planlegg()

        typer(plan.intern) shouldContainExactly listOf(b, c)
    }
}
