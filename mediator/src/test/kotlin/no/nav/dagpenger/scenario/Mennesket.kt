package no.nav.dagpenger.scenario

import com.github.navikt.tbd_libs.rapids_and_rivers.JsonMessage
import com.github.navikt.tbd_libs.rapids_and_rivers.test_support.TestRapid
import no.nav.dagpenger.api.behandling.models.BehandlingsresultatDTO
import no.nav.dagpenger.inntekt.v1.Inntekt
import no.nav.dagpenger.inntekt.v1.InntektKlasse
import no.nav.dagpenger.inntekt.v1.KlassifisertInntekt
import no.nav.dagpenger.inntekt.v1.KlassifisertInntektMåned
import no.nav.dagpenger.mediator.asUUID
import no.nav.dagpenger.mediator.objectMapper
import no.nav.dagpenger.mediator.repository.PersonRepository
import no.nav.dagpenger.mediator.tilJsonNode
import no.nav.dagpenger.modell.Ident.Companion.tilPersonIdentfikator
import no.nav.dagpenger.opplysning.verdier.Periode
import no.nav.dagpenger.regel.Behov
import no.nav.dagpenger.regel.Behov.BostedslandErNorge
import no.nav.dagpenger.regel.hendelse.SøknadInnsendtHendelse.Companion.fagsakIdOpplysningstype
import no.nav.dagpenger.scenario.Meldingskatalog.MeldekortKilde
import no.nav.dagpenger.uuid.UUIDv7
import tools.jackson.databind.JsonNode
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.util.UUID
import kotlin.random.Random
import no.nav.dagpenger.ferietillegg.Behov as FerietilleggBehov

internal fun Collection<Periode>.somArbeidssøkerbehov(fraOgMed: LocalDate): List<Map<String, Any>> {
    val registrertePerioder = sortedBy { it.fraOgMed }
    val utgangspunkt = Periode(fraOgMed, LocalDate.MAX)
    val hullperioder =
        registrertePerioder.fold(listOf(utgangspunkt)) { hull, registrert ->
            hull.flatMap { it.minus(registrert) }
        }
    val perioder =
        (
            hullperioder.map { false to it } +
                registrertePerioder.filter { it.tilOgMed >= fraOgMed }.map { true to it }
        ).sortedWith(compareBy({ it.second.fraOgMed }, { it.second.tilOgMed }))

    return perioder.map { (registrert, periode) ->
        mapOf(
            "verdi" to registrert,
            "gyldigFraOgMed" to periode.fraOgMed,
            "gyldigTilOgMed" to periode.tilOgMed,
        )
    }
}

private fun Periode.minus(annen: Periode): List<Periode> =
    when {
        maxOf(annen.fraOgMed, fraOgMed) > minOf(annen.tilOgMed, tilOgMed) -> {
            listOf(this)
        }

        annen.fraOgMed > fraOgMed && annen.tilOgMed < tilOgMed -> {
            listOf(
                Periode(fraOgMed, annen.fraOgMed.minusDays(1)),
                Periode(annen.tilOgMed.plusDays(1), tilOgMed),
            )
        }

        annen.fraOgMed > fraOgMed && annen.tilOgMed >= tilOgMed -> {
            listOf(Periode(fraOgMed, annen.fraOgMed.minusDays(1)))
        }

        annen.fraOgMed <= fraOgMed && annen.tilOgMed < tilOgMed -> {
            listOf(Periode(annen.tilOgMed.plusDays(1), tilOgMed))
        }

        else -> {
            emptyList()
        }
    }

internal class Mennesket(
    private val rapid: TestRapid,
    private val scenario: SimulertDagpengerSystem.ScenarioOptions,
    private val personRepository: PersonRepository,
) {
    val ident = scenario.ident

    // Kan endres i løpet av en test for å simulere at inntektsregisteret oppdateres mellom søknadstidspunkt og
    // en senere revurdering/gjenopptak, slik at et nytt Inntekt-behov løses med en oppdatert verdi.
    var inntektSiste12Mnd = scenario.inntektSiste12Mnd
    var antallDagerForbrukt: Int = 100

    private val søknader = mutableListOf<UUID>()
    private val fagsak = mutableListOf<Int>()
    private val fødselsdato: LocalDate = scenario.fødselsdato
    private lateinit var søknadsdato: LocalDate
    private val ønsketdatoPerSøknad = mutableMapOf<UUID, LocalDate>()
    private lateinit var meldesyklus: Meldesyklus
    private val kanJobbeDeltid = scenario.kanJobbeDeltid
    val arbeidsøkerRegisterPerioder = mutableSetOf<Periode>()

    val sisteSøknadId get() = søknader.lastOrNull()
    val sisteSøknadsdato get() = søknadsdato

    fun søkDagpenger(
        dato: LocalDate = LocalDate.now(),
        ønskerFraDato: LocalDate = dato,
        søknadId: UUID = søknader.ny(),
    ): UUID {
        this.søknadsdato = dato
        ønsketdatoPerSøknad[søknadId] = ønskerFraDato
        this.meldesyklus = Meldesyklus(søknadsdato)
        arbeidsøkerRegisterPerioder.add(Periode(dato, LocalDate.MAX))

        rapid.sendTestMessage(
            Meldingskatalog.søknadInnsendt(
                ident = ident,
                innsendt = søknadsdato.atStartOfDay(),
                fagsakId = fagsak.ny(),
                søknadId = søknadId,
            ),
            ident,
        )
        return søknadId
    }

    fun søkGjenopptak(
        dato: LocalDate = LocalDate.now(),
        ønskerFraDato: LocalDate = dato,
    ): UUID {
        this.søknadsdato = dato
        arbeidsøkerRegisterPerioder.add(Periode(dato, LocalDate.MAX))
        val nySøknadId = søknader.ny()
        ønsketdatoPerSøknad[nySøknadId] = ønskerFraDato
        rapid.sendTestMessage(
            Meldingskatalog.søknadInnsendt(
                ident = ident,
                innsendt = søknadsdato.atStartOfDay(),
                fagsakId = 0,
                søknadId = nySøknadId,
            ),
            ident,
        )
        return nySøknadId
    }

    fun fåAnnenYtelse(
        fraOgMed: LocalDate = LocalDate.now(),
        tema: String = "SYK",
    ) {
        rapid.sendTestMessage(
            Meldingskatalog.fåAnnenYtelse(
                ident = ident,
                fraOgMed = fraOgMed.atTime(13, 27),
                tema = tema,
            ),
            ident,
        )
    }

    fun løsningFor(behov: Map<String, JsonNode>): Map<String, Any> {
        val behovsløsning =
            behov.keys.associateWith { behovNavn ->
                val løser = løsninger[behovNavn] ?: error("Fant ikke løsning for behov $behovNavn")
                val behovsMelding = behov[behovNavn] ?: error("Fant ikke melding for behov $behovNavn")
                løser.løs(behovsMelding)
            }

        return behovsløsning
    }

    val behandlingId: UUID
        get() {
            for (offset in rapid.inspektør.size - 1 downTo 0) {
                val message = rapid.inspektør.message(offset)
                if (message["@event_name"].asString() == "behandling_opprettet") {
                    return message["behandlingId"].asUUID()
                }
            }
            throw NoSuchElementException("Fant ingen behandling_opprettet-melding")
        }

    val behandling get() = behandling(behandlingId)

    fun behandling(behandlingId: UUID): BehandlingsresultatDTO {
        for (offset in rapid.inspektør.size - 1 downTo 0) {
            val message = rapid.inspektør.message(offset)
            if ((message.erBehandlingsResultatforslag() || message.erBehandlingsResultat()) &&
                message["behandlingId"].asUUID() == behandlingId
            ) {
                return objectMapper.convertValue(message, BehandlingsresultatDTO::class.java)
            }
        }
        throw NoSuchElementException("Fant ingen behandling med UUID=$behandlingId")
    }

    private fun JsonNode.erBehandlingsResultatforslag() = this["@event_name"].asString() == "forslag_til_behandlingsresultat"

    private fun JsonNode.erBehandlingsResultat() = this["@event_name"].asString() == "behandlingsresultat"

    @Deprecated(
        "Denne fases ut til fordel for omgjøring",
        ReplaceWith("saksbehandler.omgjørBehandling(fraDato)"),
    )
    fun opprettBehandling(fraDato: LocalDate) {
        rapid.sendTestMessage(
            JsonMessage
                .newMessage(
                    "opprett_behandling",
                    mapOf("ident" to ident, "prøvingsdato" to fraDato),
                ).toJson(),
        )
    }

    fun startMigrering(
        fagsakId: String,
        fraDato: LocalDate,
    ) {
        this.meldesyklus = Meldesyklus(fraDato)
        rapid.sendTestMessage(
            JsonMessage
                .newMessage(
                    "migrer_ytelse",
                    mapOf(
                        "ident" to ident,
                        "migreringTidspunkt" to fraDato,
                        "innvilgedeStønadsuker" to 104,
                        "gjenståendeStønadsdager" to 520,
                        "dagsats" to "800",
                        "antallBarn" to 0,
                        "vanligArbeidstidPerUke" to 37.5,
                        "grunnlag" to "517349",
                        "opplysninger" to mapOf(fagsakIdOpplysningstype.behovId to fagsakId.toInt()),
                    ),
                ).toJson(),
        )
    }

    fun sendInnMeldekort(
        nummer: Int,
        korrigeringAv: UUID? = null,
        korrigertAv: MeldekortKilde = MeldekortKilde(MeldekortKilde.Rolle.Søker, ident),
        timer: List<Int> = emptyList(),
        meldtITide: Boolean = true,
        offset: Long = 0,
    ): UUID = sendInnMeldekort(meldesyklus.periode(nummer, offset), korrigeringAv, korrigertAv, timer, meldtITide)

    @JvmName("sendInnMeldekortMedAktiviteter")
    fun sendInnMeldekort(
        nummer: Int,
        korrigeringAv: UUID? = null,
        korrigertAv: MeldekortKilde = MeldekortKilde(MeldekortKilde.Rolle.Søker, ident),
        aktiviteter: List<MeldekortAktivitet>,
        meldtITide: Boolean = true,
        offset: Long = 0,
    ): UUID = sendInnMeldekort(meldesyklus.periode(nummer, offset), korrigeringAv, korrigertAv, aktiviteter, meldtITide)

    fun fastsattMeldedato(nummer: Int) = meldesyklus.periode(nummer).fraOgMed

    fun sendInnMeldekort(
        periode: Periode,
        korrigeringAv: UUID? = null,
        korrigertAv: MeldekortKilde = MeldekortKilde(MeldekortKilde.Rolle.Søker, ident),
        timer: List<Int> = emptyList(),
        meldtITide: Boolean = true,
    ): UUID {
        val meldekortId = UUIDv7.ny()
        val message = Meldingskatalog.meldekortInnsendt(ident, meldekortId, periode, korrigeringAv, korrigertAv, timer, meldtITide)
        rapid.sendTestMessage(message)
        return meldekortId
    }

    @JvmName("sendInnMeldekortMedAktiviteter")
    fun sendInnMeldekort(
        periode: Periode,
        korrigeringAv: UUID? = null,
        korrigertAv: MeldekortKilde = MeldekortKilde(MeldekortKilde.Rolle.Søker, ident),
        aktiviteter: List<MeldekortAktivitet>,
        meldtITide: Boolean = true,
    ): UUID {
        val meldekortId = UUIDv7.ny()
        val message =
            Meldingskatalog.meldekortInnsendt(
                ident,
                meldekortId,
                periode,
                korrigeringAv,
                korrigertAv,
                aktiviteter,
                meldtITide = meldtITide,
            )
        rapid.sendTestMessage(message)
        return meldekortId
    }

    fun avsluttArbeidssøkerperiode(
        fastsattMeldingsdag: LocalDate,
        avsluttetTidspunkt: LocalDateTime = LocalDateTime.now(),
        fristBrutt: Boolean = false,
        manueltAvregistrert: Boolean = false,
    ) {
        val avsluttetDato = avsluttetTidspunkt.toLocalDate()
        arbeidsøkerRegisterPerioder
            .filter { avsluttetDato in it }
            .maxByOrNull { it.fraOgMed }
            ?.let { periode ->
                arbeidsøkerRegisterPerioder.remove(periode)
                arbeidsøkerRegisterPerioder.add(Periode(periode.fraOgMed, avsluttetDato))
            }
        val message =
            Meldingskatalog.avsluttArbeidssøkerperiode(
                ident = ident,
                fastsattMeldingsdag,
                avsluttetTidspunkt,
                fristBrutt,
                manueltAvregistrert,
            )

        rapid.sendTestMessage(message)
    }

    val avklaringer: List<Avklaring>
        get() {
            val liste = mutableListOf<Avklaring>()
            for (offset in rapid.inspektør.size - 1 downTo 0) {
                val message = rapid.inspektør.message(offset)
                if (message["@event_name"].asString() == "NyAvklaring") {
                    liste.add(Avklaring(message["avklaringId"].asUUID(), message["kode"].asString(), message["behandlingId"].asUUID()))
                }
            }
            return liste.toList()
        }

    val rettighetstatus get() = personRepository.rettighetstatusFor(ident.tilPersonIdentfikator())

    internal data class Avklaring(
        val id: UUID,
        val kode: String,
        val behandlingId: UUID,
    )

    private val løsninger: Map<String, Behovsløsning>
        get() =
            mapOf(
                "Fødselsdato" to Behovsløsning.Statisk(fødselsdato),
                Behov.Søknadsdato to Behovsløsning.Statisk(søknadsdato),
                Behov.ØnskerDagpengerFraDato to
                    Behovsløsning.FraBehov { melding ->
                        val søknadId = melding[Behov.ØnskerDagpengerFraDato]["søknadId"].asUUID()
                        ønsketdatoPerSøknad.getValue(søknadId)
                    },
                Behov.ØnsketArbeidstid to Behovsløsning.Statisk(40.0),
                // Inntekt
                Behov.Inntekt to Behovsløsning.Statisk(mapOf("verdi" to inntektV1.tilJsonNode())),
                // Reell arbeidssøker
                Behov.KanJobbeDeltid to Behovsløsning.Statisk(kanJobbeDeltid),
                Behov.KanJobbeHvorSomHelst to Behovsløsning.Statisk(true),
                Behov.HelseTilAlleTyperJobb to Behovsløsning.Statisk(true),
                Behov.VilligTilÅBytteYrke to Behovsløsning.Statisk(true),
                // Simulerer dp-oppslag-arbeidssoker
                Behov.RegistrertSomArbeidssøker to
                    Behovsløsning.FraBehov { melding ->
                        val prøvingsdato = LocalDate.parse(melding[Behov.RegistrertSomArbeidssøker][Behov.InnhentFraOgMed].asString())
                        byggArbeidssøkerperiodeListe(prøvingsdato)
                    },
                // Rettighetstype
                Behov.Ordinær to Behovsløsning.Statisk(scenario.ordinær),
                Behov.Permittert to Behovsløsning.Statisk(scenario.permittering),
                Behov.Lønnsgaranti to Behovsløsning.Statisk(false),
                Behov.PermittertFiskeforedling to Behovsløsning.Statisk(scenario.permittertfraFiskeforedling),
                // Verneplikt
                Behov.Verneplikt to Behovsløsning.Statisk(scenario.verneplikt),
                BostedslandErNorge to Behovsløsning.Statisk(true),
                Behov.TarUtdanningEllerOpplæring to Behovsløsning.Statisk(scenario.oppgirUtdanning),
                Behov.BarnetilleggV2 to
                    Behovsløsning.Statisk(
                        mapOf(
                            "verdi" to
                                mapOf(
                                    "søknadbarnId" to UUIDv7.ny(),
                                    "barn" to scenario.barn,
                                ),
                        ),
                    ),
                "Beregnet vanlig arbeidstid per uke før tap" to Behovsløsning.Statisk(40),
                Behov.Sykepenger to Behovsløsning.Statisk(scenario.sykepenger),
                Behov.Omsorgspenger to Behovsløsning.Statisk(false),
                Behov.Svangerskapspenger to Behovsløsning.Statisk(false),
                Behov.Foreldrepenger to Behovsløsning.Statisk(false),
                Behov.Opplæringspenger to Behovsløsning.Statisk(false),
                Behov.Pleiepenger to Behovsløsning.Statisk(false),
                Behov.OppgittAndreYtelserUtenforNav to Behovsløsning.Statisk(false),
                Behov.AndreØkonomiskeYtelser to Behovsløsning.Statisk(false),
                Behov.Uføre to Behovsløsning.Statisk(false),
                Behov.ErUtestengt to Behovsløsning.Statisk(false),
                FerietilleggBehov.AntallDagerForbrukt to
                    Behovsløsning.Statisk(
                        mapOf(
                            "verdi" to antallDagerForbrukt,
                            "gyldigFraOgMed" to LocalDate.of(søknadsdato.year, 1, 1),
                        ),
                    ),
                FerietilleggBehov.OpptjeningsBeløp to
                    Behovsløsning.Statisk(
                        mapOf(
                            "verdi" to inntektSiste12Mnd,
                            "gyldigFraOgMed" to LocalDate.of(søknadsdato.year, 1, 1),
                        ),
                    ),
                Behov.Sanksjon to Behovsløsning.Statisk(false),
            )

    internal sealed class Behovsløsning {
        abstract fun løs(behovMelding: JsonNode): Any

        class Statisk(
            private val verdi: Any,
        ) : Behovsløsning() {
            override fun løs(behovMelding: JsonNode): Any = verdi
        }

        class FraBehov(
            private val resolver: (JsonNode) -> Any,
        ) : Behovsløsning() {
            override fun løs(behovMelding: JsonNode): Any = resolver(behovMelding)
        }
    }

    private val inntektV1 get() = inntekt(inntektSiste12Mnd.toBigDecimal(), søknadsdato.minusMonths(2))

    fun inntekt(
        inntekt: Int,
        fraOgMed: LocalDate,
    ) = inntekt(inntekt.toBigDecimal(), fraOgMed)

    fun inntekt(
        inntekt: BigDecimal,
        fraOgMed: LocalDate,
    ): Inntekt =
        Inntekt(
            inntektsId = "01J677GHJRC2H08Q55DASFD0XX",
            inntektsListe =
                listOf(
                    KlassifisertInntektMåned(
                        årMåned = YearMonth.from(fraOgMed),
                        klassifiserteInntekter =
                            listOf(
                                KlassifisertInntekt(
                                    beløp = inntekt,
                                    inntektKlasse = InntektKlasse.ARBEIDSINNTEKT,
                                ),
                            ),
                        harAvvik = false,
                    ),
                ),
            sisteAvsluttendeKalenderMåned = YearMonth.from(fraOgMed),
        )

    private fun byggArbeidssøkerperiodeListe(grensedato: LocalDate): List<Map<String, Any>> =
        arbeidsøkerRegisterPerioder.somArbeidssøkerbehov(grensedato)

    private companion object {
        fun MutableList<UUID>.ny() = UUID.randomUUID().also { add(it) }

        fun MutableList<UUID>.siste() = last()

        fun MutableList<Int>.ny() = Random.nextInt().also { add(it) }

        fun MutableList<Int>.siste() = last()
    }
}
