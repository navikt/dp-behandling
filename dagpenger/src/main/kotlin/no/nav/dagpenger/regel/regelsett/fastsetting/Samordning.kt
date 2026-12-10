package no.nav.dagpenger.regel.regelsett.fastsetting

import no.nav.dagpenger.avklaring.Kontrollpunkt
import no.nav.dagpenger.opplysning.Opplysningssjekk
import no.nav.dagpenger.opplysning.Opplysningstype
import no.nav.dagpenger.opplysning.Opplysningstype.Companion.aldriSynlig
import no.nav.dagpenger.opplysning.OverlappStrategi
import no.nav.dagpenger.opplysning.dsl.fastsettelse
import no.nav.dagpenger.opplysning.folketrygden
import no.nav.dagpenger.opplysning.regel.addisjon
import no.nav.dagpenger.opplysning.regel.enAv
import no.nav.dagpenger.opplysning.regel.erSann
import no.nav.dagpenger.opplysning.regel.hvisSannMedResultat
import no.nav.dagpenger.opplysning.regel.innhentMed
import no.nav.dagpenger.opplysning.regel.somUtgangspunkt
import no.nav.dagpenger.opplysning.regel.substraksjonTilNull
import no.nav.dagpenger.opplysning.verdier.Beløp
import no.nav.dagpenger.opplysning.verdier.enhet.Enhet
import no.nav.dagpenger.regel.Avklaringspunkter
import no.nav.dagpenger.regel.Behov
import no.nav.dagpenger.regel.OpplysningsTyper
import no.nav.dagpenger.regel.Porter
import no.nav.dagpenger.regel.regelsett.vilkår.Søknadstidspunkt
import no.nav.dagpenger.regel.regelsett.vilkår.TapAvArbeidsinntektOgArbeidstid

private val visesHvisSamordning: Opplysningssjekk = { opplysninger -> opplysninger.finnAlle(Samordning.skalSamordnes).any { it.verdi } }

/**
 * § 4-25.Samordning med reduserte ytelser fra folketrygden, eller redusert avtalefestet pensjon
 */
object Samordning {
    val sykepenger =
        Opplysningstype.boolsk(
            OpplysningsTyper.sykepengerId,
            "Sykepenger etter lovens kapittel 8",
            behovId = Behov.Sykepenger,
            overlappStrategi = OverlappStrategi.BEVAR_HØYRE,
        )
    val pleiepenger =
        Opplysningstype.boolsk(
            OpplysningsTyper.pleiepengerId,
            "Pleiepenger etter lovens kapittel 9",
            behovId = Behov.Pleiepenger,
            overlappStrategi = OverlappStrategi.BEVAR_HØYRE,
        )
    val omsorgspenger =
        Opplysningstype.boolsk(
            OpplysningsTyper.omsorgspengerId,
            "Omsorgspenger etter lovens kapittel 9",
            behovId = Behov.Omsorgspenger,
            overlappStrategi = OverlappStrategi.BEVAR_HØYRE,
        )
    val opplæringspenger =
        Opplysningstype.boolsk(
            OpplysningsTyper.opplæringspengerId,
            "Opplæringspenger etter lovens kapittel 9",
            behovId = Behov.Opplæringspenger,
            overlappStrategi = OverlappStrategi.BEVAR_HØYRE,
        )
    val uføre =
        Opplysningstype.boolsk(
            OpplysningsTyper.uføreId,
            "Uføretrygd etter lovens kapittel 12",
            behovId = Behov.Uføre,
            overlappStrategi = OverlappStrategi.BEVAR_HØYRE,
        )
    val skalUføreSamordnes =
        Opplysningstype.boolsk(
            OpplysningsTyper.skalUføreSamordnesId,
            "Uføretrygden er gitt med virkningstidspunkt i inneværende år eller innenfor de to siste kalenderår",
            synlig = {
                it.finnAlle(uføre).any { uføre -> uføre.verdi }
            },
            overlappStrategi = OverlappStrategi.BEVAR_HØYRE,
        )
    val uføreBeløpSomSkalSamordnes =
        Opplysningstype.beløp(
            OpplysningsTyper.uføreBeløpSomSkalSamordnesId,
            "Uførebeløp som skal samordnes",
            synlig = {
                it.finnAlle(skalUføreSamordnes).any { skalSamordnes -> skalSamordnes.verdi }
            },
            overlappStrategi = OverlappStrategi.BEVAR_HØYRE,
        )
    val sumHvisUføreIkkeSkalSamordnes =
        Opplysningstype.beløp(
            OpplysningsTyper.sumHvisUføreIkkeSkalSamordnesId,
            "Sum hvis Uføre ikke skal samordnes",
            synlig = {
                it.finnAlle(skalUføreSamordnes).any { skalSamordnes -> skalSamordnes.verdi }
            },
            overlappStrategi = OverlappStrategi.BEVAR_HØYRE,
        )
    val foreldrepenger =
        Opplysningstype.boolsk(
            OpplysningsTyper.foreldrepengerId,
            "Foreldrepenger etter lovens kapittel 14",
            behovId = Behov.Foreldrepenger,
            overlappStrategi = OverlappStrategi.BEVAR_HØYRE,
        )
    val svangerskapspenger =
        Opplysningstype.boolsk(
            OpplysningsTyper.svangerskapspengerId,
            "Svangerskapspenger etter lovens kapittel 14",
            behovId = Behov.Svangerskapspenger,
            overlappStrategi = OverlappStrategi.BEVAR_HØYRE,
        )

    val sykepengerDagsats =
        Opplysningstype.beløp(
            OpplysningsTyper.sykepengerDagsatsId,
            "Sykepenger dagsats",
            synlig = { it.finnAlle(sykepenger).any { sykepenger -> sykepenger.verdi } },
            overlappStrategi = OverlappStrategi.BEVAR_HØYRE,
        )
    val pleiepengerDagsats =
        Opplysningstype.beløp(
            OpplysningsTyper.pleiepengerDagsatsId,
            "Pleiepenger dagsats",
            synlig = { it.finnAlle(pleiepenger).any { pleiepenger -> pleiepenger.verdi } },
            overlappStrategi = OverlappStrategi.BEVAR_HØYRE,
        )
    val omsorgspengerDagsats =
        Opplysningstype.beløp(
            OpplysningsTyper.omsorgspengerDagsatsId,
            "Omsorgspenger dagsats",
            synlig = { it.finnAlle(omsorgspenger).any { omsorgspenger -> omsorgspenger.verdi } },
            overlappStrategi = OverlappStrategi.BEVAR_HØYRE,
        )
    val opplæringspengerDagsats =
        Opplysningstype.beløp(
            OpplysningsTyper.opplæringspengerDagsatsId,
            "Opplæringspenger dagsats",
            synlig = { it.finnAlle(opplæringspenger).any { opplæringspenger -> opplæringspenger.verdi } },
            overlappStrategi = OverlappStrategi.BEVAR_HØYRE,
        )
    val uføreDagsats =
        Opplysningstype.beløp(
            OpplysningsTyper.uføreDagsatsId,
            "Uføre dagsats",
            synlig = { it.finnAlle(uføre).any { uføre -> uføre.verdi } },
            overlappStrategi = OverlappStrategi.BEVAR_HØYRE,
        )
    val foreldrepengerDagsats =
        Opplysningstype.beløp(
            OpplysningsTyper.foreldrepengerDagsatsId,
            "Foreldrepenger dagsats",
            synlig = { it.finnAlle(foreldrepenger).any { foreldrepenger -> foreldrepenger.verdi } },
            overlappStrategi = OverlappStrategi.BEVAR_HØYRE,
        )
    val svangerskapspengerDagsats =
        Opplysningstype.beløp(
            OpplysningsTyper.svangerskapspengerDagsatsId,
            "Svangerskapspenger dagsats",
            synlig = {
                it.finnAlle(svangerskapspenger).any { svangerskapspenger -> svangerskapspenger.verdi }
            },
            overlappStrategi = OverlappStrategi.BEVAR_HØYRE,
        )

    private val sumAndreYtelser =
        Opplysningstype.beløp(
            OpplysningsTyper.sumAndreYtelserId,
            "Sum andre ytelser",
            synlig = visesHvisSamordning,
            overlappStrategi = OverlappStrategi.BEVAR_HØYRE,
        )
    internal val skalSamordnes =
        Opplysningstype.boolsk(
            OpplysningsTyper.skalSamordnesId,
            "Medlem har reduserte ytelser fra folketrygden (Samordning)",
            synlig = aldriSynlig,
            overlappStrategi = OverlappStrategi.BEVAR_HØYRE,
        )

    internal val samordnetDagsats =
        Opplysningstype.beløp(
            OpplysningsTyper.samordnetDagsatsUtenBarnetilleggId,
            "Samordnet dagsats uten barnetillegg",
            synlig = visesHvisSamordning,
            overlappStrategi = OverlappStrategi.BEVAR_HØYRE,
        )
    val samordnetArbeidstid =
        Opplysningstype.desimaltall(
            OpplysningsTyper.antallTimerArbeidstidenSkalSamordnesMotId,
            "Antall timer arbeidstiden skal samordnes mot",
            synlig = visesHvisSamordning,
            enhet = Enhet.Timer,
            overlappStrategi = OverlappStrategi.BEVAR_HØYRE,
        )
    val samordnetBeregnetArbeidstid =
        Opplysningstype.desimaltall(
            OpplysningsTyper.samordnetFastsattArbeidstidId,
            "Samordnet fastsatt arbeidstid",
            synlig = visesHvisSamordning,
            enhet = Enhet.Timer,
            overlappStrategi = OverlappStrategi.BEVAR_HØYRE,
        )
    val utfallEtterSamordning =
        Opplysningstype.boolsk(
            OpplysningsTyper.utfallEtterSamordningId,
            "Utfall etter samordning",
            synlig = visesHvisSamordning,
            overlappStrategi = OverlappStrategi.BEVAR_HØYRE,
        )

    // Fulle dagpenger minus en/flere av reduserte ytelsene man mottar per samme dag (regnestykket)
    // avrundetDagsUtenBarnetillegg - sykepenger - pleiepenger - omsorgspenger - opplæringspenger - uføre - foreldrepenger - svangerskapspenger

    val regelsett by lazy {
        fastsettelse(
            folketrygden.hjemmel(
                kapittel = 4,
                paragraf = 25,
                tittel = "Samordning med reduserte ytelser fra folketrygden, eller redusert avtalefestet pensjon",
                kortnavn = "Samordning reduserte ytelser (Fastsettelse)",
            ),
        ) {
            forutsetter(Porter.minsteinntektEllerVerneplikt)

            regel(sykepenger) { innhentMed(Søknadstidspunkt.prøvingsdato) }
            regel(pleiepenger) { innhentMed(Søknadstidspunkt.prøvingsdato) }
            regel(omsorgspenger) { innhentMed(Søknadstidspunkt.prøvingsdato) }
            regel(opplæringspenger) { innhentMed(Søknadstidspunkt.prøvingsdato) }
            regel(foreldrepenger) { innhentMed(Søknadstidspunkt.prøvingsdato) }
            regel(svangerskapspenger) { innhentMed(Søknadstidspunkt.prøvingsdato) }

            regel(uføre) { innhentMed(Søknadstidspunkt.prøvingsdato) }
            regel(skalUføreSamordnes) { erSann(uføre) }

            regel(samordnetArbeidstid) { somUtgangspunkt(0.0) }
            regel(samordnetBeregnetArbeidstid) {
                substraksjonTilNull(
                    TapAvArbeidsinntektOgArbeidstid.beregnetArbeidstid,
                    samordnetArbeidstid,
                )
            }

            regel(sykepengerDagsats) { somUtgangspunkt(Beløp(0.0)) }
            regel(pleiepengerDagsats) { somUtgangspunkt(Beløp(0.0)) }
            regel(omsorgspengerDagsats) { somUtgangspunkt(Beløp(0.0)) }
            regel(opplæringspengerDagsats) { somUtgangspunkt(Beløp(0.0)) }
            regel(uføreDagsats) { somUtgangspunkt(Beløp(0.0)) }
            regel(svangerskapspengerDagsats) { somUtgangspunkt(Beløp(0.0)) }
            regel(foreldrepengerDagsats) { somUtgangspunkt(Beløp(0.0)) }

            regel(sumHvisUføreIkkeSkalSamordnes) { somUtgangspunkt(Beløp(0.0)) }
            regel(uføreBeløpSomSkalSamordnes) {
                hvisSannMedResultat(
                    skalUføreSamordnes,
                    uføreDagsats,
                    sumHvisUføreIkkeSkalSamordnes,
                )
            }
            regel(sumAndreYtelser) {
                addisjon(
                    sykepengerDagsats,
                    pleiepengerDagsats,
                    omsorgspengerDagsats,
                    opplæringspengerDagsats,
                    uføreBeløpSomSkalSamordnes,
                    foreldrepengerDagsats,
                    svangerskapspengerDagsats,
                )
            }

            regel(samordnetDagsats) { substraksjonTilNull(DagpengenesStørrelse.dagsatsEtterNittiProsent, sumAndreYtelser) }

            regel(skalSamordnes) {
                enAv(
                    sykepenger,
                    pleiepenger,
                    omsorgspenger,
                    opplæringspenger,
                    skalUføreSamordnes,
                    foreldrepenger,
                    svangerskapspenger,
                )
            }

            påvirkerResultat { opplysninger ->
                opplysninger.finnAlle(skalSamordnes).any { it.verdi }
            }

            ønsketResultat(skalSamordnes, utfallEtterSamordning)

            avklaring(Avklaringspunkter.Samordning)
        }
    }

    val SkalSamordnes =
        Kontrollpunkt(Avklaringspunkter.Samordning) {
            it.har(skalSamordnes) && it.finnOpplysning(skalSamordnes).verdi
        }
}
