package no.nav.dagpenger.regel.regelsett.vilkår

import no.nav.dagpenger.avklaring.Kontrollpunkt
import no.nav.dagpenger.dato.november
import no.nav.dagpenger.opplysning.Opplysningsformål
import no.nav.dagpenger.opplysning.Opplysningstype.Companion.aldriSynlig
import no.nav.dagpenger.opplysning.Opplysningstype.Companion.boolsk
import no.nav.dagpenger.opplysning.Opplysningstype.Companion.desimaltall
import no.nav.dagpenger.opplysning.OverlappStrategi
import no.nav.dagpenger.opplysning.Saksbehandlerkilde
import no.nav.dagpenger.opplysning.dsl.vilkår
import no.nav.dagpenger.opplysning.folketrygden
import no.nav.dagpenger.opplysning.regel.alle
import no.nav.dagpenger.opplysning.regel.enAv
import no.nav.dagpenger.opplysning.regel.hvisSannMedResultat
import no.nav.dagpenger.opplysning.regel.ikke
import no.nav.dagpenger.opplysning.regel.innhentMed
import no.nav.dagpenger.opplysning.regel.oppslag
import no.nav.dagpenger.opplysning.regel.prosentTerskel
import no.nav.dagpenger.opplysning.regel.somUtgangspunkt
import no.nav.dagpenger.opplysning.verdier.enhet.Enhet
import no.nav.dagpenger.regel.Avklaringspunkter.BeregnetArbeidstid
import no.nav.dagpenger.regel.Avklaringspunkter.TapAvArbeidstidBeregningsregel
import no.nav.dagpenger.regel.Behov.AndreØkonomiskeYtelser
import no.nav.dagpenger.regel.Behov.HarTaptArbeid
import no.nav.dagpenger.regel.OpplysningsTyper.arbeidstidsreduksjonIkkeBruktTidligereId
import no.nav.dagpenger.regel.OpplysningsTyper.beregeningsregelArbeidstidSiste36MånederId
import no.nav.dagpenger.regel.OpplysningsTyper.beregnetVanligArbeidstidPerUkeFørTapId
import no.nav.dagpenger.regel.OpplysningsTyper.beregningsregelArbeidstidSiste12MånederId
import no.nav.dagpenger.regel.OpplysningsTyper.beregningsregelArbeidstidSiste6MånederId
import no.nav.dagpenger.regel.OpplysningsTyper.beregningsregelTaptArbeidstidId
import no.nav.dagpenger.regel.OpplysningsTyper.fastsattVanligArbeidstidEtterOrdinærEllerVernepliktId
import no.nav.dagpenger.regel.OpplysningsTyper.harTaptArbeidId
import no.nav.dagpenger.regel.OpplysningsTyper.kravPåLønnId
import no.nav.dagpenger.regel.OpplysningsTyper.kravTilProsentvisTapAvArbeidstidId
import no.nav.dagpenger.regel.OpplysningsTyper.kravTilTapAvArbeidsinntektId
import no.nav.dagpenger.regel.OpplysningsTyper.kravTilTapAvArbeidsinntektOgArbeidstidId
import no.nav.dagpenger.regel.OpplysningsTyper.maksimalVanligArbeidstidId
import no.nav.dagpenger.regel.OpplysningsTyper.manglerKravPåLønnId
import no.nav.dagpenger.regel.OpplysningsTyper.nyArbeidstidPerUkeId
import no.nav.dagpenger.regel.OpplysningsTyper.ordinærtKravTilTaptArbeidstidId
import no.nav.dagpenger.regel.OpplysningsTyper.tapAvArbeidstidErMinstTerskelId
import no.nav.dagpenger.regel.Porter
import no.nav.dagpenger.regel.regelsett.fastsetting.PermitteringFastsetting.innenforFritaksperioden
import no.nav.dagpenger.regel.regelsett.fastsetting.Vanligarbeidstid.fastsattVanligArbeidstid
import no.nav.dagpenger.regel.regelsett.fastsetting.VernepliktFastsetting.vernepliktFastsattVanligArbeidstid
import no.nav.dagpenger.regel.regelsett.vilkår.PermitteringFraFiskeindustrien.kravTilArbeidstidsreduksjonVedFiskepermittering
import no.nav.dagpenger.regel.regelsett.vilkår.Rettighetstype.skalPermitteringFiskeforedlingVurderes
import no.nav.dagpenger.regel.regelsett.vilkår.Rettighetstype.skalPermitteringVurderes
import no.nav.dagpenger.regel.regelsett.vilkår.Søknadstidspunkt.prøvingsdato
import no.nav.dagpenger.regel.regelsett.vilkår.Søknadstidspunkt.søknadIdOpplysningstype
import no.nav.dagpenger.regel.regelsett.vilkår.Verneplikt.skalBrukeVerneplikt

object TapAvArbeidsinntektOgArbeidstid {
    // Ligger igjen så opplysningen ikke er synlig for gamle behandlinger
    private val tapAvArbeid = boolsk(harTaptArbeidId, "Har tapt arbeid", behovId = HarTaptArbeid, synlig = aldriSynlig)

    val kravPåLønn =
        boolsk(
            kravPåLønnId,
            "Har krav på lønn fra arbeidsgiver",
            behovId = AndreØkonomiskeYtelser,
            formål = Opplysningsformål.Bruker,
        )
    val kravTilTapAvArbeidsinntekt = boolsk(kravTilTapAvArbeidsinntektId, "Oppfyller vilkåret til tap av arbeidsinntekt")
    private val manglerKravPåLønn = boolsk(manglerKravPåLønnId, "Har ikke krav på lønn fra arbeidsgiver", synlig = aldriSynlig)

    val kravTilArbeidstidsreduksjon =
        desimaltall(
            kravTilProsentvisTapAvArbeidstidId,
            "Krav til prosentvis tap av arbeidstid",
            enhet = Enhet.Prosent,
        )

    val arbeidstidsreduksjonIkkeBruktTidligere =
        boolsk(
            arbeidstidsreduksjonIkkeBruktTidligereId,
            "Arbeidstidsreduksjonen er ikke brukt tidligere i en full stønadsperiode",
        )

    private val ordinærtKravTilTaptArbeidstid =
        desimaltall(
            ordinærtKravTilTaptArbeidstidId,
            "Ordinært krav til prosentvis tap av arbeidstid",
            synlig = aldriSynlig,
            enhet = Enhet.Prosent,
        )

    private val beregningsregel =
        boolsk(
            beregningsregelTaptArbeidstidId,
            "Beregningsregel: Tapt arbeidstid",
            synlig = aldriSynlig,
        )

    val beregningsregel6mnd =
        boolsk(
            beregningsregelArbeidstidSiste6MånederId,
            "Beregningsregel: Arbeidstid siste 6 måneder",
        )
    val beregningsregel12mnd =
        boolsk(
            beregningsregelArbeidstidSiste12MånederId,
            "Beregningsregel: Arbeidstid siste 12 måneder",
        )
    val beregningsregel36mnd =
        boolsk(
            beregeningsregelArbeidstidSiste36MånederId,
            "Beregningsregel: Arbeidstid siste 36 måneder",
        )

    val beregnetArbeidstid =
        desimaltall(
            beregnetVanligArbeidstidPerUkeFørTapId,
            "Beregnet vanlig arbeidstid per uke før tap",
            enhet = Enhet.Timer,
            overlappStrategi = OverlappStrategi.BEVAR_HØYRE,
        )
    val maksimalVanligArbeidstid =
        desimaltall(
            maksimalVanligArbeidstidId,
            "Maksimal vanlig arbeidstid",
            synlig = aldriSynlig,
            enhet = Enhet.Timer,
        )

    val nyArbeidstid =
        desimaltall(nyArbeidstidPerUkeId, "Ny arbeidstid per uke", enhet = Enhet.Timer, overlappStrategi = OverlappStrategi.BEVAR_HØYRE)

    internal val ordinærEllerVernepliktArbeidstid =
        desimaltall(
            fastsattVanligArbeidstidEtterOrdinærEllerVernepliktId,
            "Fastsatt vanlig arbeidstid etter ordinær eller verneplikt",
            synlig = aldriSynlig,
            enhet = Enhet.Timer,
        )
    val kravTilTaptArbeidstid = boolsk(tapAvArbeidstidErMinstTerskelId, "Oppfyller vilkåret om tap av arbeidstid")
    val kravTilTapAvArbeidsinntektOgArbeidstid =
        boolsk(kravTilTapAvArbeidsinntektOgArbeidstidId, "Oppfyller vilkåret om tap av arbeidsinntekt og arbeidstid", synlig = aldriSynlig)

    val regelsett by lazy {
        vilkår(
            folketrygden.hjemmel(4, 3, "Tap av arbeidsinntekt og arbeidstid", "Tap av arbeidsinntekt og arbeidstid"),
        ) {
            forutsetter(Porter.minsteinntektEllerVerneplikt)

            regel(kravPåLønn) { innhentMed(søknadIdOpplysningstype) }
            regel(manglerKravPåLønn) { ikke(kravPåLønn) }
            // Om bruker er permittert, presumeres tap av arbeidsinntekt oppfylt så lenge § 4-7 sin
            // fritaksperiode (26 uker/18 måneder) ikke er brukt opp. Når fritaksperioden er brukt opp
            // (innenforFritaksperioden settes til usann, se PermitteringFastsetting), faller vilkåret
            // tilbake til reell vurdering av om bruker har krav på lønn.
            betingelse(kravTilTapAvArbeidsinntekt) {
                hvisSannMedResultat(skalPermitteringVurderes, innenforFritaksperioden, manglerKravPåLønn)
            }

            regel(ordinærtKravTilTaptArbeidstid) { oppslag(prøvingsdato) { 50.0 } }

            regel(kravTilArbeidstidsreduksjon) {
                hvisSannMedResultat(
                    skalPermitteringFiskeforedlingVurderes,
                    kravTilArbeidstidsreduksjonVedFiskepermittering,
                    ordinærtKravTilTaptArbeidstid,
                )
            }

            // TODO: Dette bør bli en ENUM en gang i framtiden
            regel(beregningsregel6mnd) { somUtgangspunkt(true, beregnetArbeidstid) }
            regel(beregningsregel12mnd) { somUtgangspunkt(false, beregnetArbeidstid) }
            regel(beregningsregel36mnd) { somUtgangspunkt(false, beregnetArbeidstid) }

            // TODO: Bør hentes fra noe, f.eks. innbyggerflate
            regel(beregnetArbeidstid) { somUtgangspunkt(37.5) }
            regel(beregnetArbeidstid, gjelderFraOgMed = 1.november(2026)) { somUtgangspunkt(37.5, søknadIdOpplysningstype) }
            regel(arbeidstidsreduksjonIkkeBruktTidligere) { somUtgangspunkt(true) }

            // FVA fra verneplikt overstyrer ordinær FVA om verneplikt skal brukes
            regel(ordinærEllerVernepliktArbeidstid) {
                hvisSannMedResultat(skalBrukeVerneplikt, vernepliktFastsattVanligArbeidstid, beregnetArbeidstid)
            }

            regel(nyArbeidstid) { somUtgangspunkt(0.0) }
            regel(maksimalVanligArbeidstid) { oppslag(prøvingsdato) { 40.0 } }

            betingelse(kravTilTaptArbeidstid) { prosentTerskel(nyArbeidstid, fastsattVanligArbeidstid, kravTilArbeidstidsreduksjon) }

            regel(beregningsregel) { enAv(beregningsregel6mnd, beregningsregel12mnd, beregningsregel36mnd) }

            utfall(kravTilTapAvArbeidsinntektOgArbeidstid) {
                alle(kravTilTapAvArbeidsinntekt, kravTilTaptArbeidstid, beregningsregel, arbeidstidsreduksjonIkkeBruktTidligere)
            }

            avklaring(TapAvArbeidstidBeregningsregel)
            avklaring(BeregnetArbeidstid)

            påvirkerResultat {
                it.har(kravTilTapAvArbeidsinntektOgArbeidstid)
            }
        }
    }

    val beregnetArbeidstidKontroll =
        Kontrollpunkt(avklaringkode = BeregnetArbeidstid) { opplysninger ->
            val erArbeidstidUtgangspunkt =
                opplysninger.har(beregnetArbeidstid) &&
                    opplysninger.finnOpplysning(beregnetArbeidstid).kilde !is Saksbehandlerkilde
            val skalVernepliktBrukes =
                opplysninger.har(skalBrukeVerneplikt) &&
                    opplysninger.finnOpplysning(skalBrukeVerneplikt).verdi
            erArbeidstidUtgangspunkt && !skalVernepliktBrukes
        }

    val TapArbeidstidBeregningsregelKontroll =
        Kontrollpunkt(avklaringkode = TapAvArbeidstidBeregningsregel) { opplysninger ->
            if (opplysninger.mangler(beregnetArbeidstid)) {
                return@Kontrollpunkt false
            }

            listOf(
                opplysninger.har(beregningsregel6mnd) && opplysninger.finnOpplysning(beregningsregel6mnd).verdi,
                opplysninger.har(beregningsregel12mnd) && opplysninger.finnOpplysning(beregningsregel12mnd).verdi,
                opplysninger.har(beregningsregel36mnd) && opplysninger.finnOpplysning(beregningsregel36mnd).verdi,
            ).count { it } != 1
        }
}
