package no.nav.dagpenger.regel.migrering

import io.kotest.matchers.shouldBe
import no.nav.dagpenger.dato.januar
import no.nav.dagpenger.opplysning.Faktum
import no.nav.dagpenger.opplysning.Gyldighetsperiode
import no.nav.dagpenger.opplysning.OpplysningMigreringer
import no.nav.dagpenger.opplysning.Opplysninger
import no.nav.dagpenger.opplysning.Prosesskontekst
import no.nav.dagpenger.opplysning.verdier.Periode
import no.nav.dagpenger.regel.regelsett.beregning.Beregning
import org.junit.jupiter.api.Test
import java.time.LocalDate

class SisteGjenståendeDagerMigreringTest {
    private fun Opplysninger.gjenstående(
        dato: LocalDate,
        verdi: Int,
    ) {
        leggTil(Faktum(Beregning.gjenståendeDager, verdi, Gyldighetsperiode(dato, dato)))
    }

    private fun Opplysninger.meldeperiode(verdi: Periode) {
        leggTil(Faktum(Beregning.meldeperiode, verdi, Gyldighetsperiode(verdi.fraOgMed, verdi.tilOgMed)))
    }

    private fun Opplysninger.kjør() = OpplysningMigreringer(SisteGjenståendeDagerMigrering()).kjørMigreringer(Prosesskontekst(this))

    @Test
    fun `finnes siste gjenstående  dager`() {
        val opplysninger =
            Opplysninger().apply {
                gjenstående(5.januar(2026), 50)
                gjenstående(6.januar(2026), 49)
                meldeperiode(Periode(5.januar(2026), 6.januar(2026)))
            }

        opplysninger.kjør()
        opplysninger.finnOpplysning(Beregning.sisteGjenståendeDager).verdi shouldBe 49
    }

    @Test
    fun `finnes siste gjenstående dager bare hvis meldeperiode finnes`() {
        val opplysninger =
            Opplysninger().apply {
                gjenstående(5.januar(2026), 50)
                gjenstående(6.januar(2026), 49)
            }

        opplysninger.kjør()
        opplysninger.har(Beregning.sisteGjenståendeDager) shouldBe false
    }

    @Test
    fun `Hvis det er ingen gjenstående, finnes ikke siste gjenstående `() {
        val opplysninger =
            Opplysninger().apply {
                meldeperiode(Periode(5.januar(2026), 6.januar(2026)))
            }

        opplysninger.kjør()
        opplysninger.har(Beregning.sisteGjenståendeDager) shouldBe false
    }
}
