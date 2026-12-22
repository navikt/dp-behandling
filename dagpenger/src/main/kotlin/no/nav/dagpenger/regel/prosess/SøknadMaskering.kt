package no.nav.dagpenger.regel.prosess

import no.nav.dagpenger.aktivitetslogg.SpesifikkKontekst
import no.nav.dagpenger.opplysning.Gyldighetsperiode
import no.nav.dagpenger.opplysning.Maskering
import no.nav.dagpenger.opplysning.Opplysning
import no.nav.dagpenger.opplysning.Opplysningstype
import no.nav.dagpenger.opplysning.ProsessPlugin
import no.nav.dagpenger.regel.RegelverkDagpenger
import no.nav.dagpenger.regel.regelsett.vilkår.Søknadstidspunkt
import java.time.LocalDate

/**
 * Én søknad har ett sett søknadsopplysninger og én prøvingsdato. Når en ny søknad behandles skal det hentes inn nye
 * verdier, også der saksbehandler har overstyrt verdien fra forrige søknad.
 */
class SøknadsopplysningerPlugin : ProsessPlugin {
    override fun maskeringer() =
        listOf(
            SøknadMaskering(
                søknadId = Søknadstidspunkt.søknadIdOpplysningstype,
                prøvingsdato = Søknadstidspunkt.prøvingsdato,
                søknadsopplysninger =
                    RegelverkDagpenger.produsererAvhengigAv(Søknadstidspunkt.søknadIdOpplysningstype) + Søknadstidspunkt.prøvingsdato,
            ),
        )

    override fun toSpesifikkKontekst() = SpesifikkKontekst("SøknadsopplysningerPlugin")
}

/** Skjuler søknadsopplysninger arvet fra forrige søknad fra den nye søknadens start. Egne verdier er alltid nyere og påvirkes ikke. */
class SøknadMaskering(
    private val søknadId: Opplysningstype<String>,
    private val prøvingsdato: Opplysningstype<LocalDate>,
    private val søknadsopplysninger: Set<Opplysningstype<*>>,
) : Maskering {
    override val leserFra = setOf(søknadId, prøvingsdato)

    override fun gjelderFor(type: Opplysningstype<*>) = type in søknadsopplysninger

    override fun maskerArvede(
        type: Opplysningstype<*>,
        arvede: List<Opplysning<*>>,
        kilde: Maskering.Kilde,
    ): List<Opplysning<*>> {
        val nyeSøknader = nyeSøknader(type, kilde)
        if (nyeSøknader.isEmpty()) return arvede

        return arvede.flatMap { opplysning ->
            opplysning.gyldighetsperiode.minus(nyeSøknader).map { periode ->
                if (periode == opplysning.gyldighetsperiode) opplysning else opplysning.medGyldighetsperiode(periode)
            }
        }
    }

    // Den arvede prøvingsdatoen skjules der den nye tar over. Før den er utledet skjules den fra søknadens start, slik at den kan utledes.
    private fun nyeSøknader(
        type: Opplysningstype<*>,
        kilde: Maskering.Kilde,
    ): List<Gyldighetsperiode> {
        val søknader = kilde.gjeldendeEgne(søknadId).map { it.gyldighetsperiode }
        if (type != prøvingsdato) return søknader
        val nyPrøvingsdato = kilde.gjeldendeEgne(prøvingsdato).minOfOrNull { it.gyldighetsperiode.fraOgMed } ?: return søknader
        return listOf(Gyldighetsperiode(nyPrøvingsdato))
    }
}
