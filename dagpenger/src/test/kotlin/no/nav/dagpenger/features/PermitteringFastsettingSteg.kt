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
import no.nav.dagpenger.regel.regelsett.vilkår.Søknadstidspunkt.prøvingsdato

class PermitteringFastsettingSteg : No {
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
        Gitt("at søker skal innvilges {boolsk} med permittering") { søkt: Boolean ->
            opplysninger.leggTil(Faktum(prøvingsdato, fraDato))
            opplysninger.leggTil(Faktum(Rettighetstype.skalPermitteringVurderes, true))
            opplysninger.leggTil(Faktum(Permittering.oppfyllerKravetTilPermittering, søkt) as Opplysning<*>).also { regelkjøring.evaluer() }
        }

        Så("skal søker få {int} uker med permittering") { uker: Int ->
            if (uker > 0) {
                opplysninger.finnOpplysning(PermitteringFastsetting.permitteringsperiode).verdi shouldBe uker
            }
        }
    }
}
