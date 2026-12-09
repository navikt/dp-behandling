package no.nav.dagpenger.scenario

import com.github.navikt.tbd_libs.rapids_and_rivers.JsonMessage
import com.github.navikt.tbd_libs.rapids_and_rivers.test_support.TestRapid
import com.github.navikt.tbd_libs.rapids_and_rivers_api.FailedMessage
import com.github.navikt.tbd_libs.rapids_and_rivers_api.MessageContext
import com.github.navikt.tbd_libs.rapids_and_rivers_api.OutgoingMessage
import com.github.navikt.tbd_libs.rapids_and_rivers_api.SentMessage
import com.natpryce.konfig.ConfigurationMap
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldNotBe
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.content.TextContent
import io.ktor.server.application.Application
import kotliquery.queryOf
import no.nav.dagpenger.api.behandling.models.BehandlingsresultatDTO
import no.nav.dagpenger.ferietillegg.FerietilleggRegistrering
import no.nav.dagpenger.konfigurasjon.Configuration
import no.nav.dagpenger.mediator.BehandlingRuntime
import no.nav.dagpenger.mediator.IAktivitetsloggMediator
import no.nav.dagpenger.mediator.api.TestApplication
import no.nav.dagpenger.mediator.api.TestApplication.AZUREAD_ISSUER_ID
import no.nav.dagpenger.mediator.api.TestApplication.testAzureAdToken
import no.nav.dagpenger.mediator.api.TestContext
import no.nav.dagpenger.mediator.api.auth.AuthFactory
import no.nav.dagpenger.mediator.api.auth.AuthFactory.azure_app
import no.nav.dagpenger.mediator.audit.Auditlogg
import no.nav.dagpenger.mediator.db.DBTestContext
import no.nav.dagpenger.mediator.db.withMigratedDb
import no.nav.dagpenger.modell.Ident.Companion.tilPersonIdentfikator
import no.nav.dagpenger.modell.Person
import no.nav.dagpenger.modell.hendelser.MeldekortId
import no.nav.dagpenger.regel.DagpengerRegistrering
import no.nav.dagpenger.regelverk.RegelverkRegistrering
import no.nav.dagpenger.scenario.assertions.BehandlingsresultatAssertions
import no.nav.dagpenger.utestengning.UtestengningRegistrering
import org.approvaltests.Approvals
import tools.jackson.databind.JsonNode
import java.time.LocalDate
import java.util.UUID
import kotlin.random.Random

internal class SimulertDagpengerSystem(
    val dbTestContext: DBTestContext,
    val oppsett: ScenarioOptions,
) {
    companion object {
        fun nyttScenario(block: ScenarioOptions.() -> Unit = {}) = ScenarioOptions().apply(block)
    }

    private val rapid = TestRapid()
    private val regelverk: List<RegelverkRegistrering> =
        listOf(DagpengerRegistrering(), FerietilleggRegistrering(), UtestengningRegistrering())

    val auditlogg = TestAuditlogg()
    private val authFactory =
        AuthFactory(
            ConfigurationMap(
                mapOf(
                    Configuration.Grupper.saksbehandler.name to oppsett.saksbehandlerGruppe,
                    Configuration.Grupper.les.name to oppsett.lesGruppe,
                    Configuration.Grupper.admin.name to oppsett.adminGrupper.joinToString(","),
                    azure_app.client_id.name to TestApplication.CLIENT_ID,
                    azure_app.well_known_url.name to "${TestApplication.mockOAuth2Server.wellKnownUrl(AZUREAD_ISSUER_ID)}",
                ),
            ),
        )
    private val runtime =
        BehandlingRuntime(
            authFactory = authFactory,
            dbSession = dbTestContext.dbSession,
            rapidsConnection = rapid,
            auditlogg = auditlogg,
            regelverk = regelverk,
            aktivitetsloggMediator =
                object : IAktivitetsloggMediator {
                    override fun håndter(
                        context: MessageContext,
                        hendelse: no.nav.dagpenger.aktivitetslogg.AktivitetsloggHendelse,
                    ) {
                    }
                },
        ) { ApiMessageContext(rapid) }

    init {
        runtime.registrerMottak()
        runtime.lagreOpplysningstyper()
    }

    val api: Application.() -> Unit = runtime.api

    val person = Mennesket(rapid, oppsett, runtime.personRepository)
    val behovsløsere = Behovsløsere(rapid, person)
    val saksbehandler = TestSaksbehandler2(person, runtime.hendelseMediator, runtime.personRepository, rapid)

    val rapidInspektør get() = rapid.inspektør

    inline fun behandlingsresultatForslag(
        nummer: Int? = null,
        block: BehandlingsresultatAssertions.() -> Unit,
    ) {
        val forslag = behovsløsere.sisteBehandlingsresultatForslag()
        if (nummer != null) {
            require(nummer == forslag.first) {
                "Fant ikke forventet forslag til behandlingsresultat, forventet: $nummer, fikk: ${forslag.first}"
            }
        }
        BehandlingsresultatAssertions(forslag.second).block()
    }

    inline fun behandlingsresultat(
        nummer: Int? = null,
        block: BehandlingsresultatAssertions.() -> Unit,
    ) {
        val behandlingsresultat = behovsløsere.sisteBehandlingsresultat()
        if (nummer != null) {
            require(nummer == behandlingsresultat.first) {
                "Fant ikke forventet behandlingsresultat, forventet: $nummer, fikk: ${behandlingsresultat.first}"
            }
        }
        BehandlingsresultatAssertions(behandlingsresultat.second).block()
    }

    fun BehandlingsresultatDTO.harOpplysning(opplysningId: UUID): Boolean {
        val behandling = runtime.personRepository.hentBehandling(person.behandlingId)
        return runCatching { behandling!!.opplysninger.finnOpplysning(opplysningId) }.isSuccess
    }

    data class ScenarioBarn(
        val fødselsdato: LocalDate,
        val kvalifiserer: Boolean,
    )

    class ScenarioOptions(
        var ident: String = Random.nextLong(10000000000, 19999999999).toString(),
        var fødselsdato: LocalDate = LocalDate.now().minusYears(33),
        var inntektSiste12Mnd: Int = 50000,
        var permittering: Boolean = false,
        var permittertfraFiskeforedling: Boolean = false,
        val ordinær: Boolean = false,
        var verneplikt: Boolean = false,
        var kanJobbeDeltid: Boolean = true,
        var oppgirUtdanning: Boolean = false,
        var saksbehandlerGruppe: String = "dagpenger-saksbehandler",
        var adminGrupper: List<String> = listOf("enkel-admin"),
        var barn: List<ScenarioBarn> = listOf(),
        var lesGruppe: String = "dagpenger-les",
        var sykepenger: Boolean = false,
    ) {
        inline fun test(crossinline block: SimulertDagpengerSystem.() -> Unit) {
            withMigratedDb {
                val test = SimulertDagpengerSystem(this, this@ScenarioOptions)
                test.opprettPerson(ident)
                test.block()

                godkjennMeldinger(test.rapid.inspektør)
            }
        }
    }

    private fun opprettPerson(ident: String) {
        runtime.personRepository.lagre(Person(ident.tilPersonIdentfikator()))
    }

    // Saksbehandlers endringer fra APIet er løsninger på behov, og må mottas av appen for at API-kallet skal bli ferdig
    class ApiMessageContext(
        private val rapid: TestRapid,
    ) : MessageContext by rapid {
        override fun publish(message: String) {
            rapid.publish(message)
            if (message.erSaksbehandlerendring()) rapid.sendTestMessage(message)
        }

        override fun publish(
            key: String,
            message: String,
        ) {
            rapid.publish(key, message)
            if (message.erSaksbehandlerendring()) rapid.sendTestMessage(message, key)
        }

        private fun String.erSaksbehandlerendring() =
            contains("\"@final\":true") && (contains("\"saksbehandler\"") || contains("\"FjernOpplysning\""))
    }

    class TestRapidMessageContext(
        private val rapid: TestRapid,
    ) : MessageContext {
        override fun publish(message: String) {
            rapid.sendTestMessage(message)
        }

        override fun publish(
            key: String,
            message: String,
        ) {
            rapid.sendTestMessage(message, key)
        }

        override fun publish(messages: List<OutgoingMessage>): Pair<List<SentMessage>, List<FailedMessage>> {
            TODO("Not yet implemented")
        }

        override fun rapidName(): String {
            TODO("Not yet implemented")
        }
    }

    fun antallLagredeOpplysninger(): Int =
        dbTestContext.dbSession.session { session ->
            session.run(
                queryOf(
                    //language=PostgreSQL
                    "SELECT COUNT(*) FROM opplysning WHERE fjernet IS FALSE",
                ).map { row -> row.int(1) }.asSingle,
            )
        } ?: 0

    fun behandlingSomEierOpplysning(opplysningId: UUID): UUID? =
        dbTestContext.dbSession.session { session ->
            session.run(
                queryOf(
                    //language=PostgreSQL
                    """
                    SELECT b.behandling_id FROM opplysning o
                    JOIN behandling_opplysninger b ON b.opplysninger_id = o.opplysninger_id
                    WHERE o.id = :id
                    """.trimIndent(),
                    mapOf("id" to opplysningId),
                ).map { row -> row.uuid("behandling_id") }.asSingle,
            )
        }

    fun sendFerietillegg(
        ident: String,
        ferietilleggId: UUID,
        opptjeningsår: Int,
    ) {
        rapid
            .sendTestMessage(
                JsonMessage
                    .newMessage(
                        "beregn_ferietillegg",
                        mapOf(
                            "ferietilleggId" to ferietilleggId,
                            "ident" to ident,
                            "opptjeningsår" to opptjeningsår,
                        ),
                    ).toJson(),
                ident,
            )
    }

    fun løsBehovForAntallForbruksdager(antallDager: Int) {
        person.antallDagerForbrukt = antallDager
    }

    val meldekortkø = runtime.meldekortBehandlingskø(TestRapidMessageContext(rapid))

    fun meldekortBatch(
        avklar: Boolean = false,
        markerFerdig: Boolean = true,
    ): List<MeldekortId> {
        val påbegynteMeldekort = meldekortkø.sendMeldekortTilBehandling()

        if (avklar) {
            påbegynteMeldekort.forEach { _ ->
                saksbehandler.lukkAlleAvklaringer()
                saksbehandler.godkjenn()
            }
        }

        if (avklar || markerFerdig) {
            saksbehandler.åpneAvklaringer().shouldBeEmpty()
            påbegynteMeldekort.forEach { eksternMeldekortId ->
                // Marker som ferdig (vi klarer ikke å fange det i VedtakFattetMottak)
                runtime.meldekortRepository.markerSomFerdig(eksternMeldekortId)
            }
        }

        return påbegynteMeldekort
    }

    fun meldekortFerdig(eksternMeldekortId: MeldekortId) {
        runtime.meldekortRepository.markerSomFerdig(eksternMeldekortId)
    }

    internal suspend fun TestContext.autentisert(
        httpMethod: HttpMethod = HttpMethod.Post,
        endepunkt: String,
        body: String? = null,
        adgrupper: List<String> = listOf(oppsett.saksbehandlerGruppe),
        token: String =
            testAzureAdToken(
                ADGrupper = adgrupper,
                navIdent = "123",
            ),
    ): HttpResponse =
        client.request(endepunkt) {
            this.method = httpMethod
            body?.let { this.setBody(TextContent(it, ContentType.Application.Json)) }
            this.header(HttpHeaders.Authorization, "Bearer $token")
            this.header(HttpHeaders.Accept, ContentType.Application.Json.toString())
            this.header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
        }
}

private fun godkjennMeldinger(inspektør: TestRapid.RapidInspector) {
    val meldinger = mutableListOf<String>()
    for (offset in 0..<inspektør.size) {
        val melding = inspektør.message(offset)
        when (melding["@event_name"].asString()) {
            "behov" -> {
                meldinger.add("Behov:${melding["@behov"].values().map { it.asString() }.sorted().joinToString("\n- ", "\n- ")}")
            }

            "NyAvklaring" -> {
                val avklaringkode = melding["kode"].asString()
                avklaringkode shouldNotBe "REGELKJØRING_LOOP"
                meldinger.add("Laget avklaring om $avklaringkode")
            }

            "behandling_opprettet" -> {
                meldinger.add("Opprettet ny behandling")
            }

            "behandling_endret_tilstand" -> {
                meldinger.add("Behandling endret tilstand til: ${melding["gjeldendeTilstand"].asString()}")
            }

            "forslag_til_vedtak" -> {
                meldinger.add("Forslag til vedtak med utfall=${melding["fastsatt"]["utfall"].asBoolean()}")
            }

            "vedtak_fattet" -> {
                meldinger.add("Har fattet vedtak med utfall=${melding["fastsatt"]["utfall"].asBoolean()}")
            }

            "forslag_til_behandlingsresultat" -> {}

            "behandlingsresultat" -> {}

            else -> {
                meldinger.add("melding: ${melding["@event_name"].asString()}")
            }
        }
    }
    Approvals.verify(meldinger.joinToString("\n"))
}

fun TestRapid.RapidInspector.sisteMelding(navn: String): Pair<Int, JsonNode> {
    val treff = mutableListOf<JsonNode>()
    for (offset in 0 until size) {
        val message = message(offset)
        if (message["@event_name"].asString() == navn) {
            treff.add(message)
        }
    }
    if (treff.isNotEmpty()) {
        return (treff.lastIndex + 1) to treff.last()
    }
    throw NoSuchElementException("Fant ingen melding av type=$navn")
}

class TestAuditlogg internal constructor() : Auditlogg {
    data class Kall(
        val operasjon: String,
        val ident: String,
        val saksbehandler: String,
    )

    val kall = mutableListOf<Kall>()
    val aktivitet get() = kall.map { it.operasjon }

    override fun les(
        melding: String,
        ident: String,
        saksbehandler: String,
    ) {
        kall.add(Kall("les", ident, saksbehandler))
    }

    override fun opprett(
        melding: String,
        ident: String,
        saksbehandler: String,
    ) {
        kall.add(Kall("opprett", ident, saksbehandler))
    }

    override fun oppdater(
        melding: String,
        ident: String,
        saksbehandler: String,
    ) {
        kall.add(Kall("oppdater", ident, saksbehandler))
    }

    override fun slett(
        melding: String,
        ident: String,
        saksbehandler: String,
    ) {
        kall.add(Kall("slett", ident, saksbehandler))
    }
}
