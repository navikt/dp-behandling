package no.nav.dagpenger.regel.prosess

import no.nav.dagpenger.aktivitetslogg.SpesifikkKontekst
import no.nav.dagpenger.opplysning.Maskering
import no.nav.dagpenger.opplysning.Opplysning
import no.nav.dagpenger.opplysning.Opplysningstype
import no.nav.dagpenger.opplysning.ProsessPlugin
import no.nav.dagpenger.opplysning.skjulPerioder
import no.nav.dagpenger.regel.RegelverkDagpenger
import no.nav.dagpenger.regel.regelsett.vilkår.KravPåDagpenger.harLøpendeRett
import no.nav.dagpenger.regel.regelsett.vilkår.Minsteinntekt
import no.nav.dagpenger.regel.regelsett.vilkår.Søknadstidspunkt

/**
 * Ved omgjøring skal vurderinger som hviler på et overstyrt eller oppdatert grunnlag gjøres på nytt, ikke arves.
 * - Et avslag vurderes helt på nytt. Søknadsopplysningene beholdes, resten hentes og vurderes på nytt.
 * - Ny inntekt i omgjøringen gir ny vurdering av minsteinntekt.
 */
class OmgjøringMaskeringPlugin : ProsessPlugin {
    override fun maskeringer() =
        listOf(
            AvslagMaskering(
                vurderinger =
                    RegelverkDagpenger.produserer -
                        RegelverkDagpenger.produsererAvhengigAv(Søknadstidspunkt.søknadIdOpplysningstype) -
                        setOf(Søknadstidspunkt.søknadIdOpplysningstype, Søknadstidspunkt.prøvingsdato, harLøpendeRett),
            ),
            NyInntektMaskering(
                inntekt = Minsteinntekt.inntektFraSkatt,
                vurderinger = Minsteinntekt.regelsett.produserer,
            ),
        )

    override fun toSpesifikkKontekst() = SpesifikkKontekst("OmgjøringMaskeringPlugin")
}

/** Skjuler alle vurderinger arvet fra et avslag, det vil si en forrige behandling uten rett til dagpenger i noen periode. */
class AvslagMaskering(
    private val vurderinger: Set<Opplysningstype<*>>,
) : Maskering {
    override val leserFra = emptySet<Opplysningstype<*>>()

    override fun gjelderFor(type: Opplysningstype<*>) = type in vurderinger

    override fun maskerArvede(
        type: Opplysningstype<*>,
        arvede: List<Opplysning<*>>,
        kilde: Maskering.Kilde,
    ): List<Opplysning<*>> {
        val rettighetsperioder = kilde.arvede(harLøpendeRett)
        val erAvslag = rettighetsperioder.isNotEmpty() && rettighetsperioder.none { it.verdi }
        return if (erAvslag) emptyList() else arvede
    }
}

/** Skjuler arvede vurderinger der denne behandlingen har fått ny inntekt, slik at de vurderes på nytt. */
class NyInntektMaskering(
    private val inntekt: Opplysningstype<*>,
    private val vurderinger: Set<Opplysningstype<*>>,
) : Maskering {
    override val leserFra = setOf(inntekt)

    override fun gjelderFor(type: Opplysningstype<*>) = type in vurderinger

    override fun maskerArvede(
        type: Opplysningstype<*>,
        arvede: List<Opplysning<*>>,
        kilde: Maskering.Kilde,
    ): List<Opplysning<*>> = arvede.skjulPerioder(kilde.gjeldendeEgne(inntekt).map { it.gyldighetsperiode })
}
