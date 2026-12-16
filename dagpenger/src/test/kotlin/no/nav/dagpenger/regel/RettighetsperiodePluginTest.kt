package no.nav.dagpenger.regel
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import no.nav.dagpenger.dato.desember
import no.nav.dagpenger.dato.januar
import no.nav.dagpenger.dato.juni
import no.nav.dagpenger.dato.november
import no.nav.dagpenger.dato.oktober
import no.nav.dagpenger.opplysning.Boolsk
import no.nav.dagpenger.opplysning.Faktum
import no.nav.dagpenger.opplysning.Gyldighetsperiode
import no.nav.dagpenger.opplysning.Opplysninger
import no.nav.dagpenger.opplysning.Opplysningstype
import no.nav.dagpenger.opplysning.Prosesskontekst
import no.nav.dagpenger.opplysning.Regelverk
import no.nav.dagpenger.opplysning.RegelverkType
import no.nav.dagpenger.opplysning.dsl.vilkår
import no.nav.dagpenger.opplysning.regel.somUtgangspunkt
import no.nav.dagpenger.regel.prosess.RettighetsperiodePlugin
import no.nav.dagpenger.regel.regelsett.vilkår.KravPåDagpenger.harLøpendeRett
import no.nav.dagpenger.uuid.UUIDv7
import kotlin.test.Test

class RettighetsperiodePluginTest {
    private val utfall1 = Opplysningstype.boolsk(Opplysningstype.Id(UUIDv7.ny(), Boolsk), "boolsk")
    private val utfall2 = Opplysningstype.boolsk(Opplysningstype.Id(UUIDv7.ny(), Boolsk), "boolsk")

    private val regelverk =
        Regelverk(
            RegelverkType("Test"),
            regelsett =
                arrayOf(
                    vilkår("vilkår 2") {
                        utfall(utfall2) { somUtgangspunkt(true) }
                    },
                ),
        )

    @Test
    fun `lager ikke perioder når alle relevant vilkår mangler`() {
        val plugin = RettighetsperiodePlugin(regelverk)
        val opplysninger =
            Opplysninger().apply {
                leggTil(Faktum(utfall1, true, Gyldighetsperiode(1.januar(2018))))
                leggTil(Faktum(utfall2, true, Gyldighetsperiode(15.januar(2018))))
            }

        // Lag perioder av løpende rett
        plugin.regelkjøringFerdig(Prosesskontekst(opplysninger))

        val perioder = opplysninger.finnAlle(harLøpendeRett)

        perioder shouldHaveSize 1
        perioder[0].gyldighetsperiode shouldBe Gyldighetsperiode(15.januar(2018))
        perioder[0].verdi shouldBe true
    }

    @Test
    fun `lager bare perioder når alle relevant vilkår er vurdert `() {
        val plugin = RettighetsperiodePlugin(regelverk)
        val opplysninger =
            Opplysninger().apply {
                leggTil(Faktum(utfall1, true, Gyldighetsperiode(1.januar(2018))))
                leggTil(Faktum(utfall2, false, Gyldighetsperiode(1.januar(2018), 14.januar(2018))))
                leggTil(Faktum(utfall2, true, Gyldighetsperiode(15.januar(2018))))
            }

        // Lag perioder av løpende rett
        plugin.regelkjøringFerdig(Prosesskontekst(opplysninger))

        val perioder = opplysninger.finnAlle(harLøpendeRett)

        perioder shouldHaveSize 2
        perioder[0].gyldighetsperiode shouldBe Gyldighetsperiode(1.januar(2018), 14.januar(2018))
        perioder[0].verdi shouldBe false

        perioder[1].gyldighetsperiode shouldBe Gyldighetsperiode(15.januar(2018))
        perioder[1].verdi shouldBe true
    }

    @Test
    fun `lager riktige perioder`() {
        val plugin = RettighetsperiodePlugin(regelverk)
        val opplysninger =
            Opplysninger().apply {
                leggTil(Faktum(utfall1, true, Gyldighetsperiode(1.januar(2018))))
                leggTil(Faktum(utfall2, true, Gyldighetsperiode(1.januar(2018), 10.januar(2018))))
                leggTil(Faktum(utfall2, false, Gyldighetsperiode(11.januar(2018), 14.januar(2018))))
                leggTil(Faktum(utfall2, true, Gyldighetsperiode(15.januar(2018))))
            }

        // Lag perioder av løpende rett
        plugin.regelkjøringFerdig(Prosesskontekst(opplysninger))

        val perioder = opplysninger.finnAlle(harLøpendeRett)

        perioder shouldHaveSize 3
        perioder[0].gyldighetsperiode shouldBe Gyldighetsperiode(1.januar(2018), 10.januar(2018))
        perioder[0].verdi shouldBe true

        perioder[1].gyldighetsperiode shouldBe Gyldighetsperiode(11.januar(2018), 14.januar(2018))
        perioder[1].verdi shouldBe false

        perioder[2].gyldighetsperiode shouldBe Gyldighetsperiode(15.januar(2018))
        perioder[2].verdi shouldBe true
    }

    @Test
    fun `slår sammen flere nye kant-i-kant perioder med lik verdi beregnet i samme kjøring`() {
        val plugin = RettighetsperiodePlugin(regelverk, slåSammenLike = false)

        val opplysninger =
            Opplysninger().apply {
                leggTil(Faktum(utfall1, true, Gyldighetsperiode(1.januar(2018))))
                // To separate, kant-i-kant vilkårsopplysninger med lik verdi (true), som ellers ville
                // gitt to distinkte segmenter i tidslinja siden slåSammenLike er skrudd av
                leggTil(Faktum(utfall2, true, Gyldighetsperiode(1.januar(2018), 10.januar(2018))))
                leggTil(Faktum(utfall2, true, Gyldighetsperiode(11.januar(2018))))
            }

        plugin.regelkjøringFerdig(Prosesskontekst(opplysninger))

        val perioder = opplysninger.finnAlle(harLøpendeRett)

        perioder shouldHaveSize 1
        perioder[0].gyldighetsperiode shouldBe Gyldighetsperiode(1.januar(2018))
        perioder[0].verdi shouldBe true
    }

    @Test
    fun `slår sammen kant-i-kant perioder med lik verdi også når en av dem er lukket`() {
        val plugin = RettighetsperiodePlugin(regelverk, slåSammenLike = false)

        val opplysninger =
            Opplysninger().apply {
                leggTil(Faktum(utfall1, true, Gyldighetsperiode(1.januar(2018))))
                leggTil(Faktum(utfall2, true, Gyldighetsperiode(1.januar(2018), 10.januar(2018))))
                leggTil(Faktum(utfall2, true, Gyldighetsperiode(11.januar(2018), 20.januar(2018))))
                leggTil(Faktum(utfall2, true, Gyldighetsperiode(21.januar(2018))))
            }

        plugin.regelkjøringFerdig(Prosesskontekst(opplysninger))

        val perioder = opplysninger.finnAlle(harLøpendeRett)

        perioder shouldHaveSize 1
        perioder[0].gyldighetsperiode shouldBe Gyldighetsperiode(1.januar(2018))
    }

    private val regelverkMedToVilkår =
        Regelverk(
            RegelverkType("Test"),
            regelsett =
                arrayOf(
                    vilkår("vilkår 1") {
                        utfall(utfall1) { somUtgangspunkt(true) }
                    },
                    vilkår("vilkår 2") {
                        utfall(utfall2) { somUtgangspunkt(true) }
                    },
                ),
        )

    @Test
    fun `arvet ja-periode skal ikke hindre ny nei-periode fra tidligere dato`() {
        val plugin = RettighetsperiodePlugin(regelverkMedToVilkår)
        val forrige =
            Opplysninger.med(
                Faktum(harLøpendeRett, true, Gyldighetsperiode(22.juni(2026))),
                Faktum(utfall1, true, Gyldighetsperiode(22.juni(2026))),
                Faktum(utfall2, true, Gyldighetsperiode(22.juni(2026))),
            )
        val opplysninger =
            Opplysninger.basertPå(forrige).apply {
                leggTil(Faktum(utfall2, false, Gyldighetsperiode(26.oktober(2026), 6.desember(2026))))
            }

        plugin.regelkjøringFerdig(Prosesskontekst(opplysninger))

        val perioder = opplysninger.finnAlle(harLøpendeRett)

        perioder.map { it.gyldighetsperiode to it.verdi } shouldBe
            listOf(
                Gyldighetsperiode(22.juni(2026), 25.oktober(2026)) to true,
                Gyldighetsperiode(26.oktober(2026), 6.desember(2026)) to false,
            )
    }

    @Test
    fun `lager nei-periode fra tidspunkt før øvrige vilkår er vurdert`() {
        val plugin = RettighetsperiodePlugin(regelverkMedToVilkår)
        val forrige = Opplysninger.med(Faktum(harLøpendeRett, true, Gyldighetsperiode(22.juni(2026))))
        val opplysninger =
            Opplysninger.basertPå(forrige).apply {
                // Øvrige vilkår er bare vurdert i meldeperioden, slik regelkjøringen gjør for meldekort
                leggTil(Faktum(utfall1, true, Gyldighetsperiode(23.november(2026), 6.desember(2026))))
                // Saksbehandler setter vilkåret til nei fra 26.10
                leggTil(Faktum(utfall2, false, Gyldighetsperiode(26.oktober(2026), 6.desember(2026))))
            }

        plugin.regelkjøringFerdig(Prosesskontekst(opplysninger))

        val perioder = opplysninger.finnAlle(harLøpendeRett)

        perioder.map { it.gyldighetsperiode to it.verdi } shouldBe
            listOf(
                Gyldighetsperiode(22.juni(2026), 25.oktober(2026)) to true,
                Gyldighetsperiode(26.oktober(2026), 6.desember(2026)) to false,
            )
    }

    @Test
    fun `lager ikke nei-periode før rettigheten startet`() {
        val plugin = RettighetsperiodePlugin(regelverkMedToVilkår)
        val forrige = Opplysninger.med(Faktum(harLøpendeRett, true, Gyldighetsperiode(22.juni(2026))))
        val opplysninger =
            Opplysninger.basertPå(forrige).apply {
                leggTil(Faktum(utfall1, true, Gyldighetsperiode(22.juni(2026))))
                leggTil(Faktum(utfall2, false, Gyldighetsperiode(18.juni(2026))))
            }

        plugin.regelkjøringFerdig(Prosesskontekst(opplysninger))

        opplysninger.finnAlle(harLøpendeRett).map { it.gyldighetsperiode.fraOgMed to it.verdi } shouldBe
            listOf(22.juni(2026) to false)
    }
}
