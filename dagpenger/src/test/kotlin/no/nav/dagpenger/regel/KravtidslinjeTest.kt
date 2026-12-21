package no.nav.dagpenger.regel

import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import no.nav.dagpenger.dato.januar
import no.nav.dagpenger.opplysning.Boolsk
import no.nav.dagpenger.opplysning.Faktum
import no.nav.dagpenger.opplysning.Gyldighetsperiode
import no.nav.dagpenger.opplysning.Opplysninger
import no.nav.dagpenger.opplysning.Opplysningstype
import no.nav.dagpenger.opplysning.PeriodisertVerdi
import no.nav.dagpenger.opplysning.Regelverk
import no.nav.dagpenger.opplysning.RegelverkType
import no.nav.dagpenger.opplysning.dsl.vilkår
import no.nav.dagpenger.opplysning.regel.somUtgangspunkt
import no.nav.dagpenger.regel.prosess.Krav
import no.nav.dagpenger.regel.prosess.Kravtidslinje
import no.nav.dagpenger.uuid.UUIDv7
import java.time.LocalDate
import kotlin.test.Test

class KravtidslinjeTest {
    private fun boolsk(navn: String) = Opplysningstype.boolsk(Opplysningstype.Id(UUIDv7.ny(), Boolsk), navn)

    private val flagg = boolsk("flagg")
    private val grunnvilkår = boolsk("grunnvilkår")
    private val eksport = boolsk("eksport")
    private val irrelevant = boolsk("irrelevant")

    private val regelverk =
        Regelverk(
            RegelverkType("Test"),
            regelsett =
                arrayOf(
                    vilkår("grunnvilkår") { utfall(grunnvilkår) { somUtgangspunkt(true) } },
                    vilkår("eksport") {
                        utfall(eksport) { somUtgangspunkt(true) }
                        påvirkerResultat { it.erSann(flagg) }
                    },
                ),
        )

    @Test
    fun `krav som ikke endrer seg gir én periode`() {
        val opplysninger =
            Opplysninger().apply {
                leggTil(Faktum(grunnvilkår, true, Gyldighetsperiode(1.januar(2018))))
            }

        val krav = Kravtidslinje.fra(regelverk, opplysninger)

        krav.perioder shouldBe listOf(PeriodisertVerdi(1.januar(2018), LocalDate.MAX, Krav(setOf(grunnvilkår))))
        krav.vilkår shouldBe setOf(grunnvilkår)
    }

    @Test
    fun `vilkår som kommer senere gir nytt krav fra og med datoen det kommer`() {
        val opplysninger =
            Opplysninger().apply {
                leggTil(Faktum(grunnvilkår, true, Gyldighetsperiode(1.januar(2018))))
                leggTil(Faktum(flagg, true, Gyldighetsperiode(4.januar(2018))))
            }

        val krav = Kravtidslinje.fra(regelverk, opplysninger)

        krav.perioder shouldBe
            listOf(
                PeriodisertVerdi(1.januar(2018), 3.januar(2018), Krav(setOf(grunnvilkår))),
                PeriodisertVerdi(4.januar(2018), LocalDate.MAX, Krav(setOf(grunnvilkår, eksport))),
            )
        krav.vilkår shouldBe setOf(grunnvilkår, eksport)
    }

    @Test
    fun `vilkår som faller bort igjen gir krav bare i perioden det gjelder`() {
        val opplysninger =
            Opplysninger().apply {
                leggTil(Faktum(grunnvilkår, true, Gyldighetsperiode(1.januar(2018))))
                leggTil(Faktum(flagg, true, Gyldighetsperiode(4.januar(2018), 10.januar(2018))))
            }

        val krav = Kravtidslinje.fra(regelverk, opplysninger)

        krav.perioder shouldBe
            listOf(
                PeriodisertVerdi(1.januar(2018), 3.januar(2018), Krav(setOf(grunnvilkår))),
                PeriodisertVerdi(4.januar(2018), 10.januar(2018), Krav(setOf(grunnvilkår, eksport))),
                PeriodisertVerdi(11.januar(2018), LocalDate.MAX, Krav(setOf(grunnvilkår))),
            )
    }

    @Test
    fun `opplysninger som ikke endrer kravet deler ikke opp tidslinja`() {
        val opplysninger =
            Opplysninger().apply {
                leggTil(Faktum(grunnvilkår, true, Gyldighetsperiode(1.januar(2018))))
                leggTil(Faktum(irrelevant, true, Gyldighetsperiode(5.januar(2018), 8.januar(2018))))
            }

        Kravtidslinje.fra(regelverk, opplysninger).perioder shouldHaveSize 1
    }

    @Test
    fun `krav er oppfylt når alle vilkår er vurdert og oppfylt`() {
        val krav = Krav(setOf(grunnvilkår, eksport))

        krav.erOppfylt(listOf(utfall(grunnvilkår, true), utfall(eksport, true))) shouldBe true
        krav.erOppfylt(listOf(utfall(grunnvilkår, true), utfall(eksport, false))) shouldBe false
    }

    @Test
    fun `krav kan ikke avgjøres så lenge et vilkår ikke er vurdert`() {
        val krav = Krav(setOf(grunnvilkår, eksport))

        krav.erOppfylt(emptyList()) shouldBe null
        krav.erOppfylt(listOf(utfall(grunnvilkår, true))) shouldBe null
    }

    private fun utfall(
        type: Opplysningstype<Boolean>,
        verdi: Boolean,
    ) = Faktum(type, verdi, Gyldighetsperiode(1.januar(2018)))
}
