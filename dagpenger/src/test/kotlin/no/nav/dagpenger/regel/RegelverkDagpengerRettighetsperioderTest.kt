package no.nav.dagpenger.regel

import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import no.nav.dagpenger.dato.januar
import no.nav.dagpenger.dato.juni
import no.nav.dagpenger.dato.november
import no.nav.dagpenger.opplysning.Faktum
import no.nav.dagpenger.opplysning.Gyldighetsperiode
import no.nav.dagpenger.opplysning.Opplysninger
import no.nav.dagpenger.regel.regelsett.vilkår.Eksport
import no.nav.dagpenger.regel.regelsett.vilkår.Etablering
import no.nav.dagpenger.regel.regelsett.vilkår.KravPåDagpenger
import no.nav.dagpenger.regel.regelsett.vilkår.Minsteinntekt.minsteinntekt
import no.nav.dagpenger.regel.regelsett.vilkår.Utdanning
import no.nav.dagpenger.regel.regelsett.vilkår.Verneplikt.oppfyllerKravetTilVerneplikt
import no.nav.dagpenger.regel.regelsett.vilkår.Verneplikt.skalBrukeVerneplikt
import org.junit.jupiter.api.Test
import java.time.LocalDate

internal class RegelverkDagpengerRettighetsperioderTest {
    @Test
    fun `generer rettighetsperioder`() {
        val innvilgelse = Opplysninger()
        innvilgelse.leggTil(
            Faktum(
                KravPåDagpenger.harLøpendeRett,
                true,
                Gyldighetsperiode(
                    fom = 24.november(2025),
                ),
            ),
        )
        val stans = Opplysninger.basertPå(innvilgelse)
        stans.leggTil(
            Faktum(
                KravPåDagpenger.harLøpendeRett,
                false,
                Gyldighetsperiode(
                    fom = 8.juni(2026),
                ),
            ),
        )
        val revurdering = Opplysninger.basertPå(stans)
        revurdering.leggTil(
            Faktum(
                KravPåDagpenger.harLøpendeRett,
                true,
                Gyldighetsperiode(
                    fom = 24.november(2025),
                ),
            ),
        )

        with(RegelverkDagpenger.rettighetsperioder(innvilgelse)) {
            this.shouldHaveSize(1)
            this.first().fraOgMed shouldBe 24.november(2025)
            this.first().tilOgMed shouldBe LocalDate.MAX
            this.first().harRett shouldBe true
        }

        with(RegelverkDagpenger.rettighetsperioder(stans)) {
            this.shouldHaveSize(2)
            this.first().fraOgMed shouldBe 24.november(2025)
            this.first().tilOgMed shouldBe 7.juni(2026)
            this.first().harRett shouldBe true

            this.last().fraOgMed shouldBe 8.juni(2026)
            this.last().tilOgMed shouldBe LocalDate.MAX
            this.last().harRett shouldBe false
        }

        with(RegelverkDagpenger.rettighetsperioder(revurdering)) {
            this.shouldHaveSize(1)
            this.first().fraOgMed shouldBe 24.november(2025)
            this.first().tilOgMed shouldBe LocalDate.MAX
            this.first().harRett shouldBe true
        }
    }

    @Test
    fun `rettighetsgrunnlag er tomt uten rett og følger opplysningenes egne perioder`() {
        val fom = 24.november(2025)
        val opplysninger = Opplysninger()
        opplysninger.leggTil(Faktum(KravPåDagpenger.harLøpendeRett, true, Gyldighetsperiode(fom, 7.juni(2026))))
        opplysninger.leggTil(Faktum(KravPåDagpenger.harLøpendeRett, false, Gyldighetsperiode(8.juni(2026))))
        opplysninger.leggTil(Faktum(minsteinntekt, true))
        opplysninger.leggTil(Faktum(oppfyllerKravetTilVerneplikt, true))
        opplysninger.leggTil(Faktum(skalBrukeVerneplikt, true, Gyldighetsperiode(fom, 7.juni(2026))))
        opplysninger.leggTil(Faktum(skalBrukeVerneplikt, false, Gyldighetsperiode(8.juni(2026))))

        RegelverkDagpenger.rettighetsgrunnlag(opplysninger).map { Triple(it.grunnlag, it.fraOgMed, it.tilOgMed) } shouldBe
            listOf(Triple(DagpengerRettighetsgrunnlag.Verneplikt, fom, 7.juni(2026)))
    }

    @Test
    fun `utdanning midt i en rettighetsperiode gir egen periode ved siden av ordinært grunnlag`() {
        val fom = 24.november(2025)
        val utdanningFom = 1.januar(2026)
        val utdanningTom = 31.januar(2026)
        val opplysninger = Opplysninger()
        opplysninger.leggTil(Faktum(KravPåDagpenger.harLøpendeRett, true, Gyldighetsperiode(fom)))
        opplysninger.leggTil(Faktum(minsteinntekt, true))
        opplysninger.leggTil(Faktum(skalBrukeVerneplikt, false))
        opplysninger.leggTil(Faktum(Utdanning.tarUtdanning, true, Gyldighetsperiode(utdanningFom, utdanningTom)))
        opplysninger.leggTil(Faktum(Utdanning.godkjentUnntakForUtdanning, true, Gyldighetsperiode(utdanningFom, utdanningTom)))

        RegelverkDagpenger.rettighetsgrunnlag(opplysninger).map { Triple(it.grunnlag, it.fraOgMed, it.tilOgMed) } shouldBe
            listOf(
                Triple(DagpengerRettighetsgrunnlag.Ordinær, fom, LocalDate.MAX),
                Triple(DagpengerRettighetsgrunnlag.Utdanning, utdanningFom, utdanningTom),
            )
    }

    @Test
    fun `etablering og eksport kommer i tillegg til ordinært grunnlag`() {
        val fom = 24.november(2025)
        val opplysninger = Opplysninger()
        opplysninger.leggTil(Faktum(KravPåDagpenger.harLøpendeRett, true, Gyldighetsperiode(fom)))
        opplysninger.leggTil(Faktum(minsteinntekt, true))
        opplysninger.leggTil(Faktum(skalBrukeVerneplikt, false))
        opplysninger.leggTil(Faktum(Etablering.etableringGodkjent, true))
        opplysninger.leggTil(Faktum(Eksport.oppfyllerVilkårForEksport, true))

        RegelverkDagpenger.rettighetsgrunnlag(opplysninger).map { it.grunnlag }.toSet() shouldBe
            setOf(DagpengerRettighetsgrunnlag.Ordinær, DagpengerRettighetsgrunnlag.Etablering, DagpengerRettighetsgrunnlag.Eksport)
    }
}
