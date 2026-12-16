package no.nav.dagpenger.opplysning.regelkjøring

import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.maps.shouldBeEmpty
import io.kotest.matchers.maps.shouldContainExactly
import io.kotest.matchers.shouldBe
import no.nav.dagpenger.opplysning.Faktum
import no.nav.dagpenger.opplysning.Opplysninger
import no.nav.dagpenger.opplysning.Opplysningstype
import no.nav.dagpenger.opplysning.TestOpplysningstyper.a
import no.nav.dagpenger.opplysning.TestOpplysningstyper.b
import no.nav.dagpenger.opplysning.TestOpplysningstyper.c
import no.nav.dagpenger.opplysning.dsl.vilkår
import no.nav.dagpenger.opplysning.regel.enAv
import no.nav.dagpenger.opplysning.regel.innhentMed
import no.nav.dagpenger.opplysning.regel.innhentes
import org.junit.jupiter.api.Test

class ProduksjonsplanTest {
    private val regelsett =
        vilkår("regelsett") {
            regel(a) { innhentes }
            regel(b) { enAv(a) }
            regel(c) { enAv(b) }
        }

    private fun regel(type: Opplysningstype<*>) = regelsett.regler().first { it.produserer == type }

    @Test
    fun `skal kjøres når planen har interne regler`() {
        Produksjonsplan(ekstern = emptySet(), intern = listOf(regel(b))).skalKjøres shouldBe true
    }

    @Test
    fun `skal ikke kjøres når planen bare har eksterne regler`() {
        Produksjonsplan(ekstern = setOf(regel(a)), intern = emptyList()).skalKjøres shouldBe false
    }

    @Test
    fun `trenger er typene de eksterne reglene produserer`() {
        Produksjonsplan(ekstern = setOf(regel(a)), intern = listOf(regel(b))).trenger shouldContainExactly setOf(a)
    }

    @Test
    fun `informasjonsbehov for ekstern regel uten avhengigheter er tomt sett med inndata`() {
        val plan = Produksjonsplan(ekstern = setOf(regel(a)), intern = emptyList())

        plan.informasjonsbehov(Opplysninger()) shouldContainExactly mapOf(a to emptySet())
    }

    @Test
    fun `informasjonsbehov uten eksterne regler er tomt`() {
        Produksjonsplan(ekstern = emptySet(), intern = listOf(regel(b))).informasjonsbehov(Opplysninger()).shouldBeEmpty()
    }

    @Test
    fun `informasjonsbehov tas ikke med før alle avhengigheter finnes`() {
        val ekstern = b.innhentMed(a)
        val plan = Produksjonsplan(ekstern = setOf(ekstern), intern = emptyList())
        val opplysninger = Opplysninger()

        plan.informasjonsbehov(opplysninger).shouldBeEmpty()
        opplysninger.leggTil(Faktum(a, true))
        plan.informasjonsbehov(opplysninger).keys shouldContainExactly setOf(b)
    }
}
