package no.nav.dagpenger.regel.prosess

import io.kotest.matchers.shouldBe
import no.nav.dagpenger.dato.januar
import no.nav.dagpenger.opplysning.Faktum
import no.nav.dagpenger.opplysning.Gyldighetsperiode
import no.nav.dagpenger.opplysning.Opplysninger
import no.nav.dagpenger.opplysning.Prosesskontekst
import no.nav.dagpenger.regel.regelsett.beregning.Beregning
import org.junit.jupiter.api.Test

class SisteForbruksdagPluginTest {
    private fun Opplysninger.forbruk(
        dato: java.time.LocalDate,
        verdi: Boolean,
    ) = leggTil(Faktum(Beregning.forbruk, verdi, Gyldighetsperiode(dato, dato)))

    private fun Opplysninger.kjør() = SisteForbruksdagPlugin().underOpprettelse(Prosesskontekst(this))

    @Test
    fun `utleder siste forbruksdag fra siste dag med forbruk`() {
        val opplysninger =
            Opplysninger().apply {
                forbruk(5.januar(2026), true)
                forbruk(6.januar(2026), true)
                forbruk(7.januar(2026), false)
            }

        opplysninger.kjør()

        opplysninger.finnAlle(Beregning.sisteForbruksdag).map { it.verdi } shouldBe listOf(6.januar(2026))
    }

    @Test
    fun `gjør ingenting uten forbruk`() {
        val opplysninger = Opplysninger().apply { forbruk(5.januar(2026), false) }

        opplysninger.kjør()

        opplysninger.har(Beregning.sisteForbruksdag) shouldBe false
    }

    @Test
    fun `beholder eksisterende siste forbruksdag`() {
        val opplysninger =
            Opplysninger().apply {
                forbruk(5.januar(2026), true)
                leggTil(Faktum(Beregning.sisteForbruksdag, 9.januar(2026), Gyldighetsperiode(9.januar(2026))))
            }

        opplysninger.kjør()

        opplysninger.finnAlle(Beregning.sisteForbruksdag).map { it.verdi } shouldBe listOf(9.januar(2026))
    }
}
