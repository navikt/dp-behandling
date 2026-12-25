package no.nav.dagpenger.regel.regelsett.fastsetting

import no.nav.dagpenger.avklaring.Kontrollpunkt
import no.nav.dagpenger.avklaring.KontrollpunktForAlleDatoer
import no.nav.dagpenger.opplysning.Saksbehandlerkilde
import no.nav.dagpenger.opplysning.dsl.fastsettelse
import no.nav.dagpenger.opplysning.folketrygden
import no.nav.dagpenger.opplysning.regel.somUtgangspunkt
import no.nav.dagpenger.regel.Avklaringspunkter.BeregnetArbeidstid
import no.nav.dagpenger.regel.Avklaringspunkter.TapAvArbeidstidBeregningsregel
import no.nav.dagpenger.regel.Porter
import no.nav.dagpenger.regel.regelsett.vilkår.TapAvArbeidsinntektOgArbeidstid.beregnetArbeidstid
import no.nav.dagpenger.regel.regelsett.vilkår.TapAvArbeidsinntektOgArbeidstid.beregningsregel12mnd
import no.nav.dagpenger.regel.regelsett.vilkår.TapAvArbeidsinntektOgArbeidstid.beregningsregel36mnd
import no.nav.dagpenger.regel.regelsett.vilkår.TapAvArbeidsinntektOgArbeidstid.beregningsregel6mnd
import no.nav.dagpenger.regel.regelsett.vilkår.Verneplikt.skalBrukeVerneplikt

object BeregnetArbeidstidFastsetting {
    val regelsett by lazy {
        fastsettelse(
            folketrygden.hjemmel(4, 3, "Beregning av arbeidstid", "Beregnet arbeidstid"),
        ) {
            forutsetter(Porter.minsteinntektEllerVerneplikt)
            skalRevurderes { it.mangler(beregnetArbeidstid) }

            // TODO: Dette bør bli en ENUM en gang i framtiden
            regel(beregningsregel6mnd) { somUtgangspunkt(true) }
            regel(beregningsregel12mnd) { somUtgangspunkt(false) }
            regel(beregningsregel36mnd) { somUtgangspunkt(false) }

            // TODO: Bør hentes fra noe, f.eks. innbyggerflate
            // Må ikke avhenge av søknadId, da maskeres den ved ny søknad
            regel(beregnetArbeidstid) { somUtgangspunkt(37.5) }

            avklaring(BeregnetArbeidstid)
            avklaring(TapAvArbeidstidBeregningsregel)

            ønsketResultat(beregnetArbeidstid, beregningsregel6mnd, beregningsregel12mnd, beregningsregel36mnd)
        }
    }

    val beregnetArbeidstidKontroll =
        Kontrollpunkt(avklaringkode = BeregnetArbeidstid) { opplysninger ->
            val erArbeidstidUtgangspunkt =
                opplysninger.har(beregnetArbeidstid) && opplysninger.finnOpplysning(beregnetArbeidstid).kilde !is Saksbehandlerkilde
            val skalVernepliktBrukes =
                opplysninger.har(skalBrukeVerneplikt) && opplysninger.finnOpplysning(skalBrukeVerneplikt).verdi
            erArbeidstidUtgangspunkt && !skalVernepliktBrukes
        }

    // Må se arvede opplysninger: beregningsreglene fastsettes ikke på nytt i senere behandlinger
    val TapArbeidstidBeregningsregelKontroll =
        KontrollpunktForAlleDatoer(avklaringkode = TapAvArbeidstidBeregningsregel) { opplysninger ->
            if (opplysninger.mangler(beregnetArbeidstid)) {
                return@KontrollpunktForAlleDatoer false
            }

            listOf(
                opplysninger.har(beregningsregel6mnd) && opplysninger.finnOpplysning(beregningsregel6mnd).verdi,
                opplysninger.har(beregningsregel12mnd) && opplysninger.finnOpplysning(beregningsregel12mnd).verdi,
                opplysninger.har(beregningsregel36mnd) && opplysninger.finnOpplysning(beregningsregel36mnd).verdi,
            ).count { it } != 1
        }
}
