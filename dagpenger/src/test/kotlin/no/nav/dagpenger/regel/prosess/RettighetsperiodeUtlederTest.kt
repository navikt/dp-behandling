package no.nav.dagpenger.regel.prosess

import io.kotest.matchers.shouldBe
import no.nav.dagpenger.dato.januar
import no.nav.dagpenger.opplysning.Boolsk
import no.nav.dagpenger.opplysning.Faktum
import no.nav.dagpenger.opplysning.Gyldighetsperiode
import no.nav.dagpenger.opplysning.Opplysning
import no.nav.dagpenger.opplysning.Opplysningstype
import no.nav.dagpenger.opplysning.PeriodisertVerdi
import no.nav.dagpenger.uuid.UUIDv7
import kotlin.test.Test

class RettighetsperiodeUtlederTest {
    private val type = Opplysningstype.boolsk(Opplysningstype.Id(UUIDv7.ny(), Boolsk), "harLøpendeRett")

    private fun eksisterende(
        verdi: Boolean,
        gyldighetsperiode: Gyldighetsperiode,
    ): Opplysning<Boolean> = Faktum(type, verdi, gyldighetsperiode)

    @Test
    fun `ingen kandidatperioder gir ingen nye rettighetsperioder`() {
        val nye =
            RettighetsperiodeUtleder.utledNyeRettighetsperioder(
                eksisterende = emptyList(),
                kandidatperioder = emptyList(),
            )

        nye shouldBe emptyList()
    }

    @Test
    fun `kandidatperiode uten eksisterende blir en ny rettighetsperiode`() {
        val kandidat = PeriodisertVerdi(1.januar(2018), verdi = true)

        val nye =
            RettighetsperiodeUtleder.utledNyeRettighetsperioder(
                eksisterende = emptyList(),
                kandidatperioder = listOf(kandidat),
            )

        nye shouldBe listOf(NyRettighetsperiode(Gyldighetsperiode(1.januar(2018)), true))
    }

    @Test
    fun `kandidatperiode som er kant-i-kant og har lik verdi som forrige eksisterende slås sammen`() {
        val eksisterende = eksisterende(true, Gyldighetsperiode(1.januar(2018), 10.januar(2018)))
        val kandidat = PeriodisertVerdi(11.januar(2018), verdi = true)

        val nye =
            RettighetsperiodeUtleder.utledNyeRettighetsperioder(
                eksisterende = listOf(eksisterende),
                kandidatperioder = listOf(kandidat),
            )

        nye shouldBe listOf(NyRettighetsperiode(Gyldighetsperiode(1.januar(2018)), true))
    }

    @Test
    fun `kandidatperiode med ulik verdi enn forrige eksisterende slås ikke sammen`() {
        val eksisterende = eksisterende(false, Gyldighetsperiode(1.januar(2018), 10.januar(2018)))
        val kandidat = PeriodisertVerdi(11.januar(2018), verdi = true)

        val nye =
            RettighetsperiodeUtleder.utledNyeRettighetsperioder(
                eksisterende = listOf(eksisterende),
                kandidatperioder = listOf(kandidat),
            )

        nye shouldBe listOf(NyRettighetsperiode(Gyldighetsperiode(11.januar(2018)), true))
    }

    @Test
    fun `kandidatperiode rett før siste eksisterende periode med lik verdi slås ikke sammen bakover`() {
        val eksisterende = eksisterende(true, Gyldighetsperiode(11.januar(2018)))
        val kandidater =
            listOf(
                PeriodisertVerdi(1.januar(2018), 10.januar(2018), true),
                PeriodisertVerdi(11.januar(2018), 20.januar(2018), false),
            )

        val nye =
            RettighetsperiodeUtleder.utledNyeRettighetsperioder(
                eksisterende = listOf(eksisterende),
                kandidatperioder = kandidater,
            )

        nye shouldBe
            listOf(
                NyRettighetsperiode(Gyldighetsperiode(1.januar(2018), 10.januar(2018)), true),
                NyRettighetsperiode(Gyldighetsperiode(11.januar(2018), 20.januar(2018)), false),
            )
    }

    @Test
    fun `dropper kandidatperiode med samme fraOgMed og verdi som eksisterende`() {
        val eksisterende = eksisterende(true, Gyldighetsperiode(1.januar(2018)))
        val kandidat = PeriodisertVerdi(1.januar(2018), verdi = true)

        val nye =
            RettighetsperiodeUtleder.utledNyeRettighetsperioder(
                eksisterende = listOf(eksisterende),
                kandidatperioder = listOf(kandidat),
            )

        nye shouldBe emptyList()
    }

    @Test
    fun `siste kant-i-kant kandidatperiode med lik verdi og åpen sluttdato utvides til å dekke forrige`() {
        // Begge periodene legges til (Opplysninger sitt eget overlapp-baserte "uterstatning"-mekanikk
        // sørger for at den forrige blir overskrevet når den siste utvides til å dekke den),
        // så vi forventer to elementer her, der det siste dekker hele det sammenslåtte tidsrommet.
        val kandidater =
            listOf(
                PeriodisertVerdi(1.januar(2018), 10.januar(2018), true),
                PeriodisertVerdi(11.januar(2018), verdi = true),
            )

        val nye =
            RettighetsperiodeUtleder.utledNyeRettighetsperioder(
                eksisterende = emptyList(),
                kandidatperioder = kandidater,
            )

        nye shouldBe
            listOf(
                NyRettighetsperiode(Gyldighetsperiode(1.januar(2018), 10.januar(2018)), true),
                NyRettighetsperiode(Gyldighetsperiode(1.januar(2018)), true),
            )
    }

    @Test
    fun `beholder ikke en lengre eksisterende periode når resten er uavklart`() {
        val eksisterende = eksisterende(true, Gyldighetsperiode(1.januar(2018)))
        val kandidat = PeriodisertVerdi(1.januar(2018), 3.januar(2018), true)

        val nye =
            RettighetsperiodeUtleder.utledNyeRettighetsperioder(
                eksisterende = listOf(eksisterende),
                kandidatperioder = listOf(kandidat),
            )

        nye shouldBe listOf(NyRettighetsperiode(Gyldighetsperiode(1.januar(2018), 3.januar(2018)), true))
    }

    @Test
    fun `beholder en lengre eksisterende periode når neste kandidat tar over resten`() {
        val eksisterende = eksisterende(true, Gyldighetsperiode(1.januar(2018)))
        val kandidater =
            listOf(
                PeriodisertVerdi(1.januar(2018), 3.januar(2018), true),
                PeriodisertVerdi(4.januar(2018), verdi = false),
            )

        val nye =
            RettighetsperiodeUtleder.utledNyeRettighetsperioder(
                eksisterende = listOf(eksisterende),
                kandidatperioder = kandidater,
            )

        nye shouldBe listOf(NyRettighetsperiode(Gyldighetsperiode(4.januar(2018)), false))
    }
}
