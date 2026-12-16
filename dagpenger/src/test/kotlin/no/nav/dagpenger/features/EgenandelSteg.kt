package no.nav.dagpenger.features

import io.cucumber.java.BeforeStep
import io.cucumber.java8.No
import io.kotest.matchers.shouldBe
import no.nav.dagpenger.dato.mai
import no.nav.dagpenger.opplysning.Faktum
import no.nav.dagpenger.opplysning.Opplysninger
import no.nav.dagpenger.opplysning.Testprosess.Companion.lagTestprosess
import no.nav.dagpenger.opplysning.regelkjøring.Regelkjøring
import no.nav.dagpenger.opplysning.verdier.Beløp
import no.nav.dagpenger.regel.RegelverkDagpenger
import no.nav.dagpenger.regel.regelsett.fastsetting.DagpengenesStørrelse
import no.nav.dagpenger.regel.regelsett.fastsetting.Egenandel
import no.nav.dagpenger.regel.regelsett.vilkår.PermitteringFraFiskeindustrien
import no.nav.dagpenger.regel.regelsett.vilkår.PermitteringFraFiskeindustrien.oppfyllerKravetTilPermitteringFiskeindustri
import no.nav.dagpenger.regel.regelsett.vilkår.Rettighetstype.skalPermitteringFiskeforedlingVurderes
import no.nav.dagpenger.regel.regelsett.vilkår.Søknadstidspunkt.prøvingsdato

class EgenandelSteg : No {
    private val fraDato = 10.mai(2024)
    private val regelsett =
        RegelverkDagpenger.regelsettFor(Egenandel.egenandel) + PermitteringFraFiskeindustrien.regelsett
    private val opplysninger: Opplysninger = Opplysninger()
    private lateinit var regelkjøring: Regelkjøring

    @BeforeStep
    fun kjørRegler() {
        regelkjøring = lagTestprosess(fraDato, opplysninger, regelsett)
    }

    init {

        Gitt("at sats er {string}") { sats: String ->
            opplysninger.leggTil(Faktum(prøvingsdato, fraDato)).also { regelkjøring.evaluer() }
            opplysninger
                .leggTil(
                    Faktum(DagpengenesStørrelse.dagsatsEtterSamordningMedBarnetillegg, Beløp(sats.toBigDecimal())),
                ).also { regelkjøring.evaluer() }
        }
        Og("søker har ikke permittering fra fiskeindustrien") {
            opplysninger.apply {
                leggTil(Faktum(oppfyllerKravetTilPermitteringFiskeindustri, false))
                leggTil(Faktum(skalPermitteringFiskeforedlingVurderes, false))
                regelkjøring.evaluer()
            }
        }

        Og("søker har permittering fra fiskeindustrien") {
            opplysninger
                .apply {
                    leggTil(Faktum(oppfyllerKravetTilPermitteringFiskeindustri, true))
                    leggTil(Faktum(skalPermitteringFiskeforedlingVurderes, true))
                    regelkjøring.evaluer()
                }
        }

        Så("skal egenandel være {string}") { string: String ->
            opplysninger.finnOpplysning(Egenandel.egenandel).verdi shouldBe Beløp(string.toBigDecimal())
        }
    }
}
