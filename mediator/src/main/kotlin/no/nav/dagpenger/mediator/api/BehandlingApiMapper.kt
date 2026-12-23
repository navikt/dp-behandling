package no.nav.dagpenger.mediator.api

import io.github.oshai.kotlinlogging.withLoggingContext
import io.opentelemetry.instrumentation.annotations.WithSpan
import no.nav.dagpenger.api.behandling.models.BehandlingDTO
import no.nav.dagpenger.api.behandling.models.BehandlingTilstandDTO
import no.nav.dagpenger.api.behandling.models.FormålDTO
import no.nav.dagpenger.api.behandling.models.HjemmelDTO
import no.nav.dagpenger.api.behandling.models.LovkildeDTO
import no.nav.dagpenger.api.behandling.models.OpplysningerDTO
import no.nav.dagpenger.api.behandling.models.OppretterDTO
import no.nav.dagpenger.api.behandling.models.OppretterDTOTypeDTO
import no.nav.dagpenger.api.behandling.models.RedigerbareOpplysningerDTO
import no.nav.dagpenger.api.behandling.models.RegelsettDTO
import no.nav.dagpenger.api.behandling.models.RegelsettTypeDTO
import no.nav.dagpenger.api.behandling.models.SaksbehandlersVurderingerDTO
import no.nav.dagpenger.ferietillegg.FerietilleggBeløp.sumUtbetaltForÅr
import no.nav.dagpenger.ferietillegg.KravPåFerietillegg.antallDagerForbruk
import no.nav.dagpenger.konfigurasjon.Feature
import no.nav.dagpenger.konfigurasjon.unleash
import no.nav.dagpenger.modell.Behandling
import no.nav.dagpenger.opplysning.Aktør
import no.nav.dagpenger.opplysning.LesbarOpplysninger
import no.nav.dagpenger.opplysning.Opplysning
import no.nav.dagpenger.opplysning.Opplysningsformål
import no.nav.dagpenger.opplysning.Opplysningstype
import no.nav.dagpenger.opplysning.Redigerbar
import no.nav.dagpenger.opplysning.Regelsett
import no.nav.dagpenger.opplysning.RegelsettType
import no.nav.dagpenger.opplysning.Regelverk
import no.nav.dagpenger.opplysning.Saksbehandler
import no.nav.dagpenger.opplysning.Saksbehandlerkilde
import no.nav.dagpenger.opplysning.Systemaktør
import no.nav.dagpenger.regel.regelsett.beregning.Beregning
import no.nav.dagpenger.regel.regelsett.fastsetting.DagpengenesStørrelse.barn
import no.nav.dagpenger.regel.regelsett.fastsetting.DagpengenesStørrelse.barnetilleggetsStørrelse
import no.nav.dagpenger.regel.regelsett.fastsetting.Dagpengeperiode
import no.nav.dagpenger.regel.regelsett.fastsetting.PermitteringFastsetting.antallPermitteringsdager
import no.nav.dagpenger.regel.regelsett.fastsetting.PermitteringFastsetting.permitteringsdag
import no.nav.dagpenger.regel.regelsett.fastsetting.Samordning.foreldrepenger
import no.nav.dagpenger.regel.regelsett.fastsetting.Samordning.foreldrepengerDagsats
import no.nav.dagpenger.regel.regelsett.fastsetting.Samordning.omsorgspenger
import no.nav.dagpenger.regel.regelsett.fastsetting.Samordning.omsorgspengerDagsats
import no.nav.dagpenger.regel.regelsett.fastsetting.Samordning.opplæringspenger
import no.nav.dagpenger.regel.regelsett.fastsetting.Samordning.opplæringspengerDagsats
import no.nav.dagpenger.regel.regelsett.fastsetting.Samordning.pleiepenger
import no.nav.dagpenger.regel.regelsett.fastsetting.Samordning.pleiepengerDagsats
import no.nav.dagpenger.regel.regelsett.fastsetting.Samordning.samordnetArbeidstid
import no.nav.dagpenger.regel.regelsett.fastsetting.Samordning.skalUføreSamordnes
import no.nav.dagpenger.regel.regelsett.fastsetting.Samordning.svangerskapspenger
import no.nav.dagpenger.regel.regelsett.fastsetting.Samordning.svangerskapspengerDagsats
import no.nav.dagpenger.regel.regelsett.fastsetting.Samordning.sykepenger
import no.nav.dagpenger.regel.regelsett.fastsetting.Samordning.sykepengerDagsats
import no.nav.dagpenger.regel.regelsett.fastsetting.Samordning.uføre
import no.nav.dagpenger.regel.regelsett.fastsetting.Samordning.uføreDagsats
import no.nav.dagpenger.regel.regelsett.fastsetting.Sanksjonsperiode.antallSanksjonsuker
import no.nav.dagpenger.regel.regelsett.fastsetting.Sanksjonsperiode.harSanksjon
import no.nav.dagpenger.regel.regelsett.fastsetting.TidsbegrensetBortfall.antallBortfallsuker
import no.nav.dagpenger.regel.regelsett.fastsetting.TidsbegrensetBortfall.harTidsbegrensetBortfall
import no.nav.dagpenger.regel.regelsett.prosessvilkår.OmgjøringUtenKlage.ansesUgyldigVedtak
import no.nav.dagpenger.regel.regelsett.prosessvilkår.OmgjøringUtenKlage.endringIkkeTilSkade
import no.nav.dagpenger.regel.regelsett.prosessvilkår.OmgjøringUtenKlage.ikkeUnderretning
import no.nav.dagpenger.regel.regelsett.prosessvilkår.OmgjøringUtenKlageValg.skalOmgjøringUtenKlageVurderes
import no.nav.dagpenger.regel.regelsett.vilkår.Alderskrav.kravTilAlder
import no.nav.dagpenger.regel.regelsett.vilkår.Eksport.antallDagerFristForRegistrering
import no.nav.dagpenger.regel.regelsett.vilkår.Eksport.registrertIVertsland
import no.nav.dagpenger.regel.regelsett.vilkår.Eksport.skalHaEksport
import no.nav.dagpenger.regel.regelsett.vilkår.Etablering.etableringGodkjent
import no.nav.dagpenger.regel.regelsett.vilkår.Etablering.godkjentNæringsfaglig
import no.nav.dagpenger.regel.regelsett.vilkår.Etablering.ikkeSelvforskyldtArbeidsledig
import no.nav.dagpenger.regel.regelsett.vilkår.Etablering.nyVirksomhet
import no.nav.dagpenger.regel.regelsett.vilkår.Etablering.overFemtiProsentEierandel
import no.nav.dagpenger.regel.regelsett.vilkår.Etablering.selvforsørget
import no.nav.dagpenger.regel.regelsett.vilkår.Etablering.sluttDato
import no.nav.dagpenger.regel.regelsett.vilkår.FulleYtelser.ikkeFulleYtelser
import no.nav.dagpenger.regel.regelsett.vilkår.Gjenopptak.avbruddSkyldesArbeid
import no.nav.dagpenger.regel.regelsett.vilkår.MedlemmetOpplysningsplikt.oppfyllerOpplysningsplikt
import no.nav.dagpenger.regel.regelsett.vilkår.Meldeplikt.oppfyllerMeldeplikt
import no.nav.dagpenger.regel.regelsett.vilkår.Opphold.bostedsland
import no.nav.dagpenger.regel.regelsett.vilkår.Opphold.medlemFolketrygden
import no.nav.dagpenger.regel.regelsett.vilkår.Opphold.oppholdINorge
import no.nav.dagpenger.regel.regelsett.vilkår.Opphold.unntakForOpphold
import no.nav.dagpenger.regel.regelsett.vilkår.Permittering.erPermitteringenMidlertidig
import no.nav.dagpenger.regel.regelsett.vilkår.Permittering.godkjentPermitteringsårsak
import no.nav.dagpenger.regel.regelsett.vilkår.PermitteringFraFiskeindustrien.erPermitteringenFraFiskeindustriMidlertidig
import no.nav.dagpenger.regel.regelsett.vilkår.PermitteringFraFiskeindustrien.godkjentÅrsakPermitteringFraFiskindustri
import no.nav.dagpenger.regel.regelsett.vilkår.ReellArbeidssøker.erArbeidsfør
import no.nav.dagpenger.regel.regelsett.vilkår.ReellArbeidssøker.godkjentArbeidsufør
import no.nav.dagpenger.regel.regelsett.vilkår.ReellArbeidssøker.godkjentDeltidssøker
import no.nav.dagpenger.regel.regelsett.vilkår.ReellArbeidssøker.godkjentLokalArbeidssøker
import no.nav.dagpenger.regel.regelsett.vilkår.ReellArbeidssøker.kanJobbeDeltid
import no.nav.dagpenger.regel.regelsett.vilkår.ReellArbeidssøker.kanJobbeHvorSomHelst
import no.nav.dagpenger.regel.regelsett.vilkår.ReellArbeidssøker.kravTilArbeidssøker
import no.nav.dagpenger.regel.regelsett.vilkår.ReellArbeidssøker.minimumVanligArbeidstid
import no.nav.dagpenger.regel.regelsett.vilkår.ReellArbeidssøker.villigTilEthvertArbeid
import no.nav.dagpenger.regel.regelsett.vilkår.ReellArbeidssøker.ønsketArbeidstid
import no.nav.dagpenger.regel.regelsett.vilkår.RegistrertArbeidssøker
import no.nav.dagpenger.regel.regelsett.vilkår.RegistrertArbeidssøker.ønskerÅVæreRegistrertArbeidssøker
import no.nav.dagpenger.regel.regelsett.vilkår.Rettighetstype.skalEksportVurderes
import no.nav.dagpenger.regel.regelsett.vilkår.Rettighetstype.skalEtableringVurderes
import no.nav.dagpenger.regel.regelsett.vilkår.Rettighetstype.skalGjenopptakVurderes
import no.nav.dagpenger.regel.regelsett.vilkår.Rettighetstype.skalPermitteringFiskeforedlingVurderes
import no.nav.dagpenger.regel.regelsett.vilkår.Rettighetstype.skalPermitteringVurderes
import no.nav.dagpenger.regel.regelsett.vilkår.Rettighetstype.skalReellArbeidssøkerVurderes
import no.nav.dagpenger.regel.regelsett.vilkår.Rettighetstype.skalVernepliktVurderes
import no.nav.dagpenger.regel.regelsett.vilkår.StreikOgLockout.deltarIStreikOgLockout
import no.nav.dagpenger.regel.regelsett.vilkår.StreikOgLockout.sammeBedriftOgPåvirket
import no.nav.dagpenger.regel.regelsett.vilkår.Søknadstidspunkt.prøvingsdato
import no.nav.dagpenger.regel.regelsett.vilkår.Søknadstidspunkt.søknadIdOpplysningstype
import no.nav.dagpenger.regel.regelsett.vilkår.Søknadstidspunkt.ønsketdato
import no.nav.dagpenger.regel.regelsett.vilkår.TapAvArbeidsinntektOgArbeidstid.arbeidstidsreduksjonIkkeBruktTidligere
import no.nav.dagpenger.regel.regelsett.vilkår.TapAvArbeidsinntektOgArbeidstid.beregnetArbeidstid
import no.nav.dagpenger.regel.regelsett.vilkår.TapAvArbeidsinntektOgArbeidstid.beregningsregel12mnd
import no.nav.dagpenger.regel.regelsett.vilkår.TapAvArbeidsinntektOgArbeidstid.beregningsregel36mnd
import no.nav.dagpenger.regel.regelsett.vilkår.TapAvArbeidsinntektOgArbeidstid.beregningsregel6mnd
import no.nav.dagpenger.regel.regelsett.vilkår.TapAvArbeidsinntektOgArbeidstid.kravPåLønn
import no.nav.dagpenger.regel.regelsett.vilkår.TapAvArbeidsinntektOgArbeidstid.kravTilArbeidstidsreduksjon
import no.nav.dagpenger.regel.regelsett.vilkår.TapAvArbeidsinntektOgArbeidstid.nyArbeidstid
import no.nav.dagpenger.regel.regelsett.vilkår.TreMeldePerioderUtentilstrekkeligTapAvArbeidstid.trePåfølgendePerioderUtenTilstrekkeligTap
import no.nav.dagpenger.regel.regelsett.vilkår.Uriktigeopplysninger.holderTilbake
import no.nav.dagpenger.regel.regelsett.vilkår.Uriktigeopplysninger.unnlateråEtterkommePålegg
import no.nav.dagpenger.regel.regelsett.vilkår.Uriktigeopplysninger.uriktigeOpplysninger
import no.nav.dagpenger.regel.regelsett.vilkår.Utdanning.deltakelseIArbeidsmarkedstiltak
import no.nav.dagpenger.regel.regelsett.vilkår.Utdanning.deltakelsePåKurs
import no.nav.dagpenger.regel.regelsett.vilkår.Utdanning.grunnskoleopplæring
import no.nav.dagpenger.regel.regelsett.vilkår.Utdanning.høyereUtdanning
import no.nav.dagpenger.regel.regelsett.vilkår.Utdanning.høyereYrkesfagligUtdanning
import no.nav.dagpenger.regel.regelsett.vilkår.Utdanning.opplæringForInnvandrere
import no.nav.dagpenger.regel.regelsett.vilkår.Utdanning.tarUtdanning
import no.nav.dagpenger.regel.regelsett.vilkår.Utestengning.utestengt
import no.nav.dagpenger.regel.regelsett.vilkår.Verneplikt.oppfyllerKravetTilVerneplikt
import no.nav.dagpenger.regel.regelsett.vilkår.Verneplikt.skalBrukeVerneplikt
import java.time.LocalDateTime
import java.util.UUID
import kotlin.io.encoding.Base64

@WithSpan
internal fun Behandling.tilBehandlingDTO(): BehandlingDTO =
    withLoggingContext("behandlingId" to this.behandlingId.toString()) {
        val erEgen: (Opplysning<*>) -> Boolean = opplysninger::erEgen
        val behandlingsresultat = vedtakopplysninger
        val opplysningstypeRekkefølge = behandler.forretningsprosess.regelverk.opplysningstypeRekkefølge()

        BehandlingDTO(
            behandlingId = behandlingId,
            ident = behandler.ident,
            automatisk = behandlingsresultat.automatiskBehandlet,
            basertPå = behandlingsresultat.basertPåBehandling,
            regelverk = regelverk.navn,
            behandlingskjedeId = behandlingskjedeId,
            behandletHendelse = behandler.tilHendelseDTO(),
            rettighetsperioder = behandlingsresultat.rettighetsperioder(),
            rettighetsgrunnlag = behandlingsresultat.rettighetsgrunnlag(),
            kreverTotrinnskontroll = this.kreverTotrinnskontroll(),
            tilstand = tilstand().tilTilstandDTO(),
            avklaringer = this.avklaringer().map { it.tilAvklaringDTO() },
            vilkår =
                behandler.forretningsprosess.regelverk
                    .regelsettAvType(RegelsettType.Vilkår)
                    .map { it.tilVurderingsresultatDTO(opplysninger) }
                    .sortedBy { it.hjemmel.paragraf.toInt() },
            fastsettelser =
                behandler.forretningsprosess.regelverk
                    .regelsettAvType(RegelsettType.Fastsettelse)
                    .map { it.tilVurderingsresultatDTO(opplysninger) }
                    .sortedBy { it.hjemmel.paragraf.toInt() },
            opplysninger =
                opplysninger
                    .somListe()
                    .somOpplysningperiode { type, opplysninger ->
                        RedigerbareOpplysningerDTO(
                            opplysningTypeId = type.id.uuid,
                            navn = type.navn,
                            perioder = opplysninger.map { opplysning -> opplysning.tilOpplysningsperiodeDTO(erEgen) },
                            datatype = type.datatype.tilDataTypeDTO(),
                            synlig = type.synlig(this.opplysninger),
                            redigerbar = opplysninger.last().kanRedigeres(redigerbareOpplysninger),
                            redigertAvSaksbehandler = opplysninger.last().kilde is Saksbehandlerkilde,
                            kanOppfriskes = this.behandler.forretningsprosess.kanOppfriske(this.opplysninger, type),
                            formål = type.tilFormålDTO(),
                        )
                    }.sortedBy { opplysningstypeRekkefølge[it.opplysningTypeId] ?: Int.MAX_VALUE },
            saksbehandlingsregler =
                behandler.forretningsprosess.regelverk
                    .regelsettAvType(RegelsettType.Prosess)
                    .map { it.tilVurderingsresultatDTO(opplysninger) }
                    .sortedBy { it.hjemmel.paragraf.toInt() },
            forslagOm = behandlingsresultat.avgjørelse.tilAvgjørelseDTO(),
            opprettetAv = opprettetAv?.tilOppretterDTO(),
            opprettet = opprettet,
            sistEndret = sistEndret,
        )
    }

internal fun Aktør.tilOppretterDTO(): OppretterDTO =
    OppretterDTO(
        type =
            when (this) {
                is Saksbehandler -> OppretterDTOTypeDTO.SAKSBEHANDLER
                is Systemaktør -> OppretterDTOTypeDTO.SYSTEM
            },
        ident = ident,
    )

// Opplysningstyper skal vises i samme rekkefølge som de er definert i regelsettene (regelsett-
// rekkefølgen i regelverket, deretter regeldefinisjonsrekkefølgen innad i hvert regelsett).
// Typer som ikke produseres av et regelsett (f.eks. opplysninger som kommer direkte fra en
// hendelse) havner til slutt, i sin opprinnelige rekkefølge.
private fun Regelverk.opplysningstypeRekkefølge(): Map<UUID, Int> =
    regelsett
        .flatMap { it.produserer }
        .distinct()
        .withIndex()
        .associate { (indeks, type) -> type.id.uuid to indeks }

private fun Pair<Behandling.TilstandType, LocalDateTime>.tilTilstandDTO() =
    when (first) {
        Behandling.TilstandType.UnderOpprettelse -> BehandlingTilstandDTO.UNDER_OPPRETTELSE
        Behandling.TilstandType.UnderBehandling -> BehandlingTilstandDTO.UNDER_BEHANDLING
        Behandling.TilstandType.ForslagTilVedtak -> BehandlingTilstandDTO.FORSLAG_TIL_VEDTAK
        Behandling.TilstandType.Låst -> BehandlingTilstandDTO.LÅST
        Behandling.TilstandType.Avbrutt -> BehandlingTilstandDTO.AVBRUTT
        Behandling.TilstandType.Ferdig -> BehandlingTilstandDTO.FERDIG
        Behandling.TilstandType.Redigert -> BehandlingTilstandDTO.REDIGERT
        Behandling.TilstandType.TilGodkjenning -> BehandlingTilstandDTO.TIL_GODKJENNING
        Behandling.TilstandType.TilBeslutning -> BehandlingTilstandDTO.TIL_BESLUTNING
    }

internal fun Behandling.tilSaksbehandlersVurderinger() =
    withLoggingContext("behandlingId" to this.behandlingId.toString()) {
        val endredeOpplysninger = opplysninger().somListe().filter { it.kilde is Saksbehandlerkilde }
        val erEgen: (Opplysning<*>) -> Boolean = opplysninger::erEgen

        SaksbehandlersVurderingerDTO(
            behandlingId = behandlingId,
            opplysninger =
                endredeOpplysninger.groupBy { it.opplysningstype }.map { (type, opplysninger) ->
                    OpplysningerDTO(
                        opplysningTypeId = type.id.uuid,
                        navn = type.navn,
                        datatype = type.datatype.tilDataTypeDTO(),
                        perioder = opplysninger.map { opplysning -> opplysning.tilOpplysningsperiodeDTO(erEgen) },
                    )
                },
        )
    }

private fun Regelsett.tilVurderingsresultatDTO(opplysninger: LesbarOpplysninger): RegelsettDTO {
    // Vi ønsker kun å ta med produkter som faktisk har vært produsert i løpet av behandlingsskjeden
    val produkter = produserer.filter { opplysninger.har(it) }

    return RegelsettDTO(
        id = Base64.UrlSafe.encode(hjemmel.hashCode().toString().encodeToByteArray()),
        navn = hjemmel.kortnavn,
        hjemmel =
            HjemmelDTO(
                kilde = LovkildeDTO(hjemmel.kilde.navn, hjemmel.kilde.kortnavn),
                kapittel = hjemmel.kapittel.toString(),
                paragraf = hjemmel.paragraf.toString(),
                tittel = hjemmel.toString(),
                url = hjemmel.url,
            ),
        relevantForResultat = erRelevantForResultat(opplysninger),
        type =
            when (type) {
                RegelsettType.Vilkår -> RegelsettTypeDTO.VILKÅR
                RegelsettType.Fastsettelse -> RegelsettTypeDTO.FASTSETTELSE
                RegelsettType.Prosess -> RegelsettTypeDTO.PROSESS
            },
        // Litt rart navn. Dette er opplysningstypene som utgjør "utfallet" av et regelsett.
        opplysningTypeId = utfall?.id?.uuid,
        opplysninger = produkter.map { it.id.uuid },
    )
}

private fun Regelsett.erRelevantForResultat(opplysninger: LesbarOpplysninger): Boolean {
    if (påvirkerResultat(opplysninger)) return true

    return opplysninger
        .somListe()
        .map { it.gyldighetsperiode.fraOgMed }
        .distinct()
        .any { dato -> påvirkerResultat(opplysninger.forDato(dato)) }
}

private fun Opplysningstype<*>.tilFormålDTO(): FormålDTO =
    when (formål) {
        Opplysningsformål.Legacy -> FormålDTO.LEGACY
        Opplysningsformål.Bruker -> FormålDTO.BRUKER
        Opplysningsformål.Register -> FormålDTO.REGISTER
        Opplysningsformål.Regel -> FormålDTO.REGEL
    }

// TODO: Denne bor nok et annet sted - men bare for å vise at det er mulig å ha en slik funksjon
internal val redigerbareOpplysninger =
    object : Redigerbar {
        private val redigerbare
            get() =
                buildSet {
                    addAll(
                        listOf(
                            // Det skal ikke være nødvendig å la saksbehandler manipulere lenger. Som en siste utvei kan vi legge den til igjen ved behov
                            // harLøpendeRett,
                            prøvingsdato,
                            ønsketdato,
                            // 4-2 Opphold
                            bostedsland,
                            oppholdINorge,
                            unntakForOpphold,
                            medlemFolketrygden,
                            // 4-3
                            kravPåLønn,
                            kravTilArbeidstidsreduksjon,
                            beregningsregel6mnd,
                            beregningsregel12mnd,
                            beregningsregel36mnd,
                            beregnetArbeidstid,
                            nyArbeidstid,
                            // forskrift 4-10 Tre påfølgende meldeperioder uten tilstrekkelig tap av arbeidstid
                            trePåfølgendePerioderUtenTilstrekkeligTap,
                            // 4-5
                            kravTilArbeidssøker,
                            ønsketArbeidstid,
                            minimumVanligArbeidstid,
                            kanJobbeDeltid,
                            kanJobbeHvorSomHelst,
                            erArbeidsfør,
                            villigTilEthvertArbeid,
                            godkjentDeltidssøker,
                            godkjentLokalArbeidssøker,
                            godkjentArbeidsufør,
                            skalReellArbeidssøkerVurderes,
                            // 4-5 Registrert arbeidssøker
                            ønskerÅVæreRegistrertArbeidssøker,
                            // 4-6 Utdanning
                            tarUtdanning,
                            deltakelseIArbeidsmarkedstiltak,
                            opplæringForInnvandrere,
                            grunnskoleopplæring,
                            høyereYrkesfagligUtdanning,
                            høyereUtdanning,
                            deltakelsePåKurs,
                            // 4-7 Permittering
                            skalPermitteringVurderes,
                            godkjentPermitteringsårsak,
                            erPermitteringenMidlertidig,
                            antallPermitteringsdager,
                            // TODO: Skal denne være redigerbar?
                            permitteringsdag,
                            // Fiskeperm
                            skalPermitteringFiskeforedlingVurderes,
                            erPermitteringenFraFiskeindustriMidlertidig,
                            godkjentÅrsakPermitteringFraFiskindustri,
                            // 4-8 Meldeplikt og møteplikt
                            oppfyllerMeldeplikt,
                            // 4-10 Sanksjon
                            harSanksjon,
                            antallSanksjonsuker,
                            // 4-19 Verneplikt
                            oppfyllerKravetTilVerneplikt,
                            skalVernepliktVurderes,
                            // 4-20 Tidsbegrenset
                            harTidsbegrensetBortfall,
                            antallBortfallsuker,
                            // 4-22 Streik og lockout
                            deltarIStreikOgLockout,
                            sammeBedriftOgPåvirket,
                            // 4-23 Krav til alder
                            kravTilAlder,
                            // 4-24 Fulle ytelser
                            ikkeFulleYtelser,
                            // 4-25 Samordning
                            samordnetArbeidstid,
                            sykepenger,
                            pleiepenger,
                            omsorgspenger,
                            opplæringspenger,
                            uføre,
                            foreldrepenger,
                            svangerskapspenger,
                            sykepengerDagsats,
                            pleiepengerDagsats,
                            omsorgspengerDagsats,
                            opplæringspengerDagsats,
                            uføreDagsats,
                            skalUføreSamordnes,
                            foreldrepengerDagsats,
                            svangerskapspengerDagsats,
                            // 4-28 Utestenging
                            utestengt,
                            // 4-12 Redigering av barne opplysninger
                            barn,
                            arbeidstidsreduksjonIkkeBruktTidligere,
                            barnetilleggetsStørrelse,
                            // 21-3 Medlemmets opplysningsplikt
                            oppfyllerOpplysningsplikt,
                            // 21-7 Uriktige opplysninger
                            uriktigeOpplysninger,
                            holderTilbake,
                            unnlateråEtterkommePålegg,
                            // Forvaltningsloven kapittel 6 - paragraf 35
                            skalOmgjøringUtenKlageVurderes,
                            endringIkkeTilSkade,
                            ikkeUnderretning,
                            ansesUgyldigVedtak,
                            // Gjenoppptak
                            // oppholdMedArbeidI12ukerEllerMer,
                            avbruddSkyldesArbeid,
                            // skalReberegneGrunnlag,
                            skalGjenopptakVurderes,
                            // Ferietillegg
                            antallDagerForbruk,
                            sumUtbetaltForÅr,
                            // Eksport
                            skalEksportVurderes,
                            skalHaEksport,
                            registrertIVertsland,
                            antallDagerFristForRegistrering,
                            // Etablering
                            etableringGodkjent,
                            skalEtableringVurderes,
                            nyVirksomhet,
                            selvforsørget,
                            godkjentNæringsfaglig,
                            ikkeSelvforskyldtArbeidsledig,
                            sluttDato,
                            overFemtiProsentEierandel,
                        ),
                    )

                    // 4-5 Registrert arbeidssøker
                    add(RegistrertArbeidssøker.oppyllerKravTilRegistrertArbeidssøker)

                    // Redigering for å kunne tilbakedatere søknader
                    add(søknadIdOpplysningstype)

                    // Valg mellom verneplikt og ordinære fastsettelser
                    add(skalBrukeVerneplikt)

                    if (unleash.isEnabled(Feature.REDIGERING_AV_DAGPENGEPERIODE.navn)) {
                        // Tillat justering av dagpengeperiode
                        add(Dagpengeperiode.ordinærPeriode)
                    }

                    // MANUELL overstyring av beregning
                    if (unleash.isEnabled(Feature.REDIGERING_AV_BEREGNING.navn)) {
                        add(Beregning.meldt)
                        add(Beregning.forbruk)
                        add(Beregning.forbruktEgenandel)
                        add(Beregning.gjenståendeEgenandel)
                        add(Beregning.gjenståendeDager)
                        add(Beregning.utbetaling)
                    }
                }

        override fun kanRedigere(opplysningstype: Opplysningstype<*>): Boolean = redigerbare.contains(opplysningstype)
    }
