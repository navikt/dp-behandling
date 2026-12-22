package no.nav.dagpenger.regel.prosess

import io.kotest.matchers.shouldBe
import no.nav.dagpenger.dato.februar
import no.nav.dagpenger.dato.januar
import no.nav.dagpenger.opplysning.Faktum
import no.nav.dagpenger.opplysning.Gyldighetsperiode
import no.nav.dagpenger.opplysning.Opplysninger
import no.nav.dagpenger.regel.regelsett.vilkår.KravPåDagpenger.harLøpendeRett
import no.nav.dagpenger.regel.regelsett.vilkår.Minsteinntekt.minsteinntekt
import no.nav.dagpenger.regel.regelsett.vilkår.Søknadstidspunkt.ønsketdato
import org.junit.jupiter.api.Test
import java.time.LocalDate

class OmgjøringMaskeringTest {
    private fun Opplysninger.minsteinntektPerioder() =
        finnAlle(minsteinntekt).map {
            it.gyldighetsperiode.fraOgMed to
                it.gyldighetsperiode.tilOgMed
        }

    private fun forrige(vararg rettighetsperioder: Pair<Boolean, Gyldighetsperiode>) =
        Opplysninger().apply {
            leggTil(Faktum(minsteinntekt, true, Gyldighetsperiode(1.januar(2025))))
            rettighetsperioder.forEach { (rett, periode) -> leggTil(Faktum(harLøpendeRett, rett, periode)) }
        }

    @Test
    fun `avslag skjuler arvede vurderinger`() {
        val behandling = Opplysninger().baserPå(forrige(false to Gyldighetsperiode(1.januar(2025))))
        behandling.maskér(AvslagMaskering(setOf(minsteinntekt)))

        behandling.minsteinntektPerioder() shouldBe emptyList()
    }

    @Test
    fun `innvilgelse beholder arvede vurderinger`() {
        val behandling = Opplysninger().baserPå(forrige(true to Gyldighetsperiode(1.januar(2025))))
        behandling.maskér(AvslagMaskering(setOf(minsteinntekt)))

        behandling.minsteinntektPerioder() shouldBe listOf(1.januar(2025) to LocalDate.MAX)
    }

    @Test
    fun `stans midt i en rett er ikke et avslag`() {
        val behandling =
            Opplysninger().baserPå(
                forrige(
                    true to Gyldighetsperiode(1.januar(2025), 31.januar(2025)),
                    false to Gyldighetsperiode(1.februar(2025)),
                ),
            )
        behandling.maskér(AvslagMaskering(setOf(minsteinntekt)))

        behandling.minsteinntektPerioder() shouldBe listOf(1.januar(2025) to LocalDate.MAX)
    }

    @Test
    fun `uten arvet rettighetsvurdering er det ikke et avslag`() {
        val behandling = Opplysninger().baserPå(forrige())
        behandling.maskér(AvslagMaskering(setOf(minsteinntekt)))

        behandling.minsteinntektPerioder() shouldBe listOf(1.januar(2025) to LocalDate.MAX)
    }

    @Test
    fun `ny inntekt skjuler arvede vurderinger fra inntektens start`() {
        val behandling = Opplysninger().baserPå(forrige())
        behandling.maskér(NyInntektMaskering(inntekt = ønsketdato, vurderinger = setOf(minsteinntekt)))

        behandling.minsteinntektPerioder() shouldBe listOf(1.januar(2025) to LocalDate.MAX)

        behandling.leggTil(Faktum(ønsketdato, 10.januar(2025), Gyldighetsperiode(10.januar(2025))))

        behandling.minsteinntektPerioder() shouldBe listOf(1.januar(2025) to 9.januar(2025))
    }

    @Test
    fun `egen vurdering påvirkes ikke av ny inntekt`() {
        val behandling = Opplysninger().baserPå(forrige())
        behandling.maskér(NyInntektMaskering(inntekt = ønsketdato, vurderinger = setOf(minsteinntekt)))
        behandling.leggTil(Faktum(ønsketdato, 10.januar(2025), Gyldighetsperiode(10.januar(2025))))

        behandling.leggTil(Faktum(minsteinntekt, false, Gyldighetsperiode(10.januar(2025))))

        behandling.minsteinntektPerioder() shouldBe listOf(1.januar(2025) to 9.januar(2025), 10.januar(2025) to LocalDate.MAX)
    }
}
