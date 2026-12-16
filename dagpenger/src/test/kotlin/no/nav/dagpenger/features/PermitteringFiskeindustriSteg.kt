package no.nav.dagpenger.features

import io.cucumber.java.BeforeStep
import io.cucumber.java8.No
import io.kotest.matchers.shouldBe
import no.nav.dagpenger.dato.mai
import no.nav.dagpenger.opplysning.Faktum
import no.nav.dagpenger.opplysning.Opplysning
import no.nav.dagpenger.opplysning.Opplysninger
import no.nav.dagpenger.opplysning.Testprosess.Companion.lagTestprosess
import no.nav.dagpenger.opplysning.regelkjøring.Regelkjøring
import no.nav.dagpenger.regel.regelsett.vilkår.PermitteringFraFiskeindustrien
import no.nav.dagpenger.regel.regelsett.vilkår.Rettighetstype
import no.nav.dagpenger.regel.regelsett.vilkår.Søknadstidspunkt
import no.nav.dagpenger.regel.regelsett.vilkår.Verneplikt

class PermitteringFiskeindustriSteg : No {
    private val fraDato = 23.mai(2024)
    private val regelsett =
        listOf(
            vernepliktErIkkeGunstigstStub,
            PermitteringFraFiskeindustrien.regelsett,
            Rettighetstype.regelsett,
            Søknadstidspunkt.regelsett,
            Verneplikt.regelsett,
        )
    private val opplysninger = Opplysninger()
    private lateinit var regelkjøring: Regelkjøring

    @BeforeStep
    fun kjørRegler() {
        regelkjøring = lagTestprosess(fraDato, opplysninger, regelsett)
    }

    init {
        Gitt("at søker har {boolsk} om dagpenger under permittering fra fiskeindustrien") { søkt: Boolean ->
            opplysninger
                .leggTil(
                    Faktum(Rettighetstype.skalPermitteringFiskeforedlingVurderes, søkt) as Opplysning<*>,
                ).also { regelkjøring.evaluer() }
        }

        Og("saksbehandler vurderer at søker har {boolsk} til permittering fra fiskeindustrien") { årsak: Boolean ->
            opplysninger
                .leggTil(Faktum(PermitteringFraFiskeindustrien.godkjentÅrsakPermitteringFraFiskindustri, årsak) as Opplysning<*>)
                .also { regelkjøring.evaluer() }
        }

        Og("vurderer at søker har {boolsk} permittering fra fiskeindustrien") { midlertidig: Boolean ->
            opplysninger
                .leggTil(Faktum(PermitteringFraFiskeindustrien.erPermitteringenFraFiskeindustriMidlertidig, midlertidig) as Opplysning<*>)
                .also { regelkjøring.evaluer() }
        }

        Så("skal søker få {boolsk} av permittering fra fiskeindustrien") { utfall: Boolean ->
            // Vilkåret finnes ikke når permittering fra fiskeindustrien ikke skal vurderes
            (
                opplysninger
                    .finnNullableOpplysning(
                        PermitteringFraFiskeindustrien.oppfyllerKravetTilPermitteringFiskeindustri,
                    )?.verdi ?: false
            ) shouldBe
                utfall
        }
    }
}
