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
import no.nav.dagpenger.regel.RegelverkDagpenger
import no.nav.dagpenger.regel.regelsett.fastsetting.PermitteringFastsetting
import no.nav.dagpenger.regel.regelsett.vilkår.Permittering
import no.nav.dagpenger.regel.regelsett.vilkår.Rettighetstype

class PermitteringSteg : No {
    private val fraDato = 23.mai(2024)
    private val regelsett =
        RegelverkDagpenger.regelsettFor(Permittering.oppfyllerKravetTilPermittering) +
            RegelverkDagpenger.regelsettFor(PermitteringFastsetting.permitteringsperiode)
    private val opplysninger = Opplysninger()
    private lateinit var regelkjøring: Regelkjøring

    @BeforeStep
    fun kjørRegler() {
        regelkjøring = lagTestprosess(fraDato, opplysninger, regelsett)
    }

    init {
        Gitt("at søker har {boolsk} om dagpenger under permittering") { søkt: Boolean ->
            opplysninger.leggTil(Faktum(Rettighetstype.skalPermitteringVurderes, søkt) as Opplysning<*>).also { regelkjøring.evaluer() }
        }

        Og("saksbehandler vurderer at søker har {boolsk} til permittering") { årsak: Boolean ->
            opplysninger.leggTil(Faktum(Permittering.godkjentPermitteringsårsak, årsak) as Opplysning<*>).also { regelkjøring.evaluer() }
        }

        Og("vurderer at søker har {boolsk} permittering") { midlertidig: Boolean ->
            opplysninger
                .leggTil(Faktum(Permittering.erPermitteringenMidlertidig, midlertidig) as Opplysning<*>)
                .also { regelkjøring.evaluer() }
        }

        Så("skal søker få {boolsk} av permittering") { utfall: Boolean ->
            // Vilkåret finnes ikke når permittering ikke skal vurderes
            (opplysninger.finnNullableOpplysning(Permittering.oppfyllerKravetTilPermittering)?.verdi ?: false) shouldBe utfall
        }
    }
}
