package no.nav.dagpenger.regel.mottak

import com.github.navikt.tbd_libs.rapids_and_rivers.JsonMessage
import com.github.navikt.tbd_libs.rapids_and_rivers.test_support.TestRapid
import com.github.navikt.tbd_libs.rapids_and_rivers_api.MessageContext
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import no.nav.dagpenger.inntekt.v1.InntektKlasse
import no.nav.dagpenger.inntekt.v1.KlassifisertInntekt
import no.nav.dagpenger.inntekt.v1.KlassifisertInntektMåned
import no.nav.dagpenger.modell.hendelser.MigreringId
import no.nav.dagpenger.modell.hendelser.StartHendelseResultat
import no.nav.dagpenger.modell.hendelser.hendelseTypeOpplysningstype
import no.nav.dagpenger.opplysning.Avgjørelse
import no.nav.dagpenger.opplysning.BarnDatatype
import no.nav.dagpenger.opplysning.Boolsk
import no.nav.dagpenger.opplysning.Dato
import no.nav.dagpenger.opplysning.Desimaltall
import no.nav.dagpenger.opplysning.Faktum
import no.nav.dagpenger.opplysning.Gyldighetsperiode
import no.nav.dagpenger.opplysning.Heltall
import no.nav.dagpenger.opplysning.InntektDataType
import no.nav.dagpenger.opplysning.Opplysninger
import no.nav.dagpenger.opplysning.Opplysningstype
import no.nav.dagpenger.opplysning.Penger
import no.nav.dagpenger.opplysning.ProsessPlugin
import no.nav.dagpenger.opplysning.Prosesskontekst
import no.nav.dagpenger.opplysning.Prosessregister
import no.nav.dagpenger.opplysning.Tekst
import no.nav.dagpenger.opplysning.TemporalCollection
import no.nav.dagpenger.opplysning.regelkjøring.RegelkjøringLoopException
import no.nav.dagpenger.opplysning.regelkjøring.Regelkjøringsrapport
import no.nav.dagpenger.opplysning.verdier.Barn
import no.nav.dagpenger.opplysning.verdier.BarnListe
import no.nav.dagpenger.opplysning.verdier.Beløp
import no.nav.dagpenger.opplysning.verdier.Inntekt
import no.nav.dagpenger.regel.DagpengerRegistrering
import no.nav.dagpenger.regel.RegelverkDagpenger
import no.nav.dagpenger.regel.hendelse.MigrerYtelseHendelse
import no.nav.dagpenger.regel.hendelse.MigrertYtelse
import no.nav.dagpenger.regel.hendelse.SøknadInnsendtHendelse
import no.nav.dagpenger.regel.hendelse.Tilleggsopplysning
import no.nav.dagpenger.regel.prosess.Migreringsprosess
import no.nav.dagpenger.regel.regelsett.beregning.Beregning
import no.nav.dagpenger.regel.regelsett.beregning.BeregningsperiodeFabrikk
import no.nav.dagpenger.regel.regelsett.fastsetting.Dagpengegrunnlag
import no.nav.dagpenger.regel.regelsett.fastsetting.DagpengenesStørrelse
import no.nav.dagpenger.regel.regelsett.fastsetting.Dagpengeperiode
import no.nav.dagpenger.regel.regelsett.fastsetting.Egenandel
import no.nav.dagpenger.regel.regelsett.fastsetting.SamordingUtenforFolketrygden
import no.nav.dagpenger.regel.regelsett.fastsetting.Samordning
import no.nav.dagpenger.regel.regelsett.fastsetting.Sanksjonsperiode
import no.nav.dagpenger.regel.regelsett.fastsetting.Vanligarbeidstid
import no.nav.dagpenger.regel.regelsett.vilkår.Alderskrav
import no.nav.dagpenger.regel.regelsett.vilkår.KravPåDagpenger
import no.nav.dagpenger.regel.regelsett.vilkår.Minsteinntekt
import no.nav.dagpenger.regel.regelsett.vilkår.Opphold
import no.nav.dagpenger.regel.regelsett.vilkår.ReellArbeidssøker
import no.nav.dagpenger.regel.regelsett.vilkår.RegistrertArbeidssøker
import no.nav.dagpenger.regel.regelsett.vilkår.Rettighetstype
import no.nav.dagpenger.regel.regelsett.vilkår.Søknadstidspunkt
import no.nav.dagpenger.regel.regelsett.vilkår.TapAvArbeidsinntektOgArbeidstid
import no.nav.dagpenger.regel.regelsett.vilkår.Utdanning
import no.nav.dagpenger.regel.regelsett.vilkår.Utestengning
import no.nav.dagpenger.regel.regelsett.vilkår.Verneplikt
import no.nav.dagpenger.regelverk.HendelseMottaker
import no.nav.dagpenger.testsupport.dokumentasjon.markdownOptions
import no.nav.dagpenger.uuid.UUIDv7
import org.approvaltests.Approvals
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.NullSource
import org.junit.jupiter.params.provider.ValueSource
import org.slf4j.MDC
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import tools.jackson.module.kotlin.readValue
import java.nio.file.Paths
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.util.UUID
import no.nav.dagpenger.inntekt.v1.Inntekt as InntektV1

class MigrerYtelseMottakTest {
    private val jsonMapper = JsonMapper.builder().build()
    private val rapid = TestRapid()
    private val migreringId = UUIDv7.ny()
    private val migreringTidspunkt = LocalDate.of(2026, 1, 10)
    private val hendelseMottaker = mockk<HendelseMottaker>(relaxed = true)
    private val opplysningstyper = DagpengerRegistrering().opplysningstyper

    init {
        MigrerYtelseMottak(rapid, hendelseMottaker, opplysningstyper)
    }

    @Test
    fun `json som ga ugyldig periode i dev`() {
        rapid.sendTestMessage(ugyldigDatoJson)
    }

    @Test
    fun `bevarer innsendte fakta og gyldighetsperioder i melding med manglende opplysninger`() {
        val fødselsdato = Alderskrav.fødselsdato
        val antallBarn = DagpengenesStørrelse.antallBarn
        val opplysninger =
            listOf(
                opplysning(fødselsdato, "1990-01-01", "2024-01-01"),
                opplysning(antallBarn, 0, "2024-01-01", "2024-06-30"),
                opplysning(antallBarn, 1, "2024-07-01"),
            )
        val sendtMelding = melding(opplysninger)
        rapid.sendTestMessage(sendtMelding)

        val feilet = rapid.inspektør.message(0)
        feilet["@event_name"].asString() shouldBe "migrering_manglende_opplysninger"
        feilet["opplysninger"] shouldBe jsonMapper.readTree(sendtMelding)["opplysninger"]
        feilet["manglendeOpplysninger"].values().map { it["uuid"].asString() } shouldBe
            feilet["manglendeOpplysninger"]
                .values()
                .map { it["uuid"].asString() }
                .distinct()
                .sorted()
        feilet["manglendeOpplysninger"].values().forEach { UUID.fromString(it["uuid"].asString()) }
        rapid.inspektør.size shouldBe 1
        rapid.sendTestMessage(feilet.toString())
        rapid.inspektør.size shouldBe 1
        verify(exactly = 0) { hendelseMottaker.behandle(any(), any(), any()) }
    }

    @Test
    fun `avviser innsendte vilkårsvurderinger`() {
        val vilkår = Opphold.oppfyllerKravet

        shouldThrow<IllegalArgumentException> {
            rapid.sendTestMessage(melding(listOf(opplysning(vilkår, true))))
        }

        verify(exactly = 0) { hendelseMottaker.behandle(any(), any(), any()) }
    }

    @Test
    fun `frode`() {
        val oppgitt =
            listOf(
                Tilleggsopplysning(Søknadstidspunkt.prøvingsdato, LocalDate.of(2026, 1, 5)),
                Tilleggsopplysning(
                    Alderskrav.fødselsdato,
                    LocalDate.of(1950, 1, 1),
                    Gyldighetsperiode(LocalDate.of(2024, 1, 1)),
                ),
            )

        val event = hendelse(oppgitt)
        val forhåndskjøring = event.lagFaktagrunnlag()

        val regelkjøringsrapport = event.forretningsprosess.regelkjøring(forhåndskjøring).evaluer()

        regelkjøringsrapport.mangler.filterNot { it in Migreringsprosess.kvoterViSkalMigrere } shouldHaveSize 1
    }

    @Test
    fun `forhåndskjøring og behandling bygger separate fakta fra samme grunnlag`() {
        val oppgitt =
            Tilleggsopplysning(
                Dagpengegrunnlag.grunnlag,
                Beløp(310630),
                Gyldighetsperiode(LocalDate.of(2024, 1, 1)),
            )
        val event = hendelse(listOf(oppgitt))
        val forhåndskjøring = event.lagFaktagrunnlag()

        event.forretningsprosess.regelkjøring(forhåndskjøring).evaluer()

        val behandling =
            event
                .behandling(null, TemporalCollection())
                .let { it as StartHendelseResultat.Opprettet }
                .behandling
        val behandlingsopplysninger = behandling.opplysninger()

        behandlingsopplysninger.finnOpplysning(Dagpengegrunnlag.grunnlag).verdi shouldBe Beløp(310630)
        behandlingsopplysninger.har(DagpengenesStørrelse.antallBarn) shouldBe false
        behandlingsopplysninger.har(Opphold.oppfyllerKravet) shouldBe false
        forhåndskjøring.finnOpplysning(Dagpengegrunnlag.grunnlag).id shouldNotBe
            behandlingsopplysninger.finnOpplysning(Dagpengegrunnlag.grunnlag).id
        val søknadId = forhåndskjøring.finnOpplysning(Søknadstidspunkt.søknadIdOpplysningstype).verdi
        UUID.fromString(søknadId).version() shouldBe 4
        behandlingsopplysninger.finnOpplysning(Søknadstidspunkt.søknadIdOpplysningstype).verdi shouldBe søknadId
        event.lagFaktagrunnlag().finnOpplysning(Søknadstidspunkt.søknadIdOpplysningstype).verdi shouldBe søknadId
        hendelse().lagFaktagrunnlag().finnOpplysning(Søknadstidspunkt.søknadIdOpplysningstype).verdi shouldNotBe søknadId
    }

    @Test
    fun `overstyrer standardverdier og legger til andre fakta før regelkjøringen`() {
        val resultat =
            lagFerdigFaktagrunnlag(
                fødselsdato = LocalDate.of(1950, 1, 1),
                overstyringer =
                    listOf(
                        Tilleggsopplysning(Rettighetstype.ordinærArbeid, false),
                        Tilleggsopplysning(ReellArbeidssøker.ønsketArbeidstid, 20.0),
                        Tilleggsopplysning(ReellArbeidssøker.erArbeidsfør, false),
                        Tilleggsopplysning(Dagpengegrunnlag.grunnlag, Beløp(310630)),
                    ),
            )

        resultat.rapport.erFerdig() shouldBe true
        resultat.forhåndskjøring.finnOpplysning(Rettighetstype.ordinærArbeid).verdi shouldBe false
        resultat.forhåndskjøring.finnOpplysning(ReellArbeidssøker.ønsketArbeidstid).verdi shouldBe 20.0
        resultat.forhåndskjøring.finnOpplysning(ReellArbeidssøker.erArbeidsfør).verdi shouldBe false
        resultat.forhåndskjøring.finnOpplysning(ReellArbeidssøker.kanJobbeDeltid).verdi shouldBe true
        resultat.forhåndskjøring.finnOpplysning(Dagpengegrunnlag.grunnlag).verdi shouldBe Beløp(310630)
        resultat.forhåndskjøring.finnOpplysning(Rettighetstype.lønnsgaranti).verdi shouldBe false
    }

    @Test
    fun `standardfakta beskriver ordinær ytelse med bosted i Norge og reell arbeidssøker`() {
        val opplysninger = lagFerdigFaktagrunnlag(LocalDate.of(1950, 1, 1)).forhåndskjøring

        opplysninger.finnOpplysning(Søknadstidspunkt.ønsketdato).verdi shouldBe
            opplysninger.finnOpplysning(Søknadstidspunkt.prøvingsdato).verdi
        listOf(
            Opphold.bostedsland,
            ReellArbeidssøker.kanJobbeDeltid,
            ReellArbeidssøker.kanJobbeHvorSomHelst,
            ReellArbeidssøker.erArbeidsfør,
            ReellArbeidssøker.villigTilEthvertArbeid,
            Rettighetstype.skalReellArbeidssøkerVurderes,
            Rettighetstype.ordinærArbeid,
        ).forEach { opplysninger.finnOpplysning(it).verdi shouldBe true }
        opplysninger.finnOpplysning(ReellArbeidssøker.ønsketArbeidstid).verdi shouldBe 37.5
        listOf(
            Utdanning.tarUtdanning,
            Verneplikt.avtjentVerneplikt,
            Rettighetstype.skalPermitteringVurderes,
            Rettighetstype.skalPermitteringFiskeforedlingVurderes,
            Rettighetstype.skalVernepliktVurderes,
            Rettighetstype.skalGjenopptakVurderes,
            Rettighetstype.skalEksportVurderes,
            Rettighetstype.skalEtableringVurderes,
            Rettighetstype.lønnsgaranti,
        ).forEach { opplysninger.finnOpplysning(it).verdi shouldBe false }
    }

    @Test
    fun `starter behandling når rapporten er ferdig også når beregnet vilkår er false`() {
        val ferdigFaktagrunnlag = lagFerdigFaktagrunnlag(LocalDate.of(1950, 1, 1))
        ferdigFaktagrunnlag.rapport.erFerdig() shouldBe true
        ferdigFaktagrunnlag.rapport.manglerOpplysninger() shouldBe false
        ferdigFaktagrunnlag.forhåndskjøring.finnOpplysning(Alderskrav.kravTilAlder).verdi shouldBe false
        ferdigFaktagrunnlag
            .forhåndskjøring
            .finnOpplysning(Alderskrav.fødselsdato)
            .kilde
            ?.meldingsreferanseId shouldBe ferdigFaktagrunnlag.event.meldingsreferanseId

        rapid.sendTestMessage(
            melding(
                ferdigFaktagrunnlag.opplysninger.map { (type, verdi) ->
                    opplysning(type, jsonVerdi(verdi))
                },
            ),
        )

        val hendelse = slot<MigrerYtelseHendelse>()
        verify(exactly = 1) { hendelseMottaker.behandle(capture(hendelse), any(), any()) }
        hendelse.captured.eksternId shouldBe MigreringId(migreringId)
        rapid.inspektør.size shouldBe 0

        val behandling =
            hendelse.captured
                .behandling(null, TemporalCollection())
                .let { it as StartHendelseResultat.Opprettet }
                .behandling
        behandling.opplysninger.har(Alderskrav.kravTilAlder) shouldBe false
        behandling.opplysninger.finnOpplysning(Søknadstidspunkt.prøvingsdato).verdi shouldBe LocalDate.of(2026, 1, 5)
        behandling
            .opplysninger
            .finnOpplysning(SøknadInnsendtHendelse.fagsakIdOpplysningstype)
            .verdi shouldBe 13699879
        behandling
            .opplysninger
            .finnOpplysning(Alderskrav.fødselsdato)
            .kilde
            ?.meldingsreferanseId shouldBe hendelse.captured.meldingsreferanseId
        val faktiskRapport =
            hendelse.captured.forretningsprosess
                .regelkjøring(behandling.opplysninger)
                .evaluer()
        faktiskRapport.erFerdig() shouldBe true
        behandling.opplysninger.finnOpplysning(Alderskrav.kravTilAlder).verdi shouldBe false
    }

    @ParameterizedTest
    @ValueSource(booleans = [true, false])
    fun `krever innvilgede verdier og forbrukt egenandel før migrering eller simulering`(simulering: Boolean) {
        val krav = setOf(Egenandel.egenandel, Dagpengeperiode.antallStønadsuker, Beregning.forbruktEgenandel)
        val faktagrunnlag =
            lagFerdigFaktagrunnlag(
                fødselsdato = LocalDate.of(1990, 1, 1),
                overstyringer = listOf(Tilleggsopplysning(RegistrertArbeidssøker.registrertArbeidssøker, true)),
            )
        val opplysninger =
            faktagrunnlag.opplysninger
                .filterNot { (type, _) -> type in krav }
                .map { (type, verdi) -> opplysning(type, jsonVerdi(verdi)) }

        rapid.sendTestMessage(melding(opplysninger = opplysninger, simulering = simulering))

        verify(exactly = 0) { hendelseMottaker.behandle(any(), any(), any()) }
        rapid.inspektør.size shouldBe 1
        val svar = rapid.inspektør.message(0)
        svar["@event_name"].asString() shouldBe "migrering_manglende_opplysninger"
        svar["manglendeOpplysninger"].values().map { it["uuid"].asString() }.toSet() shouldBe
            krav.map { it.id.uuid.toString() }.toSet()
    }

    @ParameterizedTest
    @ValueSource(booleans = [true, false])
    @NullSource
    fun `simulering publiserer simulerteOpplysninger mens false og utelatt felt starter behandling`(simulering: Boolean?) {
        val faktagrunnlag = lagFerdigFaktagrunnlag(LocalDate.of(1990, 1, 1))
        val sendtMelding =
            melding(
                opplysninger =
                    faktagrunnlag.opplysninger.map { (type, verdi) ->
                        opplysning(type, jsonVerdi(verdi))
                    },
                simulering = simulering,
            )

        rapid.sendTestMessage(sendtMelding)

        if (simulering == true) {
            verify(exactly = 0) { hendelseMottaker.behandle(any(), any(), any()) }
            rapid.inspektør.size shouldBe 1
            val svar = rapid.inspektør.message(0)
            svar["@event_name"].asString() shouldBe "migrering_simulering_resultat"
            svar["simulering"].asBoolean() shouldBe true
            svar["opplysninger"] shouldBe jsonMapper.readTree(sendtMelding)["opplysninger"]
            svar["simulerteOpplysninger"].isArray shouldBe true
            svar["simulerteOpplysninger"]
                .values()
                .single {
                    it["opplysningTypeId"].asString() ==
                        KravPåDagpenger.harLøpendeRett.id.uuid
                            .toString()
                }["perioder"]
                .single()["verdi"]["verdi"]
                .isBoolean shouldBe true

            rapid.sendTestMessage(svar.toString())
            rapid.inspektør.size shouldBe 1
            verify(exactly = 0) { hendelseMottaker.behandle(any(), any(), any()) }
        } else {
            val hendelse = slot<MigrerYtelseHendelse>()
            verify(exactly = 1) { hendelseMottaker.behandle(capture(hendelse), any(), any()) }
            hendelse.captured.eksternId shouldBe MigreringId(migreringId)
            rapid.inspektør.size shouldBe 0
        }
    }

    @Test
    fun `søknadId har åpen periode fra prøvingsdato eller migreringsdato`() {
        val prøvingsdato = LocalDate.of(2025, 12, 1)
        val migreringsdato = LocalDate.of(2026, 1, 5)
        val innvilgetTilOgMed = migreringsdato.plusMonths(1)

        fun periode(fakta: List<Tilleggsopplysning<*>>) =
            hendelse(fakta, migreringsdato, innvilgetTilOgMed)
                .lagFaktagrunnlag()
                .finnOpplysning(Søknadstidspunkt.søknadIdOpplysningstype)
                .gyldighetsperiode

        periode(listOf(Tilleggsopplysning(Søknadstidspunkt.prøvingsdato, prøvingsdato))) shouldBe Gyldighetsperiode(prøvingsdato)
        periode(emptyList()) shouldBe Gyldighetsperiode(migreringsdato)
    }

    @Test
    fun `fagsakId og gjenopptaksvurdering gjelder fra prøvingsdato til innvilget sluttdato`() {
        val prøvingsdato = LocalDate.of(2025, 12, 1)
        val migreringsdato = LocalDate.of(2026, 1, 5)
        val innvilgetTilOgMed = migreringsdato.plusMonths(1)
        val fakta = listOf(Tilleggsopplysning(Søknadstidspunkt.prøvingsdato, prøvingsdato))

        listOf(fakta to prøvingsdato, emptyList<Tilleggsopplysning<*>>() to migreringsdato).forEach { (tilleggsopplysninger, fraOgMed) ->
            val opplysninger =
                hendelse(tilleggsopplysninger, migreringsdato, innvilgetTilOgMed)
                    .lagFaktagrunnlag()
                    .forDato(fraOgMed)
            val forventet = Gyldighetsperiode(fraOgMed, innvilgetTilOgMed)

            opplysninger.finnOpplysning(SøknadInnsendtHendelse.fagsakIdOpplysningstype).gyldighetsperiode shouldBe forventet
            opplysninger.finnOpplysning(Rettighetstype.skalGjenopptakVurderes).gyldighetsperiode shouldBe forventet
        }
    }

    @Test
    fun `simulering ber om ønsket arbeidstid når prøvingsdatoen er før migreringsdatoen`() {
        val opplysninger =
            lagFerdigFaktagrunnlag(LocalDate.of(1990, 1, 1))
                .opplysninger
                .filterNot { (type, _) -> type == ReellArbeidssøker.ønsketArbeidstid }
                .map { (type, verdi) -> opplysning(type, jsonVerdi(verdi)) }

        rapid.sendTestMessage(melding(opplysninger, migreringTidspunkt = "2026-01-19", simulering = true))

        rapid.inspektør.size shouldBe 1
        val svar = rapid.inspektør.message(0)
        svar["@event_name"].asString() shouldBe "migrering_manglende_opplysninger"
        svar["manglendeOpplysninger"].values().map { it["uuid"].asString() } shouldContain
            ReellArbeidssøker.ønsketArbeidstid.id.uuid
                .toString()
    }

    @Test
    fun `simulering bruker saldo før migrering når prøvingsdatoen er tidligere`() {
        val faktagrunnlag = lagFerdigFaktagrunnlag(LocalDate.of(1990, 1, 1))
        val grunnlag =
            faktagrunnlag.opplysninger
                .filterNot { (type, _) -> type in Migreringsprosess.kvoterViSkalMigrere }
                .map { (type, verdi) -> opplysning(type, jsonVerdi(verdi)) }
        val saldoer =
            listOf(
                opplysning(Beregning.forbrukt, 10),
                opplysning(Beregning.gjenståendeDager, 395),
                opplysning(Beregning.forbruktEgenandel, 2700),
                opplysning(Beregning.gjenståendeEgenandel, 0),
            )
        val sisteForbruksdag = opplysning(Beregning.sisteForbruksdag, "2026-01-15")

        fun simuler(opplysninger: List<Map<String, Any?>>): JsonNode {
            rapid.reset()
            rapid.sendTestMessage(melding(opplysninger, migreringTidspunkt = "2026-01-19", simulering = true))
            rapid.inspektør.size shouldBe 1
            return rapid.inspektør.message(0)
        }

        val utenSisteForbruksdag = simuler(grunnlag + saldoer)
        utenSisteForbruksdag["@event_name"].asString() shouldBe "migrering_manglende_opplysninger"
        utenSisteForbruksdag["manglendeOpplysninger"].values().map { it["uuid"].asString() } shouldBe
            listOf(
                Beregning.sisteForbruksdag.id.uuid
                    .toString(),
            )

        val utenGjenståendeEgenandel = simuler(grunnlag + saldoer.dropLast(1) + sisteForbruksdag)
        utenGjenståendeEgenandel["manglendeOpplysninger"].values().map { it["uuid"].asString() } shouldBe
            listOf(
                Beregning.gjenståendeEgenandel.id.uuid
                    .toString(),
            )

        val komplett = simuler(grunnlag + saldoer + sisteForbruksdag)
        komplett["@event_name"].asString() shouldBe "migrering_simulering_resultat"
        komplett["manglendeOpplysninger"].values().toList() shouldBe emptyList()
    }

    @Test
    fun `tilleggsopplysninger kan ikke overstyre migreringshendelsens dato`() {
        shouldThrow<IllegalArgumentException> {
            hendelse(
                listOf(
                    Tilleggsopplysning(
                        hendelseTypeOpplysningstype,
                        MigrerYtelseHendelse::class.java.simpleName,
                        Gyldighetsperiode.kun(LocalDate.of(2026, 1, 1)),
                    ),
                ),
            )
        }
    }

    @Test
    fun `simuleringsfeil publiserer ny avbruddsmelding med ident og årsak`() {
        listOf(
            Exception("Feil med sensitiv feilmelding"),
            RegelkjøringLoopException("Feil med sensitiv feilmelding"),
        ).forEach { exception ->
            val rapidMedFeilendeSimulator = TestRapid()
            val hendelseMottaker = mockk<HendelseMottaker>(relaxed = true)
            val tidligereMigreringId = MDC.get("migreringId")
            val tidligereSakId = MDC.get("sakId")
            MigrerYtelseMottak(
                rapidMedFeilendeSimulator,
                hendelseMottaker,
                opplysningstyper,
                simulator = { _, _ ->
                    MDC.get("migreringId") shouldBe migreringId.toString()
                    MDC.get("sakId") shouldBe "13699879"
                    throw exception
                },
            )
            val sendtMelding = melding(simulering = true)

            rapidMedFeilendeSimulator.sendTestMessage(sendtMelding)

            MDC.get("migreringId") shouldBe tidligereMigreringId
            MDC.get("sakId") shouldBe tidligereSakId
            rapidMedFeilendeSimulator.inspektør.size shouldBe 1
            val svar = rapidMedFeilendeSimulator.inspektør.message(0)
            svar["@event_name"].asString() shouldBe "migrering_avbrutt"
            svar["migreringId"].asString() shouldBe migreringId.toString()
            svar["sakId"].asInt() shouldBe 13699879
            svar["ident"] shouldBe jsonMapper.readTree(sendtMelding)["ident"]
            svar["årsak"]["kode"].asString() shouldBe "SIMULERING_FEILET"
            svar["årsak"]["beskrivelse"].asString() shouldBe "Simulering av migreringen feilet."
            svar.has("melding") shouldBe false
            svar.has("opplysninger") shouldBe false
            svar.has("simulering") shouldBe true
            svar.has("simulerteOpplysninger") shouldBe false
            svar.has("manglendeOpplysninger") shouldBe false
            verify(exactly = 0) { hendelseMottaker.behandle(any(), any(), any()) }

            rapidMedFeilendeSimulator.sendTestMessage(svar.toString())
            rapidMedFeilendeSimulator.inspektør.size shouldBe 1
            verify(exactly = 0) { hendelseMottaker.behandle(any(), any(), any()) }
        }
    }

    @Test
    fun `simulering gir samme opplysninger som behandling inkludert dagsats og rettighetsperioder`() {
        val inntekt =
            Inntekt(
                InntektV1(
                    inntektsId = UUIDv7.ny().toString(),
                    sisteAvsluttendeKalenderMåned = YearMonth.of(2025, 11),
                    inntektsListe =
                        (0L..35L).map { måned ->
                            KlassifisertInntektMåned(
                                årMåned = YearMonth.of(2025, 11).minusMonths(måned),
                                klassifiserteInntekter =
                                    listOf(KlassifisertInntekt(50000.toBigDecimal(), InntektKlasse.ARBEIDSINNTEKT)),
                                harAvvik = false,
                            )
                        },
                ),
            )
        val barn =
            BarnListe(
                barn = listOf(Barn(fødselsdato = LocalDate.of(2020, 3, 1), kvalifiserer = true)),
            )
        val grunnlag =
            lagFerdigFaktagrunnlag(
                LocalDate.of(1990, 1, 1),
                listOf(
                    Tilleggsopplysning(RegistrertArbeidssøker.registrertArbeidssøker, true),
                    Tilleggsopplysning(Minsteinntekt.inntektFraSkatt, inntekt),
                    Tilleggsopplysning(DagpengenesStørrelse.barn, barn),
                ),
            )
        val fakta = grunnlag.opplysninger.map { (type, verdi) -> opplysning(type, jsonVerdi(verdi)) }

        rapid.sendTestMessage(melding(fakta, simulering = true))

        verify(exactly = 0) { hendelseMottaker.behandle(any(), any(), any()) }
        rapid.inspektør.size shouldBe 1
        val svar = rapid.inspektør.message(0)
        val simulerte = svar["simulerteOpplysninger"].values().toList()
        simulerte.isNotEmpty() shouldBe true
        simulerte.forEach {
            it["opplysningTypeId"].isString shouldBe true
            it["perioder"].isArray shouldBe true
            it["perioder"].forEach { periode ->
                periode.has("id") shouldBe true
                periode.has("opprettet") shouldBe true
                periode.has("type") shouldBe false
                periode.has("kilde") shouldBe false
                periode.has("utledetAv") shouldBe false
                periode.has("erstatter") shouldBe false
            }
            it.has("erstatter") shouldBe false
        }

        fun simulert(type: Opplysningstype<*>) =
            simulerte.single { it["opplysningTypeId"].asString() == type.id.uuid.toString() }["perioder"].single()

        simulert(Alderskrav.kravTilAlder)["verdi"]["verdi"].asBoolean() shouldBe true
        simulert(KravPåDagpenger.harLøpendeRett)["verdi"]["verdi"].asBoolean() shouldBe true
        simulert(KravPåDagpenger.harLøpendeRett)["gyldigFraOgMed"].asString() shouldBe "2026-01-05"
        simulert(Minsteinntekt.inntektFraSkatt)["verdi"]["verdi"].asString() shouldBe inntekt.verdi.inntektsId
        simulert(DagpengenesStørrelse.barn)["verdi"]["verdi"][0]["fødselsdato"].asString() shouldBe "2020-03-01"
        simulert(DagpengenesStørrelse.barn)["verdi"]["verdi"][0]["forsørgeransvar"].asBoolean() shouldBe true
        (svar.toString().toByteArray(Charsets.UTF_8).size < 1_000_000) shouldBe true

        rapid.sendTestMessage(melding(fakta, simulering = false))

        val startet = slot<MigrerYtelseHendelse>()
        verify(exactly = 1) { hendelseMottaker.behandle(capture(startet), any(), any()) }
        rapid.inspektør.size shouldBe 1
        val behandling =
            (startet.captured.behandling(null, TemporalCollection()) as StartHendelseResultat.Opprettet).behandling
        behandling.håndter(startet.captured)
        RegelverkDagpenger.avgjørelse(behandling.opplysninger) shouldBe Avgjørelse.Innvilgelse
        simulert(DagpengenesStørrelse.dagsatsEtterSamordningMedBarnetillegg)["verdi"]["verdi"].decimalValue() shouldBe
            behandling.opplysninger
                .finnOpplysning(DagpengenesStørrelse.dagsatsEtterSamordningMedBarnetillegg)
                .verdi.verdien
        simulert(Minsteinntekt.inntektFraSkatt)["verdi"]["verdi"].asString() shouldBe inntekt.verdi.inntektsId
        val søknadIdUuid =
            Søknadstidspunkt.søknadIdOpplysningstype.id.uuid
                .toString()
        val forventet =
            behandling.opplysninger.simulerteOpplysninger().filterNot {
                it.opplysningTypeId == søknadIdUuid
            }
        val forventedeVerdier =
            jsonMapper.readTree(jsonMapper.writeValueAsString(forventet)).values().toList()
        val simulerteUtenSøknadId =
            simulerte.filterNot { it["opplysningTypeId"].asString() == søknadIdUuid }
        simulerteUtenSøknadId.size shouldBe
            forventedeVerdier.map { it["opplysningTypeId"].asString() }.toSet().size
        simulerteUtenSøknadId.map { it["opplysningTypeId"].asString() }.toSet() shouldBe
            forventedeVerdier.map { it["opplysningTypeId"].asString() }.toSet()
        // Period-ID-er og opprettelsestidspunkt er nye for hver hendelse; sammenlign derfor perioder etter gyldighetsdato.
        forventedeVerdier.forEach { forventetVerdi ->
            val typeId = forventetVerdi["opplysningTypeId"].asString()
            withClue("Opplysningstype $typeId") {
                val gruppe = simulerteUtenSøknadId.single { it["opplysningTypeId"].asString() == typeId }
                gruppe["navn"] shouldBe forventetVerdi["navn"]
                gruppe["datatype"] shouldBe forventetVerdi["datatype"]
                val faktiskePerioder = gruppe["perioder"].values().toList()
                val forventedePerioder = forventetVerdi["perioder"].values().toList()
                faktiskePerioder.size shouldBe forventedePerioder.size

                fun gyldighetsperiode(
                    fra: String?,
                    til: String?,
                ) = fra.orEmpty() to til.orEmpty()

                fun JsonNode.gyldighetsperiode() =
                    gyldighetsperiode(
                        this["gyldigFraOgMed"]?.takeUnless { it.isNull }?.asString(),
                        this["gyldigTilOgMed"]?.takeUnless { it.isNull }?.asString(),
                    )

                val faktiskePerioderPerGyldighet = faktiskePerioder.groupBy { it.gyldighetsperiode() }
                val forventedePerioderPerGyldighet = forventedePerioder.groupBy { it.gyldighetsperiode() }
                faktiskePerioderPerGyldighet.keys shouldBe forventedePerioderPerGyldighet.keys

                fun sammenlignbarVerdi(periode: JsonNode): String {
                    val verdi = periode["verdi"]
                    return if (typeId ==
                        DagpengenesStørrelse.barnSomGirTillegg.id.uuid
                            .toString()
                    ) {
                        jsonMapper.writeValueAsString(
                            verdi.properties().filter { it.key != "søknadBarnId" }.associate { it.key to it.value },
                        )
                    } else {
                        verdi.toString()
                    }
                }

                faktiskePerioderPerGyldighet.forEach { (gyldighetsperiode, faktiske) ->
                    val forventede = forventedePerioderPerGyldighet.getValue(gyldighetsperiode)
                    faktiske.size shouldBe forventede.size
                    faktiske.map { sammenlignbarVerdi(it) }.sorted() shouldBe
                        forventede.map { sammenlignbarVerdi(it) }.sorted()
                }
            }
        }

        val simulertBarnMedTillegg = simulert(DagpengenesStørrelse.barnSomGirTillegg)["verdi"]
        UUID.fromString(simulertBarnMedTillegg["søknadBarnId"].asString())
        simulertBarnMedTillegg["søknadBarnId"].asString() shouldBe
            simulert(DagpengenesStørrelse.barn)["id"].asString()
        simulertBarnMedTillegg["verdi"].isArray shouldBe true
        val forventetBarnMedTillegg =
            forventedeVerdier
                .single {
                    it["opplysningTypeId"].asString() ==
                        DagpengenesStørrelse.barnSomGirTillegg.id.uuid
                            .toString()
                }["perioder"]
                .values()
                .single()["verdi"]
        UUID.fromString(forventetBarnMedTillegg["søknadBarnId"].asString())
        forventetBarnMedTillegg["søknadBarnId"].asString() shouldBe
            behandling.opplysninger
                .finnOpplysning(DagpengenesStørrelse.barn)
                .id
                .toString()
    }

    @Test
    fun `simulering med manglende fakta svarer med mangler uten simulerte opplysninger`() {
        rapid.sendTestMessage(melding(simulering = true))

        rapid.inspektør.size shouldBe 1
        val svar = rapid.inspektør.message(0)
        svar["@event_name"].asString() shouldBe "migrering_manglende_opplysninger"
        (svar["manglendeOpplysninger"].size() > 0) shouldBe true
        svar.has("årsak") shouldBe false
        svar.has("melding") shouldBe false
        svar.has("simulerteOpplysninger") shouldBe false
        svar.has("rapport") shouldBe false
        verify(exactly = 0) { hendelseMottaker.behandle(any(), any(), any()) }
    }

    @ParameterizedTest
    @ValueSource(strings = ["migrering_startet", "migrering_opplysninger"])
    fun `manglende opplysningsfelt behandles som en tom liste`(eventNavn: String) {
        listOf(true, false).forEach { simulering ->
            rapid.reset()
            val felter =
                jsonMapper.readValue<Map<String, Any>>(melding(simulering = simulering)) +
                    ("@event_name" to eventNavn)
            rapid.sendTestMessage(jsonMapper.writeValueAsString(felter))
            rapid.inspektør.size shouldBe 1
            val forventedeMangler = rapid.inspektør.message(0)["manglendeOpplysninger"]
            (forventedeMangler.size() > 0) shouldBe true
            rapid.reset()

            rapid.sendTestMessage(jsonMapper.writeValueAsString(felter - "opplysninger"))

            rapid.inspektør.size shouldBe 1
            val svar = rapid.inspektør.message(0)
            svar["@event_name"].asString() shouldBe "migrering_manglende_opplysninger"
            svar["manglendeOpplysninger"] shouldBe forventedeMangler
            svar.has("simulerteOpplysninger") shouldBe false
            svar.has("årsak") shouldBe false
            verify(exactly = 0) { hendelseMottaker.behandle(any(), any(), any()) }
        }
    }

    @Test
    fun `simulering rekjører regler når plugin ber om det og beholder kjørte regler i rapporten`() {
        val event = lagFerdigFaktagrunnlag(LocalDate.of(1990, 1, 1)).event
        val plugin = mockk<ProsessPlugin>(relaxed = true)
        val kontekster = mutableListOf<Prosesskontekst>()
        val kreverRekjøringVedStart = mutableListOf<Boolean>()
        var runder = 0
        every { plugin.etterRegelkjøring(any()) } answers {
            val kontekst = firstArg<Prosesskontekst>()
            kontekster.add(kontekst)
            kreverRekjøringVedStart.add(kontekst.kreverRekjøring)
            if (runder++ == 0) kontekst.beOmRekjøring("TestPlugin")
        }
        event.forretningsprosess.registrer(plugin)
        val fakta = event.lagFaktagrunnlag()

        val rapport = event.forretningsprosess.simulerMigrering(fakta)

        rapport.erFerdig() shouldBe true
        rapport.kjørteRegler.isNotEmpty() shouldBe true
        verify(exactly = 2) { plugin.etterRegelkjøring(any()) }
        verify(exactly = 2) { plugin.regelkjøringFerdig(any()) }
        kontekster.size shouldBe 2
        kontekster.all { it === kontekster.first() } shouldBe true
        kreverRekjøringVedStart shouldBe listOf(false, false)
        fakta.har(KravPåDagpenger.harLøpendeRett) shouldBe true
    }

    @Test
    fun `simulering returnerer nye mangler etter rekjøring`() {
        val event = lagFerdigFaktagrunnlag(LocalDate.of(1990, 1, 1)).event
        val plugin = mockk<ProsessPlugin>(relaxed = true)
        val kontekster = mutableListOf<Prosesskontekst>()
        val kreverRekjøringVedStart = mutableListOf<Boolean>()
        var runder = 0
        every { plugin.etterRegelkjøring(any()) } answers {
            val kontekst = firstArg<Prosesskontekst>()
            kontekster.add(kontekst)
            kreverRekjøringVedStart.add(kontekst.kreverRekjøring)
            if (runder++ == 0) {
                kontekst.opplysninger.fjern(kontekst.opplysninger.finnOpplysning(Alderskrav.fødselsdato).id)
                kontekst.beOmRekjøring("TestPlugin")
            }
        }
        event.forretningsprosess.registrer(plugin)

        val rapport = event.forretningsprosess.simulerMigrering(event.lagFaktagrunnlag())

        rapport.erFerdig() shouldBe false
        (Alderskrav.fødselsdato in rapport.mangler) shouldBe true
        verify(exactly = 1) { plugin.regelkjøringFerdig(any()) }
        kontekster.size shouldBe 2
        kontekster.all { it === kontekster.first() } shouldBe true
        kreverRekjøringVedStart shouldBe listOf(false, false)
    }

    @Test
    fun `simulering avbryter når plugin alltid ber om rekjøring`() {
        val event = lagFerdigFaktagrunnlag(LocalDate.of(1990, 1, 1)).event
        val plugin = mockk<ProsessPlugin>(relaxed = true)
        val kontekster = mutableListOf<Prosesskontekst>()
        every { plugin.etterRegelkjøring(any()) } answers {
            val kontekst = firstArg<Prosesskontekst>()
            kontekster.add(kontekst)
            kontekst.beOmRekjøring("TestPlugin")
        }
        event.forretningsprosess.registrer(plugin)

        val exception =
            shouldThrow<RegelkjøringLoopException> {
                event.forretningsprosess.simulerMigrering(event.lagFaktagrunnlag())
            }

        verify(exactly = 11) { plugin.etterRegelkjøring(any()) }
        kontekster.size shouldBe 11
        kontekster.all { it === kontekster.first() } shouldBe true
        exception.message.orEmpty().contains("TestPlugin=11") shouldBe true
    }

    @Test
    fun `supplerer kun etterspurte fakta fra tom melding og oppretter behandling med innvilget dagpenger`() {
        val standardverdier =
            (
                standardfakta() +
                    listOf(
                        Tilleggsopplysning(Alderskrav.fødselsdato, LocalDate.of(1990, 1, 1)),
                        Tilleggsopplysning(RegistrertArbeidssøker.registrertArbeidssøker, true),
                    )
            ).associate { it.opplysningstype to it.verdi }
        val typerEtterUuid = opplysningstyper.associateBy { it.id.uuid.toString() }
        val sendteFakta = linkedMapOf<String, Map<String, Any?>>()
        val startetHendelse = slot<MigrerYtelseHendelse>()
        val dialog = Migreringsdialog()
        var feilrunder = 0
        val meldinger = mutableListOf<String>()

        for (runde in 0 until 30) {
            rapid.reset()
            val sendtMelding = melding(sendteFakta.values.toList())
            dialog.sendt(runde + 1, sendtMelding)
            meldinger.add(sendtMelding)
            rapid.sendTestMessage(sendtMelding)

            if (rapid.inspektør.size == 0) {
                verify(exactly = 1) { hendelseMottaker.behandle(capture(startetHendelse), any(), any()) }
                break
            }

            verify(exactly = 0) { hendelseMottaker.behandle(any(), any(), any()) }
            rapid.inspektør.size shouldBe 1
            val feilet = rapid.inspektør.message(0)
            meldinger.add(feilet.toString())
            dialog.mottatt(runde + 1, feilet)
            feilet["@event_name"].asString() shouldBe "migrering_manglende_opplysninger"
            feilet["opplysninger"].values().map { it["uuid"].asString() }.sorted() shouldBe sendteFakta.keys.sorted()
            feilet["opplysninger"] shouldBe jsonMapper.readTree(sendtMelding)["opplysninger"]
            val manglende = feilet["manglendeOpplysninger"].values().map { it["uuid"].asString() }
            manglende.contains(
                Søknadstidspunkt.søknadIdOpplysningstype.id.uuid
                    .toString(),
            ) shouldBe false
            manglende.contains(
                Søknadstidspunkt.søknadsdato.id.uuid
                    .toString(),
            ) shouldBe false
            manglende.isNotEmpty() shouldBe true
            manglende.none { it in sendteFakta } shouldBe true
            feilrunder++

            manglende.forEach { uuid ->
                val type = typerEtterUuid.getValue(uuid)
                val verdi = standardverdier[type] ?: syntetiskVerdi(type)
                sendteFakta[uuid] =
                    if (type in Migreringsprosess.kvoterViSkalMigrere) {
                        opplysning(type, jsonVerdi(verdi))
                    } else {
                        opplysning(type, jsonVerdi(verdi), "2026-01-05")
                    }
            }
        }

        startetHendelse.isCaptured shouldBe true
        (feilrunder > 1) shouldBe true
        startetHendelse.captured.eksternId shouldBe MigreringId(migreringId)
        val behandling =
            (startetHendelse.captured.behandling(null, TemporalCollection()) as StartHendelseResultat.Opprettet).behandling
        val opplysninger = behandling.opplysninger
        opplysninger.har(KravPåDagpenger.harLøpendeRett) shouldBe false
        UUID.fromString(opplysninger.finnOpplysning(Søknadstidspunkt.søknadIdOpplysningstype).verdi).version() shouldBe 4

        val prosess = startetHendelse.captured.forretningsprosess
        val rapport = prosess.regelkjøring(opplysninger).evaluer()
        rapport.erFerdig() shouldBe true
        rapport.mangler shouldBe emptyList()
        prosess.kjørRegelkjøringFerdig(Prosesskontekst(opplysninger))

        listOf(
            Alderskrav.kravTilAlder,
            Minsteinntekt.minsteinntekt,
            RegistrertArbeidssøker.oppyllerKravTilRegistrertArbeidssøker,
            ReellArbeidssøker.kravTilArbeidssøker,
            KravPåDagpenger.harLøpendeRett,
        ).forEach { opplysninger.finnOpplysning(it).verdi shouldBe true }
        opplysninger.finnOpplysning(Minsteinntekt.inntekt12).verdi shouldBe Beløp(600000)
        opplysninger.finnOpplysning(Søknadstidspunkt.prøvingsdato).verdi shouldBe LocalDate.of(2026, 1, 5)
        opplysninger.finnOpplysning(Søknadstidspunkt.tidligsteVurderingsdato).verdi shouldBe LocalDate.of(2026, 1, 5)
        opplysninger.finnOpplysning(SøknadInnsendtHendelse.fagsakIdOpplysningstype).verdi shouldBe 13699879
        RegelverkDagpenger.avgjørelse(opplysninger) shouldBe Avgjørelse.Innvilgelse
        val path =
            Paths
                .get("../docs")
                .toAbsolutePath()
                .normalize()
                .toString()
        Approvals.verify(
            dialog.markdown(RegelverkDagpenger.avgjørelse(opplysninger).toString()),
            markdownOptions(path, "migrering-meldingsdialog"),
        )
    }

    @Test
    fun `migrerte råfakta gir rett til dagpenger med tilstrekkelig inntekt alder og registrert arbeidssøker`() {
        val prøvingsdato = LocalDate.of(2026, 1, 5)
        val event = hendelse(migrerteRåfakta(prøvingsdato, migrertInntekt(YearMonth.of(2025, 11))))
        val opplysninger = event.lagFaktagrunnlag()
        val beregnedeVilkår =
            listOf(
                Alderskrav.kravTilAlder,
                Minsteinntekt.minsteinntekt,
                RegistrertArbeidssøker.oppyllerKravTilRegistrertArbeidssøker,
                ReellArbeidssøker.kravTilArbeidssøker,
                KravPåDagpenger.harLøpendeRett,
            )
        beregnedeVilkår.forEach { opplysninger.har(it) shouldBe false }

        val rapport = event.forretningsprosess.regelkjøring(opplysninger).evaluer()

        rapport.mangler.map { it.navn } shouldBe emptyList()
        rapport.erFerdig() shouldBe true
        rapport.manglerOpplysninger() shouldBe false
        event.forretningsprosess.kjørRegelkjøringFerdig(Prosesskontekst(opplysninger))

        opplysninger.finnOpplysning(Minsteinntekt.inntekt12).verdi shouldBe Beløp(600000)
        beregnedeVilkår.forEach { opplysninger.finnOpplysning(it).verdi shouldBe true }
    }

    @Test
    fun `samme migrerte inntekt gir ulik dagsats når prøvingsdatoen krysser en G-regulering`() {
        val migreringsdato = LocalDate.of(2026, 1, 5)
        val historiskPrøvingsdato = LocalDate.of(2025, 4, 30)
        val inntekt = migrertInntekt(YearMonth.of(2025, 3))
        val faktaperiode = Gyldighetsperiode(historiskPrøvingsdato)
        val prosessregister = Prosessregister().also { DagpengerRegistrering().registrerProsesser(it) }

        fun <T : Any> normaliserPeriode(opplysning: Tilleggsopplysning<T>): Tilleggsopplysning<T> =
            if (opplysning.opplysningstype in Migreringsprosess.kvoterViSkalMigrere) {
                opplysning
            } else {
                Tilleggsopplysning(opplysning.opplysningstype, opplysning.verdi, faktaperiode)
            }

        fun dagsats(prøvingsdato: LocalDate): Beløp {
            val fakta = migrerteRåfakta(prøvingsdato, inntekt).map { normaliserPeriode(it) }
            val event = hendelse(fakta, migreringsdato = migreringsdato)
            val opplysninger = event.lagFaktagrunnlag()
            val rehydrerteOpplysninger =
                Opplysninger.rehydrer(
                    opplysninger.id,
                    opplysninger.somListe().filterNot { it.opplysningstype == SøknadInnsendtHendelse.fagsakIdOpplysningstype },
                )
            val prosess = prosessregister.opprett(event.forretningsprosess.navn)
            val rapport = prosess.regelkjøring(rehydrerteOpplysninger).evaluer()
            withClue("Mangler på $prøvingsdato: ${rapport.mangler.map { it.navn }}") {
                rapport.erFerdig() shouldBe true
            }

            return rehydrerteOpplysninger.finnOpplysning(DagpengenesStørrelse.dagsatsEtterSamordningMedBarnetillegg, prøvingsdato).verdi
        }

        dagsats(migreringsdato) shouldBe Beløp(1517)
        dagsats(historiskPrøvingsdato) shouldBe Beløp(1445)
    }

    private fun migrertInntekt(sisteInntektsmåned: YearMonth): Inntekt =
        Inntekt(
            InntektV1(
                inntektsId = UUIDv7.ny().toString(),
                sisteAvsluttendeKalenderMåned = sisteInntektsmåned,
                inntektsListe =
                    (0L..11L).map { måned ->
                        KlassifisertInntektMåned(
                            årMåned = sisteInntektsmåned.minusMonths(måned),
                            klassifiserteInntekter =
                                listOf(
                                    KlassifisertInntekt(
                                        beløp = 50000.toBigDecimal(),
                                        inntektKlasse = InntektKlasse.ARBEIDSINNTEKT,
                                    ),
                                ),
                            harAvvik = false,
                        )
                    },
            ),
        )

    private fun migrerteRåfakta(
        prøvingsdato: LocalDate,
        inntekt: Inntekt,
    ): List<Tilleggsopplysning<*>> =
        listOf(
            Tilleggsopplysning(Alderskrav.fødselsdato, LocalDate.of(1990, 1, 1)),
            Tilleggsopplysning(Søknadstidspunkt.ønsketdato, LocalDate.of(2026, 1, 5)),
            Tilleggsopplysning(Søknadstidspunkt.prøvingsdato, prøvingsdato),
            Tilleggsopplysning(Minsteinntekt.inntektFraSkatt, inntekt),
            Tilleggsopplysning(RegistrertArbeidssøker.registrertArbeidssøker, true),
            Tilleggsopplysning(ReellArbeidssøker.kanJobbeDeltid, true),
            Tilleggsopplysning(ReellArbeidssøker.kanJobbeHvorSomHelst, true),
            Tilleggsopplysning(ReellArbeidssøker.erArbeidsfør, true),
            Tilleggsopplysning(ReellArbeidssøker.villigTilEthvertArbeid, true),
            Tilleggsopplysning(ReellArbeidssøker.ønsketArbeidstid, 37.5),
            Tilleggsopplysning(TapAvArbeidsinntektOgArbeidstid.beregnetArbeidstid, 37.5),
            Tilleggsopplysning(TapAvArbeidsinntektOgArbeidstid.beregningsregel6mnd, true),
            Tilleggsopplysning(TapAvArbeidsinntektOgArbeidstid.beregningsregel12mnd, false),
            Tilleggsopplysning(TapAvArbeidsinntektOgArbeidstid.beregningsregel36mnd, false),
            Tilleggsopplysning(Rettighetstype.skalPermitteringVurderes, false),
            Tilleggsopplysning(Rettighetstype.skalPermitteringFiskeforedlingVurderes, false),
            Tilleggsopplysning(Rettighetstype.ordinærArbeid, true),
            Tilleggsopplysning(Rettighetstype.lønnsgaranti, false),
            Tilleggsopplysning(Verneplikt.avtjentVerneplikt, false),
            Tilleggsopplysning(Opphold.bostedsland, true),
            Tilleggsopplysning(TapAvArbeidsinntektOgArbeidstid.kravPåLønn, false),
            Tilleggsopplysning(Utdanning.tarUtdanning, false),
            Tilleggsopplysning(Utestengning.utestengt, false),
            Tilleggsopplysning(Samordning.sykepenger, false),
            Tilleggsopplysning(Samordning.omsorgspenger, false),
            Tilleggsopplysning(Samordning.svangerskapspenger, false),
            Tilleggsopplysning(Samordning.foreldrepenger, false),
            Tilleggsopplysning(Samordning.opplæringspenger, false),
            Tilleggsopplysning(Samordning.pleiepenger, false),
            Tilleggsopplysning(Samordning.uføre, false),
            Tilleggsopplysning(SamordingUtenforFolketrygden.andreYtelser, false),
            Tilleggsopplysning(DagpengenesStørrelse.barn, BarnListe(barn = emptyList())),
            Tilleggsopplysning(Sanksjonsperiode.oppgirSelvforskyldtArbeidsløshet, false),
            Tilleggsopplysning(Rettighetstype.skalEtableringVurderes, false),
            Tilleggsopplysning(Rettighetstype.skalEksportVurderes, false),
            Tilleggsopplysning(Rettighetstype.skalReellArbeidssøkerVurderes, true),
            Tilleggsopplysning(Beregning.gjenståendeDager, 520, Gyldighetsperiode.kun(LocalDate.of(2026, 1, 4))),
            Tilleggsopplysning(Beregning.forbrukt, 0, Gyldighetsperiode.kun(LocalDate.of(2026, 1, 4))),
            Tilleggsopplysning(Beregning.gjenståendeEgenandel, Beløp(0), Gyldighetsperiode.kun(LocalDate.of(2026, 1, 4))),
            Tilleggsopplysning(Beregning.forbruktEgenandel, Beløp(0), Gyldighetsperiode.kun(LocalDate.of(2026, 1, 4))),
            Tilleggsopplysning(Egenandel.egenandel, Beløp(3000)),
            Tilleggsopplysning(Dagpengeperiode.antallStønadsuker, 104),
        )

    @Test
    fun `migrering etterspør sanksjonsuker når selvforskyldt arbeidsløshet er oppgitt`() {
        val faktagrunnlag =
            lagFerdigFaktagrunnlag(
                LocalDate.of(1990, 1, 1),
                listOf(Tilleggsopplysning(Sanksjonsperiode.oppgirSelvforskyldtArbeidsløshet, false)),
            )
        val opplysninger =
            faktagrunnlag.opplysninger
                .filterNot { (type, _) ->
                    type == Sanksjonsperiode.oppgirSelvforskyldtArbeidsløshet ||
                        type == Sanksjonsperiode.antallSanksjonsuker
                }.map { (type, verdi) -> opplysning(type, jsonVerdi(verdi)) } +
                opplysning(Sanksjonsperiode.oppgirSelvforskyldtArbeidsløshet, true)

        rapid.sendTestMessage(melding(opplysninger))

        rapid.inspektør.size shouldBe 1
        val svar = rapid.inspektør.message(0)
        svar["@event_name"].asString() shouldBe "migrering_manglende_opplysninger"
        svar["manglendeOpplysninger"].values().map { it["uuid"].asString() } shouldBe
            listOf(
                Sanksjonsperiode.antallSanksjonsuker.id.uuid
                    .toString(),
            )
        verify(exactly = 0) { hendelseMottaker.behandle(any(), any(), any()) }
    }

    @Test
    fun `migrering etterspør opplysninger betinget på både sann og usann verdi`() {
        val faktagrunnlag = lagFerdigFaktagrunnlag(LocalDate.of(1990, 1, 1))
        val opplysninger =
            faktagrunnlag.opplysninger
                .filterNot { (type, _) ->
                    type in
                        setOf(
                            Samordning.sykepenger,
                            Samordning.sykepengerDagsats,
                            ReellArbeidssøker.kanJobbeDeltid,
                            ReellArbeidssøker.godkjentDeltidssøker,
                        )
                }.map { (type, verdi) -> opplysning(type, jsonVerdi(verdi)) } +
                listOf(
                    opplysning(Samordning.sykepenger, true),
                    opplysning(ReellArbeidssøker.kanJobbeDeltid, false),
                )

        rapid.sendTestMessage(melding(opplysninger))

        rapid.inspektør.size shouldBe 1
        val svar = rapid.inspektør.message(0)
        svar["@event_name"].asString() shouldBe "migrering_manglende_opplysninger"
        svar["manglendeOpplysninger"].values().map { it["uuid"].asString() }.toSet() shouldBe
            setOf(
                Samordning.sykepengerDagsats.id.uuid
                    .toString(),
                ReellArbeidssøker.godkjentDeltidssøker.id.uuid
                    .toString(),
            )
        verify(exactly = 0) { hendelseMottaker.behandle(any(), any(), any()) }
    }

    @Test
    fun `avviser tilleggsopplysninger fra objektformatet`() {
        val type = DagpengenesStørrelse.antallBarn
        val packet =
            JsonMessage
                .newMessage(
                    "migrering_startet",
                    mapOf("opplysninger" to mapOf(type.behovId to 2)),
                ).apply { interestedIn("opplysninger") }
        shouldThrow<IllegalArgumentException> {
            packet["opplysninger"].tilleggsopplysninger(migreringTidspunkt, opplysningstyper)
        }.message shouldBe "opplysninger må være en liste"
    }

    @Test
    fun `saldoer uten periode gjelder dagen før migrering og brukes i første meldeperiode`() {
        val sendt =
            melding(
                listOf(
                    opplysning(Beregning.gjenståendeDager, 3) - "gyldigFraOgMed" - "gyldigTilOgMed",
                    opplysning(Beregning.forbrukt, 257) - "gyldigFraOgMed" - "gyldigTilOgMed",
                    opplysning(Beregning.gjenståendeEgenandel, 500) - "gyldigFraOgMed" - "gyldigTilOgMed",
                    opplysning(Beregning.forbruktEgenandel, 2500) - "gyldigFraOgMed" - "gyldigTilOgMed",
                    opplysning(Beregning.sisteForbruksdag, "2026-01-02") - "gyldigFraOgMed" - "gyldigTilOgMed",
                ),
            )
        val packet =
            JsonMessage.newMessage("migrering_startet", jsonMapper.readValue<Map<String, Any>>(sendt)).apply {
                interestedIn("opplysninger", "migreringTidspunkt", "migreringId", "ident", "sakId", "innvilgetTilOgMed", "initiertAv")
            }
        val opplysninger = MigrerYtelseMessage(packet, opplysningstyper).hendelse.lagFaktagrunnlag()
        val start = LocalDate.of(2026, 1, 5)
        val periode = Gyldighetsperiode(start, start.plusDays(13))
        listOf(
            Beregning.gjenståendeDager,
            Beregning.forbrukt,
            Beregning.gjenståendeEgenandel,
            Beregning.forbruktEgenandel,
            Beregning.sisteForbruksdag,
        ).forEach { type ->
            opplysninger.finnAlle(type).single().gyldighetsperiode shouldBe Gyldighetsperiode.kun(start.minusDays(1))
        }
        opplysninger.leggTil(Faktum(Dagpengeperiode.antallStønadsdager, 260, periode))
        opplysninger.leggTil(Faktum(Egenandel.egenandel, Beløp(3000), periode))
        opplysninger.leggTil(Faktum(KravPåDagpenger.harLøpendeRett, true, periode))
        opplysninger.leggTil(Faktum(Beregning.meldtITide, true, periode))
        opplysninger.leggTil(Faktum(Beregning.arbeidsdag, true, periode))
        opplysninger.leggTil(Faktum(Beregning.arbeidstimer, 0.0, periode))
        opplysninger.leggTil(Faktum(DagpengenesStørrelse.dagsatsEtterSamordningMedBarnetillegg, Beløp(1000), periode))
        opplysninger.leggTil(Faktum(Vanligarbeidstid.fastsattVanligArbeidstid, 37.5, periode))
        opplysninger.leggTil(Faktum(TapAvArbeidsinntektOgArbeidstid.kravTilArbeidstidsreduksjon, 50.0, periode))

        val resultat = BeregningsperiodeFabrikk(start, periode.tilOgMed, opplysninger, emptyList()).lagBeregningsperiode().resultat

        resultat.forbruksdager.size shouldBe 3
        resultat.forbruktEgenandel shouldBe Beløp(500)
        resultat.gjenståendeEgenandel shouldBe Beløp(0)
        resultat.utbetaling shouldBe Beløp(2500)
    }

    @Test
    fun `saldoer gjelder dagen før migrering uansett innsendt periode`() {
        val perioder =
            listOf(
                emptyMap(),
                mapOf("gyldigFraOgMed" to null, "gyldigTilOgMed" to null),
                mapOf("gyldigFraOgMed" to "2026-01-10"),
                mapOf("gyldigTilOgMed" to "2026-01-10"),
                mapOf("gyldigFraOgMed" to "2025-12-22", "gyldigTilOgMed" to "2026-01-04"),
                mapOf("gyldigFraOgMed" to "2026-01-10", "gyldigTilOgMed" to "2026-01-09"),
                mapOf("gyldigFraOgMed" to "ugyldig", "gyldigTilOgMed" to "ugyldig"),
            )
        Migreringsprosess.kvoterViSkalMigrere.forEach { type ->
            val verdi = if (type.datatype == Dato) "2026-01-02" else 40
            perioder.forEach { periode ->
                withClue("Opplysningstype ${type.id.uuid}, periode $periode") {
                    val node =
                        jsonMapper.valueToTree<JsonNode>(
                            listOf((opplysning(type, verdi) - "gyldigFraOgMed" - "gyldigTilOgMed") + periode),
                        )

                    val saldo = node.tilleggsopplysninger(migreringTidspunkt, opplysningstyper).single()

                    saldo.gyldighetsperiode shouldBe Gyldighetsperiode.kun(migreringTidspunkt.minusDays(1))
                }
            }
        }
    }

    @Test
    fun `godtar null kroner i forbrukt egenandel på saldodato`() {
        val node =
            jsonMapper.valueToTree<JsonNode>(
                listOf(
                    mapOf(
                        "uuid" to
                            Beregning.forbruktEgenandel.id.uuid
                                .toString(),
                        "verdi" to 0,
                    ),
                ),
            )

        val saldo = node.tilleggsopplysninger(migreringTidspunkt, opplysningstyper).single()

        saldo.verdi shouldBe Beløp(0)
        saldo.gyldighetsperiode shouldBe Gyldighetsperiode.kun(migreringTidspunkt.minusDays(1))
    }

    @Test
    fun `bevarer eksplisitt historisk periode for andre opplysninger enn saldoer`() {
        val sendt = melding(listOf(opplysning(DagpengenesStørrelse.antallBarn, 2, "2025-12-22", "2026-01-04")))
        val packet =
            JsonMessage.newMessage("migrering_startet", jsonMapper.readValue<Map<String, Any>>(sendt)).apply {
                interestedIn("opplysninger")
            }

        val oppgitt = packet["opplysninger"].tilleggsopplysninger(LocalDate.of(2026, 1, 5), opplysningstyper).single()

        oppgitt.gyldighetsperiode shouldBe Gyldighetsperiode(LocalDate.of(2025, 12, 22), LocalDate.of(2026, 1, 4))
    }

    @Test
    fun `publiserer migrering avbrutt når en opplysning har omvendt gyldighetsperiode`() {
        listOf(
            opplysning(Verneplikt.avtjentVerneplikt, false, "2026-01-06", "2026-01-05"),
            opplysning(DagpengenesStørrelse.antallBarn, 2, "2026-01-05", "2026-01-04"),
        ).forEach { opplysning ->
            rapid.reset()
            val sendtMelding = melding(listOf(opplysning))

            rapid.sendTestMessage(sendtMelding)

            rapid.inspektør.size shouldBe 1
            val svar = rapid.inspektør.message(0)
            svar["@event_name"].asString() shouldBe "migrering_avbrutt"
            svar["migreringId"].asString() shouldBe migreringId.toString()
            svar["sakId"].asInt() shouldBe 13699879
            svar["ident"] shouldBe jsonMapper.readTree(sendtMelding)["ident"]
            svar["årsak"]["kode"].asString() shouldBe "UGYLDIG_GYLDIGHETSPERIODE"
            svar["årsak"]["beskrivelse"].asString() shouldBe
                "Opplysningstype ${opplysning["uuid"]} har en fra-dato ${opplysning["gyldigFraOgMed"]} som er etter til-datoen ${opplysning["gyldigTilOgMed"]}."
            svar.has("melding") shouldBe false
            svar.has("opplysninger") shouldBe false
            svar.has("simulerteOpplysninger") shouldBe false
            verify(exactly = 0) { hendelseMottaker.behandle(any(), any(), any()) }

            rapid.sendTestMessage(svar.toString())
            rapid.inspektør.size shouldBe 1
            verify(exactly = 0) { hendelseMottaker.behandle(any(), any(), any()) }
        }
    }

    @Test
    fun `publiserer migrering avbrutt når opplysningen ikke kan opprettes`() {
        val mottak = MigrerYtelseMottak(TestRapid(), hendelseMottaker, opplysningstyper)
        val context = mockk<MessageContext>(relaxed = true)
        val publisertMelding = slot<String>()
        every { context.publish(capture(publisertMelding)) } returns Unit
        listOf(
            mapOf(
                "uuid" to
                    Verneplikt.avtjentVerneplikt.id.uuid
                        .toString(),
            ),
            mapOf(
                "uuid" to
                    Verneplikt.avtjentVerneplikt.id.uuid
                        .toString(),
                "verdi" to null,
            ),
            opplysning(DagpengenesStørrelse.antallBarn, "to"),
            opplysning(Egenandel.egenandel, "ikke et beløp"),
            opplysning(Verneplikt.avtjentVerneplikt, false, "2026-01-05", "+200000-01-01"),
        ).forEach { opplysning ->
            val packet =
                JsonMessage
                    .newMessage(
                        "migrering_startet",
                        mapOf(
                            "sakId" to 13699879,
                            "migreringId" to migreringId.toString(),
                            "ident" to "12345678910",
                            "migreringTidspunkt" to "2026-01-05",
                            "opplysninger" to listOf(opplysning),
                        ),
                    ).apply {
                        interestedIn("sakId", "migreringId", "ident", "migreringTidspunkt", "opplysninger", "initiertAv", "simulering")
                    }
            val innkommendeMelding = packet.toJson()

            mottak.onPacket(packet, context, mockk(relaxed = true), mockk(relaxed = true))

            packet.toJson() shouldBe innkommendeMelding
            val svar = jsonMapper.readTree(publisertMelding.captured)
            svar["@event_name"].asString() shouldBe "migrering_avbrutt"
            svar["migreringId"].asString() shouldBe migreringId.toString()
            svar["sakId"].asInt() shouldBe 13699879
            svar["ident"] shouldBe jsonMapper.readTree(innkommendeMelding)["ident"]
            svar["årsak"]["kode"].asString() shouldBe "UGYLDIG_TILLEGGSOPPLYSNING"
            svar["årsak"]["beskrivelse"].asString() shouldBe "Kunne ikke opprette tilleggsopplysning av type ${opplysning["uuid"]}."
            svar.has("melding") shouldBe false
            svar["@id"].isString shouldBe true
            svar["@opprettet"].isString shouldBe true
            svar.has("eventName") shouldBe false
            svar.has("id") shouldBe false
            svar.has("opprettet") shouldBe false
            svar["@id"] shouldNotBe jsonMapper.readTree(innkommendeMelding)["@id"]
            svar.has("opplysninger") shouldBe false
            svar.has("simulerteOpplysninger") shouldBe false
        }

        verify(exactly = 5) { context.publish(any<String>()) }
        verify(exactly = 0) { hendelseMottaker.behandle(any(), any(), any()) }
    }

    @Test
    fun `godtar gyldighetsperiode med samme fra- og tildato`() {
        val type = Verneplikt.avtjentVerneplikt
        val node = jsonMapper.valueToTree<JsonNode>(listOf(opplysning(type, false, "2026-01-05", "2026-01-05")))

        val lest = node.tilleggsopplysninger(migreringTidspunkt, opplysningstyper).single()

        lest.gyldighetsperiode shouldBe Gyldighetsperiode.kun(LocalDate.of(2026, 1, 5))
    }

    @Test
    fun `avviser saldo med ugyldig verdi`() {
        listOf(
            opplysning(Beregning.gjenståendeDager, -1),
            opplysning(Beregning.gjenståendeEgenandel, -500),
            opplysning(Beregning.forbruktEgenandel, -500),
            opplysning(Beregning.sisteForbruksdag, "2026-01-05"),
        ).forEach { saldo ->
            val packet =
                JsonMessage.newMessage("migrering_startet", mapOf("opplysninger" to listOf(saldo))).apply {
                    interestedIn("opplysninger")
                }

            shouldThrow<IllegalArgumentException> {
                packet["opplysninger"].tilleggsopplysninger(LocalDate.of(2026, 1, 5), opplysningstyper)
            }
        }
    }

    @Test
    fun `identifiserer innsendte opplysninger med UUID uavhengig av navn`() {
        val type = Verneplikt.avtjentVerneplikt
        val oppgitt = opplysning(type, false, "2026-01-05")
        listOf(oppgitt, oppgitt - "navn", oppgitt + ("navn" to "Et annet navn")).forEach { fakta ->
            val node = jsonMapper.valueToTree<JsonNode>(listOf(fakta))

            val lest = node.tilleggsopplysninger(migreringTidspunkt, opplysningstyper).single()

            lest.opplysningstype shouldBe type
            lest.verdi shouldBe false
            lest.gyldighetsperiode shouldBe Gyldighetsperiode(LocalDate.of(2026, 1, 5))
        }
    }

    @Test
    fun `krever opplysningsliste`() {
        listOf("""{"opplysninger":null}""", """{"opplysninger":"feil"}""").forEach { json ->
            shouldThrow<IllegalArgumentException> {
                jsonMapper.readTree(json).path("opplysninger").tilleggsopplysninger(migreringTidspunkt, opplysningstyper)
            }
        }
    }

    @Test
    fun `bruker migreringstidspunkt når gyldig fra og med mangler og bevarer sluttdato`() {
        val type = Verneplikt.avtjentVerneplikt
        val utenPeriode =
            jsonMapper.valueToTree<JsonNode>(
                listOf(
                    mapOf(
                        "uuid" to type.id.uuid.toString(),
                        "verdi" to false,
                    ),
                    opplysning(type, true, tilOgMed = "2026-06-30") - "gyldigFraOgMed",
                ),
            )

        val lest = utenPeriode.tilleggsopplysninger(migreringTidspunkt, opplysningstyper)

        lest.map { it.opplysningstype } shouldBe listOf(type, type)
        lest.map { it.verdi } shouldBe listOf(false, true)
        lest.map { it.gyldighetsperiode } shouldBe
            listOf(
                Gyldighetsperiode(migreringTidspunkt),
                Gyldighetsperiode(migreringTidspunkt, LocalDate.of(2026, 6, 30)),
            )
    }

    @Test
    fun `bruker prøvingsdato for enkeltverdier men bevarer flere perioder og saldodato`() {
        val prøvingsdato = migreringTidspunkt.minusMonths(1)
        val node =
            jsonMapper.valueToTree<JsonNode>(
                listOf(
                    opplysning(Alderskrav.fødselsdato, "1990-01-01", "2026-01-11", "2026-06-30"),
                    opplysning(Verneplikt.avtjentVerneplikt, false, "2024-01-01", "2024-12-31"),
                    opplysning(Verneplikt.avtjentVerneplikt, true, "2025-01-01"),
                    opplysning(Beregning.forbrukt, 2),
                    opplysning(Søknadstidspunkt.prøvingsdato, prøvingsdato.toString(), "2026-01-11"),
                ),
            )

        val lest =
            node
                .tilleggsopplysninger(migreringTidspunkt, opplysningstyper)
                .groupBy({ it.opplysningstype }, { it.gyldighetsperiode })

        lest.getValue(Alderskrav.fødselsdato) shouldBe listOf(Gyldighetsperiode(prøvingsdato, LocalDate.of(2026, 6, 30)))
        lest.getValue(Verneplikt.avtjentVerneplikt) shouldBe
            listOf(
                Gyldighetsperiode(LocalDate.of(2024, 1, 1), LocalDate.of(2024, 12, 31)),
                Gyldighetsperiode(LocalDate.of(2025, 1, 1)),
            )
        lest.getValue(Beregning.forbrukt) shouldBe listOf(Gyldighetsperiode.kun(migreringTidspunkt.minusDays(1)))
        lest.getValue(Søknadstidspunkt.prøvingsdato) shouldBe listOf(Gyldighetsperiode(prøvingsdato))
    }

    @Test
    fun `ber ikke om levert fødselsdato på nytt når avsender satte en senere fra dato`() {
        rapid.sendTestMessage(
            melding(
                listOf(
                    opplysning(Søknadstidspunkt.prøvingsdato, "2026-01-05"),
                    opplysning(Alderskrav.fødselsdato, "1990-01-01", "2026-01-07"),
                ),
                simulering = true,
            ),
        )

        rapid.inspektør.size shouldBe 1
        val svar = rapid.inspektør.message(0)
        svar["@event_name"].asString() shouldBe "migrering_manglende_opplysninger"
        val manglendeTyper = svar["manglendeOpplysninger"].values().map { it["uuid"].asString() }
        (
            Alderskrav.fødselsdato.id.uuid
                .toString() in manglendeTyper
        ) shouldBe false
    }

    @Test
    fun `leser påkrevd barneliste med fødselsdato og forsørgeransvar`() {
        val verdi =
            mapOf(
                "barn" to
                    listOf(
                        mapOf("fødselsdato" to "2020-03-01", "kvalifiserer" to true, "forsørgeransvar" to false),
                    ),
            )
        val node =
            jsonMapper.valueToTree<JsonNode>(
                listOf(opplysning(DagpengenesStørrelse.barn, verdi)),
            )

        val oppgitt = node.tilleggsopplysninger(migreringTidspunkt, opplysningstyper).single()

        oppgitt.opplysningstype shouldBe DagpengenesStørrelse.barn
        oppgitt.verdi shouldBe
            BarnListe(
                barn = listOf(Barn(fødselsdato = LocalDate.of(2020, 3, 1), kvalifiserer = true, forsørgeransvar = false)),
            )
    }

    @Test
    fun `leser inntekt med klassifisering beløp og gyldighetsperiode`() {
        val inntektsId = UUIDv7.ny().toString()
        val verdi =
            jsonMapper.readTree(
                """
                {
                  "inntektsId": "$inntektsId",
                  "sisteAvsluttendeKalenderMåned": "2025-11",
                  "inntektsListe": [{
                    "årMåned": "2025-10",
                    "klassifiserteInntekter": [{
                      "beløp": 50000.25,
                      "inntektKlasse": "ARBEIDSINNTEKT"
                    }],
                    "harAvvik": true
                  }]
                }
                """.trimIndent(),
            )
        val node =
            jsonMapper.valueToTree<JsonNode>(
                listOf(opplysning(Minsteinntekt.inntektFraSkatt, verdi, "2026-01-05")),
            )

        val oppgitt = node.tilleggsopplysninger(migreringTidspunkt, opplysningstyper).single()
        val inntekt = (oppgitt.verdi as Inntekt).verdi

        oppgitt.opplysningstype shouldBe Minsteinntekt.inntektFraSkatt
        oppgitt.gyldighetsperiode shouldBe Gyldighetsperiode(LocalDate.of(2026, 1, 5))
        inntekt.inntektsId shouldBe inntektsId
        inntekt.sisteAvsluttendeKalenderMåned shouldBe YearMonth.of(2025, 11)
        inntekt.manueltRedigert shouldBe false
        inntekt.inntektsListe shouldBe
            listOf(
                KlassifisertInntektMåned(
                    årMåned = YearMonth.of(2025, 10),
                    klassifiserteInntekter = listOf(KlassifisertInntekt("50000.25".toBigDecimal(), InntektKlasse.ARBEIDSINNTEKT)),
                    harAvvik = true,
                ),
            )
        val redigert = (verdi as tools.jackson.databind.node.ObjectNode).put("manueltRedigert", true)
        val redigertNode = jsonMapper.valueToTree<JsonNode>(listOf(opplysning(Minsteinntekt.inntektFraSkatt, redigert)))
        (redigertNode.tilleggsopplysninger(migreringTidspunkt, opplysningstyper).single().verdi as Inntekt).verdi.manueltRedigert shouldBe
            true
    }

    @Test
    fun `avviser opplysning med ugyldig datatype`() {
        val type = DagpengenesStørrelse.antallBarn
        val packet =
            JsonMessage
                .newMessage(
                    "migrering_startet",
                    mapOf("opplysninger" to listOf(opplysning(type, "to"))),
                ).apply { interestedIn("opplysninger") }

        shouldThrow<IllegalArgumentException> {
            packet["opplysninger"].tilleggsopplysninger(migreringTidspunkt, opplysningstyper)
        }
    }

    @Test
    fun `avviser opplysningsliste med ukjent UUID`() {
        val packet =
            JsonMessage
                .newMessage(
                    "migrering_startet",
                    mapOf(
                        "opplysninger" to
                            listOf(
                                mapOf(
                                    "uuid" to UUIDv7.ny().toString(),
                                    "verdi" to true,
                                    "gyldigFraOgMed" to "2024-01-01",
                                ),
                            ),
                    ),
                ).apply { interestedIn("opplysninger") }

        shouldThrow<IllegalArgumentException> {
            packet["opplysninger"].tilleggsopplysninger(migreringTidspunkt, opplysningstyper)
        }
    }

    private fun hendelse(
        tilleggsopplysninger: List<Tilleggsopplysning<*>> = emptyList(),
        migreringsdato: LocalDate = LocalDate.of(2026, 1, 5),
        innvilgetTilOgMed: LocalDate? = null,
    ) = MigrerYtelseHendelse(
        meldingsreferanseId = UUIDv7.ny(),
        ident = "12345678910",
        eksternId = MigreringId(migreringId),
        opprettet = LocalDateTime.now(),
        ytelse = MigrertYtelse(migreringsdato, innvilgetTilOgMed, 13699879),
        tilleggsopplysninger = tilleggsopplysninger,
    )

    private fun lagFerdigFaktagrunnlag(
        fødselsdato: LocalDate,
        overstyringer: List<Tilleggsopplysning<*>> = emptyList(),
    ): FerdigFaktagrunnlag {
        val opplysninger = linkedMapOf<Opplysningstype<*>, Any>(Alderskrav.fødselsdato to fødselsdato)

        (standardfakta() + overstyringer).forEach { opplysning ->
            opplysninger[opplysning.opplysningstype] = opplysning.verdi
        }

        repeat(30) {
            val event =
                hendelse(
                    opplysninger.map { (type, verdi) -> lagTilleggsopplysning(type, verdi) },
                )
            val faktagrunnlag = event.lagFaktagrunnlag()
            val rapport = event.forretningsprosess.regelkjøring(faktagrunnlag).evaluer()
            if (rapport.erFerdig()) {
                return FerdigFaktagrunnlag(event, opplysninger.toList(), faktagrunnlag, rapport)
            }

            val nyeMangler = rapport.mangler.filterNot { it in opplysninger }
            check(nyeMangler.isNotEmpty()) {
                "Regelkjøringen ber fortsatt om opplysninger som allerede er sendt: ${rapport.mangler.map { it.navn }}"
            }
            nyeMangler.forEach { type -> opplysninger[type] = syntetiskVerdi(type) }
        }

        error("Fant ikke et komplett faktagrunnlag etter 30 produksjonskjøringer")
    }

    private fun standardfakta(): List<Tilleggsopplysning<*>> =
        listOf(
            Tilleggsopplysning(Søknadstidspunkt.prøvingsdato, LocalDate.of(2026, 1, 5)),
            Tilleggsopplysning(Søknadstidspunkt.ønsketdato, LocalDate.of(2026, 1, 5)),
            Tilleggsopplysning(Opphold.bostedsland, true),
            Tilleggsopplysning(ReellArbeidssøker.kanJobbeDeltid, true),
            Tilleggsopplysning(ReellArbeidssøker.kanJobbeHvorSomHelst, true),
            Tilleggsopplysning(ReellArbeidssøker.erArbeidsfør, true),
            Tilleggsopplysning(ReellArbeidssøker.villigTilEthvertArbeid, true),
            Tilleggsopplysning(ReellArbeidssøker.ønsketArbeidstid, 37.5),
            Tilleggsopplysning(TapAvArbeidsinntektOgArbeidstid.beregnetArbeidstid, 37.5),
            Tilleggsopplysning(TapAvArbeidsinntektOgArbeidstid.beregningsregel6mnd, true),
            Tilleggsopplysning(TapAvArbeidsinntektOgArbeidstid.beregningsregel12mnd, false),
            Tilleggsopplysning(TapAvArbeidsinntektOgArbeidstid.beregningsregel36mnd, false),
            Tilleggsopplysning(Utdanning.tarUtdanning, false),
            Tilleggsopplysning(Verneplikt.avtjentVerneplikt, false),
            Tilleggsopplysning(Rettighetstype.ordinærArbeid, true),
            Tilleggsopplysning(Rettighetstype.skalReellArbeidssøkerVurderes, true),
            Tilleggsopplysning(Rettighetstype.skalPermitteringVurderes, false),
            Tilleggsopplysning(Rettighetstype.skalPermitteringFiskeforedlingVurderes, false),
            Tilleggsopplysning(Rettighetstype.skalVernepliktVurderes, false),
            Tilleggsopplysning(Rettighetstype.skalEksportVurderes, false),
            Tilleggsopplysning(Rettighetstype.skalEtableringVurderes, false),
            Tilleggsopplysning(Rettighetstype.lønnsgaranti, false),
            Tilleggsopplysning(Beregning.gjenståendeDager, 520),
            Tilleggsopplysning(Beregning.forbrukt, 0),
            Tilleggsopplysning(Beregning.gjenståendeEgenandel, Beløp(0)),
            Tilleggsopplysning(Beregning.forbruktEgenandel, Beløp(0)),
            Tilleggsopplysning(Egenandel.egenandel, Beløp(3000)),
            Tilleggsopplysning(Dagpengeperiode.antallStønadsuker, 104),
        )

    @Suppress("UNCHECKED_CAST")
    private fun lagTilleggsopplysning(
        type: Opplysningstype<*>,
        verdi: Any,
    ): Tilleggsopplysning<*> =
        Tilleggsopplysning(
            type as Opplysningstype<Any>,
            verdi,
            if (type in Migreringsprosess.kvoterViSkalMigrere) Gyldighetsperiode.kun(LocalDate.of(2026, 1, 4)) else null,
        )

    private fun syntetiskVerdi(type: Opplysningstype<*>): Any =
        when (type.datatype) {
            Boolsk -> {
                false
            }

            Dato -> {
                LocalDate.of(2024, 1, 1)
            }

            Desimaltall -> {
                1.0
            }

            Heltall -> {
                1
            }

            Penger -> {
                Beløp(100000)
            }

            Tekst -> {
                "Norge"
            }

            InntektDataType -> {
                Inntekt(
                    InntektV1(
                        inntektsId = UUIDv7.ny().toString(),
                        sisteAvsluttendeKalenderMåned = YearMonth.of(2025, 11),
                        inntektsListe =
                            (0L..11L).map { måned ->
                                KlassifisertInntektMåned(
                                    årMåned = YearMonth.of(2025, 11).minusMonths(måned),
                                    klassifiserteInntekter =
                                        listOf(
                                            KlassifisertInntekt(
                                                beløp = 50000.toBigDecimal(),
                                                inntektKlasse = InntektKlasse.ARBEIDSINNTEKT,
                                            ),
                                        ),
                                    harAvvik = false,
                                )
                            },
                    ),
                )
            }

            BarnDatatype -> {
                BarnListe(barn = emptyList())
            }

            else -> {
                error("Kan ikke lage migreringsfaktum for ${type.navn} (${type.datatype})")
            }
        }

    private fun jsonVerdi(verdi: Any): Any =
        when (verdi) {
            is Beløp -> {
                verdi.verdien
            }

            is LocalDate -> {
                verdi.toString()
            }

            is BarnListe -> {
                mapOf("barn" to verdi.barn)
            }

            is Inntekt -> {
                mapOf(
                    "inntektsId" to verdi.verdi.inntektsId,
                    "sisteAvsluttendeKalenderMåned" to verdi.verdi.sisteAvsluttendeKalenderMåned.toString(),
                    "manueltRedigert" to verdi.verdi.manueltRedigert,
                    "inntektsListe" to
                        verdi.verdi.inntektsListe.map { måned ->
                            mapOf(
                                "årMåned" to måned.årMåned.toString(),
                                "harAvvik" to måned.harAvvik,
                                "klassifiserteInntekter" to
                                    måned.klassifiserteInntekter.map { inntekt ->
                                        mapOf("beløp" to inntekt.beløp, "inntektKlasse" to inntekt.inntektKlasse.name)
                                    },
                            )
                        },
                )
            }

            else -> {
                verdi
            }
        }

    private data class FerdigFaktagrunnlag(
        val event: MigrerYtelseHendelse,
        val opplysninger: List<Pair<Opplysningstype<*>, Any>>,
        val forhåndskjøring: Opplysninger,
        val rapport: Regelkjøringsrapport,
    )

    private fun melding(
        opplysninger: List<Map<String, Any?>> = emptyList(),
        sakId: Int = 13699879,
        migreringTidspunkt: String = "2026-01-05",
        simulering: Boolean? = null,
    ) = jsonMapper.writeValueAsString(
        mapOf(
            "@event_name" to "migrering_startet",
            "sakId" to sakId,
            "migreringId" to migreringId.toString(),
            "ident" to "12345678910",
            "migreringTidspunkt" to migreringTidspunkt,
            "opplysninger" to opplysninger,
        ) + (simulering?.let { mapOf("simulering" to it) } ?: emptyMap()),
    )

    private fun opplysning(
        type: Opplysningstype<*>,
        verdi: Any,
        fraOgMed: String? = null,
        tilOgMed: String? = null,
    ): Map<String, Any?> =
        buildMap {
            put("uuid", type.id.uuid.toString())
            put("navn", type.navn)
            put("verdi", verdi)
            val erSaldo = type in Migreringsprosess.kvoterViSkalMigrere
            put("gyldigFraOgMed", fraOgMed ?: if (erSaldo) "2026-01-04" else "2024-01-01")
            (tilOgMed ?: if (erSaldo) "2026-01-04" else null)?.let { put("gyldigTilOgMed", it) }
        }

    private val ugyldigDatoJson =
        """
        {
          "@event_name": "migrering_startet",
          "sakId": 13820850,
          "migreringTidspunkt": "2026-11-16",
          "simulering": true,
          "initiertAv": "Z990798",
          "ident": "26418531931",
          "migreringId": "01a1e519-fb15-7646-a77c-13895fcc8f9d",
          "opplysninger": [
            {
              "navn": "Fødselsdato",
              "verdi": "1985-01-26",
              "gyldigFraOgMed": "2026-09-01",
              "uuid": "0194881f-940b-76ff-acf5-ba7bcb367233"
            },
            {
              "navn": "Antall dager som er forbrukt",
              "verdi": 123,
              "gyldigFraOgMed": "2026-11-16",
              "uuid": "01992934-66e4-7606-bdd3-c6c9dd420ffd"
            },
            {
              "navn": "Antall dager som gjenstår",
              "verdi": 321,
              "gyldigFraOgMed": "2026-11-09",
              "uuid": "01992956-e349-76b1-8f68-c9d481df3a32"
            },
            {
              "navn": "Gjenstående egenandel",
              "verdi": 0,
              "gyldigFraOgMed": "2026-11-09",
              "uuid": "01997b70-a12c-7622-bff8-82a20687e640"
            }
          ],
          "@id": "b98f02e9-9ceb-46d8-8f6a-fe49e5b4a3af",
          "@opprettet": "2026-11-16T17:04:08.179578023"
        }
        """.trimIndent()
}
