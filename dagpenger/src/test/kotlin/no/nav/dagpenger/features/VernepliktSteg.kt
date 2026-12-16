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
import no.nav.dagpenger.regel.regelsett.fastsetting.Dagpengegrunnlag
import no.nav.dagpenger.regel.regelsett.vilkår.Søknadstidspunkt
import no.nav.dagpenger.regel.regelsett.vilkår.Verneplikt

class VernepliktSteg : No {
    private val fraDato = 23.mai(2024)
    private val regelsett = listOf(vernepliktErIkkeGunstigstStub, Verneplikt.regelsett, Søknadstidspunkt.regelsett)
    private val opplysninger = Opplysninger()
    private lateinit var regelkjøring: Regelkjøring

    @BeforeStep
    fun kjørRegler() {
        regelkjøring = lagTestprosess(fraDato, opplysninger, regelsett)
    }

    init {
        Gitt("at søker har {boolsk} om dagpenger under verneplikt") { søkt: Boolean ->
            opplysninger.leggTil(Faktum<Boolean>(Verneplikt.avtjentVerneplikt, søkt) as Opplysning<*>).also { regelkjøring.evaluer() }
        }

        Gitt("at grunnlaget for verneplikt er {boolsk} sammenlignet med dagpengegrunnlaget") { gunstigst: Boolean ->
            opplysninger
                .leggTil(Faktum<Boolean>(Dagpengegrunnlag.grunnlagForVernepliktErGunstigst, gunstigst) as Opplysning<*>)
                .also { regelkjøring.evaluer() }
        }

        Så("skal søker ha valgt vernepliktsregler {boolsk}") { valgt: Boolean ->
            opplysninger.finnOpplysning(Verneplikt.skalBrukeVerneplikt).verdi shouldBe valgt
        }

        Så("skal søker få {boolsk} av verneplikt") { utfall: Boolean ->
            val faktum = opplysninger.finnOpplysning(Verneplikt.oppfyllerKravetTilVerneplikt)
            faktum.verdi shouldBe utfall
        }
    }
}
