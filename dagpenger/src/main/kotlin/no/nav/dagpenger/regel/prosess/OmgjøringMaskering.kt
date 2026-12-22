package no.nav.dagpenger.regel.prosess

import no.nav.dagpenger.aktivitetslogg.SpesifikkKontekst
import no.nav.dagpenger.opplysning.Maskering
import no.nav.dagpenger.opplysning.Opplysning
import no.nav.dagpenger.opplysning.Opplysningstype
import no.nav.dagpenger.opplysning.ProsessPlugin
import no.nav.dagpenger.regel.RegelverkDagpenger
import no.nav.dagpenger.regel.regelsett.vilkår.KravPåDagpenger.harLøpendeRett
import no.nav.dagpenger.regel.regelsett.vilkår.Søknadstidspunkt

/**
 * Ved omgjøring av et avslag skal vurderingen gjøres på nytt, ikke arves.
 * Et avslag vurderes helt på nytt. Søknadsopplysningene beholdes, resten hentes og vurderes på nytt.
 */
class OmgjøringMaskeringPlugin : ProsessPlugin {
    override fun maskeringer() =
        listOf(
            AvslagMaskering(
                vurderinger =
                    buildSet {
                        addAll(RegelverkDagpenger.produserer)
                        removeAll(RegelverkDagpenger.produsererAvhengigAv(Søknadstidspunkt.søknadIdOpplysningstype))
                        removeAll(setOf(Søknadstidspunkt.søknadIdOpplysningstype, Søknadstidspunkt.prøvingsdato, harLøpendeRett))
                    },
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
