package no.nav.dagpenger.regel

import no.nav.dagpenger.opplysning.Avgjørelse
import no.nav.dagpenger.opplysning.LesbarOpplysninger
import no.nav.dagpenger.opplysning.LesbarOpplysninger.Filter.Egne
import no.nav.dagpenger.opplysning.OpplysningMigreringer
import no.nav.dagpenger.opplysning.Regelverk
import no.nav.dagpenger.opplysning.RegelverkType
import no.nav.dagpenger.opplysning.Rettighetsperiode
import no.nav.dagpenger.opplysning.Utbetaling
import no.nav.dagpenger.opplysning.Ytelsestype
import no.nav.dagpenger.regel.migrering.SisteForbruksdagMigrering
import no.nav.dagpenger.regel.migrering.SisteGjenståendeDagerMigrering
import no.nav.dagpenger.regel.regelsett.beregning.Beregning
import no.nav.dagpenger.regel.regelsett.fastsetting.Dagpengegrunnlag
import no.nav.dagpenger.regel.regelsett.fastsetting.Dagpengegrunnlag.grunnbeløpForDagpengeGrunnlag
import no.nav.dagpenger.regel.regelsett.fastsetting.DagpengenesStørrelse
import no.nav.dagpenger.regel.regelsett.fastsetting.DagpengenesStørrelse.dagsatsEtterSamordningMedBarnetillegg
import no.nav.dagpenger.regel.regelsett.fastsetting.Dagpengeperiode
import no.nav.dagpenger.regel.regelsett.fastsetting.Egenandel
import no.nav.dagpenger.regel.regelsett.fastsetting.PermitteringFastsetting
import no.nav.dagpenger.regel.regelsett.fastsetting.PermitteringFraFiskeindustrienFastsetting
import no.nav.dagpenger.regel.regelsett.fastsetting.SamordingUtenforFolketrygden
import no.nav.dagpenger.regel.regelsett.fastsetting.SamordingUtenforFolketrygdenSøknad
import no.nav.dagpenger.regel.regelsett.fastsetting.Samordning
import no.nav.dagpenger.regel.regelsett.fastsetting.Sanksjonsperiode
import no.nav.dagpenger.regel.regelsett.fastsetting.TidsbegrensetBortfall
import no.nav.dagpenger.regel.regelsett.fastsetting.Vanligarbeidstid
import no.nav.dagpenger.regel.regelsett.fastsetting.VernepliktFastsetting
import no.nav.dagpenger.regel.regelsett.prosessvilkår.OmgjøringUtenKlage
import no.nav.dagpenger.regel.regelsett.prosessvilkår.OmgjøringUtenKlageValg
import no.nav.dagpenger.regel.regelsett.vilkår.Alderskrav
import no.nav.dagpenger.regel.regelsett.vilkår.Eksport
import no.nav.dagpenger.regel.regelsett.vilkår.Etablering
import no.nav.dagpenger.regel.regelsett.vilkår.FulleYtelser
import no.nav.dagpenger.regel.regelsett.vilkår.Gjenopptak
import no.nav.dagpenger.regel.regelsett.vilkår.HarDagpengeperiode
import no.nav.dagpenger.regel.regelsett.vilkår.KravPåDagpenger
import no.nav.dagpenger.regel.regelsett.vilkår.MedlemmetOpplysningsplikt
import no.nav.dagpenger.regel.regelsett.vilkår.Meldeplikt
import no.nav.dagpenger.regel.regelsett.vilkår.Minsteinntekt
import no.nav.dagpenger.regel.regelsett.vilkår.Minsteinntekt.inntektFraSkatt
import no.nav.dagpenger.regel.regelsett.vilkår.Minsteinntekt.minsteinntekt
import no.nav.dagpenger.regel.regelsett.vilkår.Opphold
import no.nav.dagpenger.regel.regelsett.vilkår.Opptjeningstid
import no.nav.dagpenger.regel.regelsett.vilkår.Permittering
import no.nav.dagpenger.regel.regelsett.vilkår.PermitteringFraFiskeindustrien
import no.nav.dagpenger.regel.regelsett.vilkår.ReellArbeidssøker
import no.nav.dagpenger.regel.regelsett.vilkår.RegistrertArbeidssøker
import no.nav.dagpenger.regel.regelsett.vilkår.RegistrertArbeidssøker.registrertArbeidssøker
import no.nav.dagpenger.regel.regelsett.vilkår.Rettighetstype
import no.nav.dagpenger.regel.regelsett.vilkår.Rettighetstype.skalGjenopptakVurderes
import no.nav.dagpenger.regel.regelsett.vilkår.SamordningVilkår
import no.nav.dagpenger.regel.regelsett.vilkår.StreikOgLockout
import no.nav.dagpenger.regel.regelsett.vilkår.Søknad
import no.nav.dagpenger.regel.regelsett.vilkår.Søknadstidspunkt
import no.nav.dagpenger.regel.regelsett.vilkår.TapAvArbeidsinntektOgArbeidstid
import no.nav.dagpenger.regel.regelsett.vilkår.TreMeldePerioderUtentilstrekkeligTapAvArbeidstid
import no.nav.dagpenger.regel.regelsett.vilkår.Uriktigeopplysninger
import no.nav.dagpenger.regel.regelsett.vilkår.Utdanning
import no.nav.dagpenger.regel.regelsett.vilkår.Utestengning
import no.nav.dagpenger.regel.regelsett.vilkår.Verneplikt
import no.nav.dagpenger.regel.regelsett.vilkår.Verneplikt.oppfyllerKravetTilVerneplikt
import java.time.temporal.ChronoUnit

private val kanOppfriskes =
    setOf(
        inntektFraSkatt,
        grunnbeløpForDagpengeGrunnlag,
        registrertArbeidssøker,
    )

val regelverkDagpenger =
    OpplysningMigreringer(
        SisteForbruksdagMigrering(),
        SisteGjenståendeDagerMigrering(),
    )

val RegelverkDagpengerNavn = RegelverkType("Dagpenger")
val RegelverkDagpenger =
    Regelverk(
        navn = RegelverkDagpengerNavn,
        rettighetsperiodeberegning = ::dagpengerRettighetsperioder,
        utbetalingsberegning = ::dagpengerUtbetalinger,
        avgjørelsesberegning = ::dagpengerAvgjørelse,
        kanOppfriskes = { kanOppfriskes.contains(it) },
        opplysningMigrering = regelverkDagpenger,
        Alderskrav.regelsett,
        Beregning.regelsett,
        Dagpengegrunnlag.regelsett,
        DagpengenesStørrelse.regelsett,
        Dagpengeperiode.regelsett,
        Egenandel.regelsett,
        Eksport.regelsett,
        Etablering.regelsett,
        FulleYtelser.regelsett,
        Gjenopptak.regelsett,
        HarDagpengeperiode.regelsett,
        KravPåDagpenger.regelsett,
        MedlemmetOpplysningsplikt.regelsett,
        Meldeplikt.regelsett,
        Minsteinntekt.regelsett,
        OmgjøringUtenKlage.regelsett,
        OmgjøringUtenKlageValg.regelsett,
        Opphold.regelsett,
        Opptjeningstid.regelsett,
        Permittering.regelsett,
        PermitteringFastsetting.regelsett,
        PermitteringFraFiskeindustrien.regelsett,
        PermitteringFraFiskeindustrienFastsetting.regelsett,
        ReellArbeidssøker.regelsett,
        RegistrertArbeidssøker.regelsett,
        Rettighetstype.regelsett,
        SamordingUtenforFolketrygden.regelsett,
        SamordingUtenforFolketrygdenSøknad.regelsett,
        Samordning.regelsett,
        SamordningVilkår.regelsett,
        Sanksjonsperiode.regelsett,
        StreikOgLockout.regelsett,
        Søknad.regelsett,
        Søknadstidspunkt.regelsett,
        TapAvArbeidsinntektOgArbeidstid.regelsett,
        TidsbegrensetBortfall.regelsett,
        TreMeldePerioderUtentilstrekkeligTapAvArbeidstid.regelsett,
        Uriktigeopplysninger.regelsett,
        Utdanning.regelsett,
        Utestengning.regelsett,
        Vanligarbeidstid.regelsett,
        Verneplikt.regelsett,
        VernepliktFastsetting.regelsett,
    )

fun oppfyllerKravetTilMinsteinntektEllerVerneplikt(opplysninger: LesbarOpplysninger): Boolean =
    opplysninger.erSann(minsteinntekt) || opplysninger.erSann(oppfyllerKravetTilVerneplikt)

fun kravPåDagpenger(opplysninger: LesbarOpplysninger): Boolean =
    RegelverkDagpenger
        .relevanteVilkår(opplysninger)
        .asSequence()
        .flatMap { it.betingelser.asSequence() }
        .all { opplysninger.erSann(it) }

private fun dagpengerRettighetsperioder(opplysninger: LesbarOpplysninger): List<Rettighetsperiode> {
    val egne = opplysninger.somListe(Egne)
    return opplysninger.finnAlle(KravPåDagpenger.harLøpendeRett).map { periode ->
        Rettighetsperiode(
            fraOgMed = periode.gyldighetsperiode.fraOgMed,
            tilOgMed = periode.gyldighetsperiode.tilOgMed,
            harRett = periode.verdi,
            endret = egne.contains(periode),
            erstatterHarRett = periode.erstatter?.verdi,
        )
    }
}

private fun dagpengerAvgjørelse(opplysninger: LesbarOpplysninger): Avgjørelse {
    // Perioder kan komme i vilkårlig rekkefølge (f.eks. en etterregistrert/tilbakedatert periode som
    // dukker opp etter en periode som allerede er kjent) - sorter derfor kronologisk før vi resonnerer
    // om hva som faktisk er den gjeldende (siste) statusen.
    val perioder = dagpengerRettighetsperioder(opplysninger).sortedBy { it.fraOgMed }
    if (perioder.isEmpty()) return Avgjørelse.Uavklart

    val (nye, arvede) = perioder.partition { it.endret }

    // Ingen nye perioder betyr at forrige avgjørelse videreføres uendret, f.eks. ved meldekort
    if (nye.isEmpty()) return Avgjørelse.Endring

    // Den kronologisk siste perioden er den reelle, gjeldende statusen - uavhengig av om den er ny eller arvet
    val gjeldendePeriode = perioder.last()

    // Hvis den gjeldende perioden er arvet (ikke ny), er de nye periodene i realiteten tilbakedaterte og
    // fullstendig overstyrt av en allerede kjent, senere periode som ikke er endret nå. Da har den gjeldende
    // statusen ikke endret seg, uansett hva de nye periodene selv sier - altså bare en Endring.
    if (!gjeldendePeriode.endret) return Avgjørelse.Endring

    val forrigePeriode = arvede.lastOrNull()

    // Forrige tilstand er hva som faktisk lå der rett før den første nye endringen. Om den nye
    // perioden fullstendig omgjør/restaterer en tidligere periode (samme fraOgMed som originalen,
    // men f.eks. kortere varighet), er det verdien den erstatter som er den reelle forrige tilstanden -
    // ikke nødvendigvis siste arvede periode et annet sted i tidslinjen (som kan være en helt annen,
    // eldre periode uten sammenheng med det som faktisk ble endret her). Bare når den nye perioden
    // ikke erstatter noe (en helt fristilt periode, f.eks. i et hull), faller vi tilbake på siste arvede.
    val forrigeHarRett = nye.first().erstatterHarRett ?: forrigePeriode?.harRett

    // Aller første rettighetsperiode som er vurdert - ingenting å sammenligne med. Avgjørelsen reflekterer
    // om denne (første) behandlingen i det hele tatt innvilger rett, selv om en senere periode i samme
    // sending går tilbake til ingen rett (f.eks. innvilget med en innebygd fremtidig stans).
    if (forrigeHarRett == null) {
        return if (nye.any { it.harRett }) Avgjørelse.Innvilgelse else Avgjørelse.Avslag
    }

    return when {
        // Hadde rett fra før, men ender nå uten rett fordi den ordinære stønadsperioden er endelig
        // brukt opp (§ 4-15) - i motsetning til en vanlig Stans kan denne retten ikke gjenopptas.
        forrigeHarRett && !gjeldendePeriode.harRett && ordinærKvoteErOppbrukt(opplysninger) -> Avgjørelse.Opphør

        // Hadde rett fra før, men ender nå uten rett OG ingen periode i det endelige, flate resultatet
        // (verken arvet eller ny) har rett lenger. Dette er i realiteten en fullstendig retroaktiv
        // tilbakevisning - retten er tatt bort for hele perioden den noensinne gjaldt, ikke bare stanset
        // et sted underveis - så det er riktigere å kalle det Avslag enn Stans.
        forrigeHarRett && !gjeldendePeriode.harRett && perioder.none { it.harRett } -> Avgjørelse.Avslag

        // Hadde rett fra før, men ender nå uten rett - og minst én periode viser fortsatt at retten
        // faktisk eksisterte en periode
        forrigeHarRett && !gjeldendePeriode.harRett -> Avgjørelse.Stans

        // Hadde rett fra før, og har fortsatt rett - men med et reelt opphold mellom periodene. Kan bare
        // vurderes når vi har en faktisk arvet periode å måle kalenderhullet fra.
        forrigeHarRett && forrigePeriode != null && harReeltOppholdEtter(perioder, forrigePeriode) -> Avgjørelse.Gjenopptak

        // Hadde rett fra før, og har fortsatt rett uten (kjent) opphold
        forrigeHarRett -> Avgjørelse.Endring

        // Hadde ikke rett fra før, men får ny rett
        gjeldendePeriode.harRett -> Avgjørelse.Gjenopptak

        // Hadde ikke rett fra før, og har fortsatt ikke rett
        opplysninger.kunEgne.erSann(skalGjenopptakVurderes) -> Avgjørelse.Avslag

        else -> Avgjørelse.Stans
    }
}

// Leser antall gjenstående dager direkte, uavhengig av harLøpendeRett-tidslinjen, for å avgjøre om
// stansen skyldes at den ordinære stønadsperioden faktisk er tom - ikke bare et vilkår som slår ut.
private fun ordinærKvoteErOppbrukt(opplysninger: LesbarOpplysninger): Boolean =
    opplysninger.finnAlle(Beregning.gjenståendeDager).lastOrNull()?.verdi == 0

private fun harReeltOppholdEtter(
    perioder: List<Rettighetsperiode>,
    forrigePeriode: Rettighetsperiode,
): Boolean {
    val nestePeriode = perioder.getOrNull(perioder.indexOf(forrigePeriode) + 1) ?: return false

    // Et kalenderhull på mer enn én dag er alltid et reelt opphold. Ligger periodene kant-i-kant (ingen
    // manglende dager) er det bare et reelt opphold dersom den nye perioden faktisk opphever en tidligere
    // kjent stans (se Rettighetsperiode.erstatterHarRett) - ellers er det bare en ren videreføring inn i
    // tidligere uvurdert tid, og ikke noe opphold.
    val dagerMellom = ChronoUnit.DAYS.between(forrigePeriode.tilOgMed, nestePeriode.fraOgMed)
    return dagerMellom > 1 || nestePeriode.erstatterHarRett == false
}

private fun dagpengerUtbetalinger(opplysninger: LesbarOpplysninger): List<Utbetaling> {
    val meldeperioder = opplysninger.finnAlle(Beregning.meldeperiode)

    val løpendeRett = opplysninger.finnAlle(KravPåDagpenger.harLøpendeRett)
    val satser = opplysninger.finnAlle(dagsatsEtterSamordningMedBarnetillegg)
    val dager =
        opplysninger.finnAlle(Beregning.utbetaling).groupBy { it.gyldighetsperiode.fraOgMed }.mapValues { (fraOgMed, funnet) ->
            check(funnet.size == 1) { "Overlappende utbetalingsdager for $fraOgMed" }
            funnet.single()
        }

    return meldeperioder.flatMap { periode ->
        periode.verdi.mapNotNull { dato ->
            if (løpendeRett.filter { it.verdi }.none { it.gyldighetsperiode.inneholder(dato) }) {
                return@mapNotNull null
            }

            val dag = dager[dato] ?: throw IllegalStateException("Mangler utbetaling for dag $dato")
            val sats = satser.first { it.gyldighetsperiode.inneholder(dato) }.verdi
            Utbetaling(
                meldeperiode = periode.verdi.hashCode().toString(),
                dato = dato,
                sats = sats.verdien.toInt(),
                utbetaling = dag.verdi.heleKroner.toInt(),
                endret = opplysninger.erEgen(dag),
                ytelsestype = Ytelsestype("Ordinær"),
            )
        }
    }
}
