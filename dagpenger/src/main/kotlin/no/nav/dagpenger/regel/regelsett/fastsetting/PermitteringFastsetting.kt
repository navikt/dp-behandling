package no.nav.dagpenger.regel.regelsett.fastsetting

import no.nav.dagpenger.opplysning.Forbrukstype
import no.nav.dagpenger.opplysning.KvoteDefinisjon
import no.nav.dagpenger.opplysning.Opplysningstype
import no.nav.dagpenger.opplysning.Opplysningstype.Companion.aldriSynlig
import no.nav.dagpenger.opplysning.Opplysningstype.Companion.dato
import no.nav.dagpenger.opplysning.Opplysningstype.Companion.heltall
import no.nav.dagpenger.opplysning.OverlappStrategi
import no.nav.dagpenger.opplysning.Tildelingsgrunnlag
import no.nav.dagpenger.opplysning.dsl.fastsettelse
import no.nav.dagpenger.opplysning.folketrygden
import no.nav.dagpenger.opplysning.regel.multiplikasjon
import no.nav.dagpenger.opplysning.regel.somUtgangspunkt
import no.nav.dagpenger.opplysning.regel.tomRegel
import no.nav.dagpenger.opplysning.verdier.enhet.Enhet
import no.nav.dagpenger.regel.OpplysningsTyper.antallPermitteringsdagerId
import no.nav.dagpenger.regel.OpplysningsTyper.forbruktPermitteringId
import no.nav.dagpenger.regel.OpplysningsTyper.gjenståendePermitteringId
import no.nav.dagpenger.regel.OpplysningsTyper.innenforFritaksperiodenId
import no.nav.dagpenger.regel.OpplysningsTyper.lønnspliktperiodeId
import no.nav.dagpenger.regel.OpplysningsTyper.permitteringsdagId
import no.nav.dagpenger.regel.OpplysningsTyper.permitteringsdagerIUkaId
import no.nav.dagpenger.regel.OpplysningsTyper.permitteringsperiodeId
import no.nav.dagpenger.regel.OpplysningsTyper.permitteringsvinduId
import no.nav.dagpenger.regel.OpplysningsTyper.sisteGjenståendePermitteringId
import no.nav.dagpenger.regel.OpplysningsTyper.sistePermitteringsdagId
import no.nav.dagpenger.regel.regelsett.vilkår.Permittering.oppfyllerKravetTilPermittering
import no.nav.dagpenger.regel.regelsett.vilkår.Rettighetstype.skalPermitteringVurderes

object PermitteringFastsetting {
    val permitteringsdagerIUka =
        heltall(
            permitteringsdagerIUkaId,
            "Antall dager som skal regnes som en uke ved permittering",
            synlig = aldriSynlig,
            enhet = Enhet.Dager,
        )
    val permitteringsdag = Opplysningstype.boolsk(permitteringsdagId, "Arbeidsdag hvor bruker har vært permittert")

    val permitteringsperiode =
        heltall(
            permitteringsperiodeId,
            "Lovfestet fritaksperiode under permittering",
            enhet = Enhet.Uker,
            overlappStrategi = OverlappStrategi.BEVAR_HØYRE,
        )

    val permitteringsvindu =
        heltall(
            permitteringsvinduId,
            "Beregningsperiode for dagpenger under permittering hos samme arbeidsgiver",
            enhet = Enhet.Måneder,
            synlig = aldriSynlig,
        )

    val lønnspliktperiode =
        heltall(
            lønnspliktperiodeId,
            "Arbeidsgiverperiode I: arbeidsdager med lønnsplikt etter permitteringslønnsloven § 3",
            enhet = Enhet.Dager,
            synlig = aldriSynlig,
        )

    val antallPermitteringsdager =
        heltall(antallPermitteringsdagerId, "Dager med fritaksperiode under permittering", enhet = Enhet.Dager)

    val forbruktPermittering = heltall(forbruktPermitteringId, "Antall fritaksperiodedager som er forbrukt", enhet = Enhet.Dager)
    val gjenståendePermittering = heltall(gjenståendePermitteringId, "Antall fritaksperiodedager som gjenstår", enhet = Enhet.Dager)
    private val sistePermitteringsdag = dato(sistePermitteringsdagId, "Siste forbruksdato av fritaksperiode", synlig = aldriSynlig)
    private val sisteGjenståendePermittering =
        heltall(sisteGjenståendePermitteringId, "Siste antall fritaksperiodedager som gjenstår", enhet = Enhet.Dager, synlig = aldriSynlig)

    // Om § 4-3 sitt tap-av-lønn-vilkår skal presumeres oppfylt fordi bruker er permittert. Sann som
    // utgangspunkt (fra søknadstidspunktet), men skrives eksplisitt til usann av KvotetellingsSkriver
    // når fritaksperioden er brukt opp - se kommentaren der for hvorfor overgangen er trygg.
    val innenforFritaksperioden =
        Opplysningstype.boolsk(innenforFritaksperiodenId, "Innenfor fritaksperioden for tap av arbeidsinntekt", synlig = aldriSynlig)

    val regelsett =
        fastsettelse(
            folketrygden.hjemmel(4, 7, "Dagpenger til permitterte", "Permittering (fastsettelse)"),
        ) {
            aktivNår(skalPermitteringVurderes)

            regel(permitteringsdagerIUka) { somUtgangspunkt(5) }
            regel(permitteringsperiode) { somUtgangspunkt(26) }
            regel(permitteringsvindu) { somUtgangspunkt(18) }
            regel(lønnspliktperiode) { somUtgangspunkt(15) }
            regel(antallPermitteringsdager) { multiplikasjon(permitteringsperiode, permitteringsdagerIUka) }

            regel(permitteringsdag) { tomRegel }

            regel(forbruktPermittering) { tomRegel }
            regel(gjenståendePermittering) { tomRegel }
            regel(sistePermitteringsdag) { tomRegel }
            regel(sisteGjenståendePermittering) { tomRegel }
            regel(innenforFritaksperioden) { somUtgangspunkt(true) }

            kvote(
                KvoteDefinisjon(
                    hjemmel = hjemmel,
                    forbrukstype = Forbrukstype.Rettighet,
                    tildelingsgrunnlag = Tildelingsgrunnlag(antallPermitteringsdager),
                    tellesNår = permitteringsdag,
                    forbruksteller = forbruktPermittering,
                    gjenstående = gjenståendePermittering,
                    sisteForbruk = sistePermitteringsdag,
                    sisteGjenstående = sisteGjenståendePermittering,
                    utløsendeBetingelse = innenforFritaksperioden,
                ),
            )

            ønsketResultat(
                permitteringsperiode,
                permitteringsvindu,
                lønnspliktperiode,
                permitteringsdagerIUka,
                antallPermitteringsdager,
                permitteringsdag,
                innenforFritaksperioden,
            )

            påvirkerResultat { it.erSann(oppfyllerKravetTilPermittering) }
        }
}
