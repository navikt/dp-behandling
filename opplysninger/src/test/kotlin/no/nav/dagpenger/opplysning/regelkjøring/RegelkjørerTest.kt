package no.nav.dagpenger.opplysning.regelkjøring

import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import no.nav.dagpenger.opplysning.Faktum
import no.nav.dagpenger.opplysning.Opplysninger
import no.nav.dagpenger.opplysning.Opplysningstype
import no.nav.dagpenger.opplysning.TestOpplysningstyper.a
import no.nav.dagpenger.opplysning.TestOpplysningstyper.b
import no.nav.dagpenger.opplysning.TestOpplysningstyper.c
import no.nav.dagpenger.opplysning.dsl.vilkår
import no.nav.dagpenger.opplysning.mai
import no.nav.dagpenger.opplysning.regel.enAv
import no.nav.dagpenger.opplysning.regel.innhentes
import org.junit.jupiter.api.Test

class RegelkjørerTest {
    private val regelsett =
        vilkår("regelsett") {
            regel(a) { innhentes }
            regel(b) { enAv(a) }
            regel(c) { enAv(b) }
        }
    private val prøvingsdato = 1.mai

    private fun regel(type: Opplysningstype<*>) = regelsett.regler().first { it.produserer == type }

    private fun plan(vararg typer: Opplysningstype<*>) = Produksjonsplan(emptySet(), typer.map(::regel).toSet())

    @Test
    fun `kjører reglene i planen og legger til produktene`() {
        val opplysninger = Opplysninger.med(Faktum(a, true))

        val kjørte = Regelkjører(prøvingsdato, opplysninger).kjør(plan(b))

        kjørte shouldContainExactly listOf(regel(b))
        opplysninger.finnOpplysning(b).verdi shouldBe true
    }

    @Test
    fun `regel senere i planen ser produktet fra regelen før`() {
        val opplysninger = Opplysninger.med(Faktum(a, true))

        val kjørte = Regelkjører(prøvingsdato, opplysninger).kjør(plan(b, c))

        kjørte shouldContainExactly listOf(regel(b), regel(c))
        opplysninger.finnOpplysning(c).verdi shouldBe true
    }

    @Test
    fun `hopper over regel hvis inndata mangler og rapporterer bare det som ble kjørt`() {
        val opplysninger = Opplysninger()

        val kjørte = Regelkjører(prøvingsdato, opplysninger).kjør(plan(c))

        kjørte shouldContainExactly emptyList()
        opplysninger.har(c) shouldBe false
    }

    @Test
    fun `ubegrenset gyldighetsperiode begrenses til å starte på prøvingsdatoen`() {
        val opplysninger = Opplysninger.med(Faktum(a, true))

        Regelkjører(prøvingsdato, opplysninger).kjør(plan(b))

        opplysninger.finnOpplysning(b).gyldighetsperiode.fraOgMed shouldBe prøvingsdato
    }
}
