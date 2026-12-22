package no.nav.dagpenger.regel.prosess

import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.shouldBe
import no.nav.dagpenger.dato.januar
import no.nav.dagpenger.opplysning.Faktum
import no.nav.dagpenger.opplysning.Gyldighetsperiode
import no.nav.dagpenger.opplysning.Opplysninger
import no.nav.dagpenger.regel.RegelverkDagpenger
import no.nav.dagpenger.regel.regelsett.vilkår.ReellArbeidssøker
import no.nav.dagpenger.regel.regelsett.vilkår.Søknadstidspunkt
import no.nav.dagpenger.regel.regelsett.vilkår.Søknadstidspunkt.prøvingsdato
import no.nav.dagpenger.regel.regelsett.vilkår.Søknadstidspunkt.søknadIdOpplysningstype
import no.nav.dagpenger.regel.regelsett.vilkår.Søknadstidspunkt.ønsketdato
import no.nav.dagpenger.regel.regelsett.vilkår.TapAvArbeidsinntektOgArbeidstid
import org.junit.jupiter.api.Test
import java.time.LocalDate

class SøknadMaskeringTest {
    private val maskering = SøknadsopplysningerPlugin().maskeringer().single()

    private val forrigeSøknad =
        Opplysninger().apply {
            leggTil(Faktum(søknadIdOpplysningstype, "a", Gyldighetsperiode(1.januar(2025))))
            leggTil(Faktum(ønsketdato, 1.januar(2025), Gyldighetsperiode(1.januar(2025))))
            leggTil(Faktum(prøvingsdato, 1.januar(2025), Gyldighetsperiode(1.januar(2025))))
        }

    private fun behandling() = Opplysninger().baserPå(forrigeSøknad).also { it.maskér(maskering) }

    private fun Opplysninger.ønsketdatoPerioder() =
        finnAlle(ønsketdato).map {
            it.gyldighetsperiode.fraOgMed to
                it.gyldighetsperiode.tilOgMed
        }

    private fun Opplysninger.prøvingsdatoPerioder() =
        finnAlle(prøvingsdato).map {
            it.gyldighetsperiode.fraOgMed to
                it.gyldighetsperiode.tilOgMed
        }

    @Test
    fun `søknadsopplysninger fra forrige søknad er synlige til en ny søknad kommer`() {
        behandling().ønsketdatoPerioder() shouldBe listOf(1.januar(2025) to LocalDate.MAX)
    }

    @Test
    fun `ny søknad skjuler arvede søknadsopplysninger fra sin start`() {
        val behandling = behandling()

        behandling.leggTil(Faktum(søknadIdOpplysningstype, "b", Gyldighetsperiode(10.januar(2025))))

        behandling.ønsketdatoPerioder() shouldBe listOf(1.januar(2025) to 9.januar(2025))
    }

    @Test
    fun `egne verdier påvirkes ikke, heller ikke når de ligger i søknadens periode`() {
        val behandling = behandling()
        behandling.leggTil(Faktum(søknadIdOpplysningstype, "b", Gyldighetsperiode(10.januar(2025))))

        behandling.leggTil(Faktum(ønsketdato, 12.januar(2025), Gyldighetsperiode(10.januar(2025))))

        behandling.ønsketdatoPerioder() shouldBe listOf(1.januar(2025) to 9.januar(2025), 10.januar(2025) to LocalDate.MAX)
    }

    @Test
    fun `arvet prøvingsdato skjules fra søknadens start til en ny er utledet`() {
        val behandling = behandling()

        behandling.leggTil(Faktum(søknadIdOpplysningstype, "b", Gyldighetsperiode(10.januar(2025))))

        behandling.prøvingsdatoPerioder() shouldBe listOf(1.januar(2025) to 9.januar(2025))
    }

    @Test
    fun `arvet prøvingsdato skjules fra den nye prøvingsdatoen og ikke fra søknadens start`() {
        val behandling = behandling()
        behandling.leggTil(Faktum(søknadIdOpplysningstype, "b", Gyldighetsperiode(10.januar(2025))))

        behandling.leggTil(Faktum(prøvingsdato, 12.januar(2025), Gyldighetsperiode(12.januar(2025))))

        behandling.prøvingsdatoPerioder() shouldBe listOf(1.januar(2025) to 11.januar(2025), 12.januar(2025) to LocalDate.MAX)
    }

    @Test
    fun `søknadsopplysningene utledes fra regelverket`() {
        val avhengigeAvSøknadId = RegelverkDagpenger.produsererAvhengigAv(søknadIdOpplysningstype)

        avhengigeAvSøknadId shouldContain Søknadstidspunkt.søknadsdato
        avhengigeAvSøknadId shouldContain Søknadstidspunkt.tidligsteVurderingsdato
        avhengigeAvSøknadId shouldContain ønsketdato
        avhengigeAvSøknadId shouldNotContain TapAvArbeidsinntektOgArbeidstid.beregnetArbeidstid
        avhengigeAvSøknadId shouldContain ReellArbeidssøker.minimumVanligArbeidstid
    }
}
