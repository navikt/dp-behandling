package no.nav.dagpenger.modell

import io.github.oshai.kotlinlogging.KotlinLogging
import no.nav.dagpenger.aktivitetslogg.Aktivitetskontekst
import no.nav.dagpenger.aktivitetslogg.SpesifikkKontekst
import no.nav.dagpenger.modell.Behandling.Companion.finn
import no.nav.dagpenger.modell.Behandling.TilstandType.Avbrutt
import no.nav.dagpenger.modell.Behandling.TilstandType.Ferdig
import no.nav.dagpenger.modell.BehandlingObservatør.BehandlingEndretTilstand
import no.nav.dagpenger.modell.BehandlingObservatør.BehandlingFerdig
import no.nav.dagpenger.modell.PersonObservatør.PersonEvent
import no.nav.dagpenger.modell.hendelser.AvbrytBehandlingHendelse
import no.nav.dagpenger.modell.hendelser.AvklaringIkkeRelevantHendelse
import no.nav.dagpenger.modell.hendelser.AvklaringKvittertHendelse
import no.nav.dagpenger.modell.hendelser.BesluttBehandlingHendelse
import no.nav.dagpenger.modell.hendelser.EndreOpplysningHendelse
import no.nav.dagpenger.modell.hendelser.FjernOpplysningHendelse
import no.nav.dagpenger.modell.hendelser.FlyttBehandlingHendelse
import no.nav.dagpenger.modell.hendelser.ForslagGodkjentHendelse
import no.nav.dagpenger.modell.hendelser.GodkjennBehandlingHendelse
import no.nav.dagpenger.modell.hendelser.LåsHendelse
import no.nav.dagpenger.modell.hendelser.LåsOppHendelse
import no.nav.dagpenger.modell.hendelser.MeldekortInnsendtHendelse
import no.nav.dagpenger.modell.hendelser.OpplysningSvarHendelse
import no.nav.dagpenger.modell.hendelser.PersonHendelse
import no.nav.dagpenger.modell.hendelser.PåminnelseHendelse
import no.nav.dagpenger.modell.hendelser.RekjørBehandlingHendelse
import no.nav.dagpenger.modell.hendelser.SendTilbakeHendelse
import no.nav.dagpenger.modell.hendelser.StartHendelse
import no.nav.dagpenger.modell.hendelser.StartHendelseResultat
import no.nav.dagpenger.opplysning.RegelverkType
import no.nav.dagpenger.opplysning.TemporalCollection
import java.time.LocalDate
import java.util.UUID

data class Rettighetstatus(
    val virkningsdato: LocalDate,
    val utfall: Boolean,
    val behandlingId: UUID,
    val behandlingskjedeId: UUID,
) {
    companion object {
        val TemporalCollection<Rettighetstatus>.harIkkeInnvilgelse get() = this.getAll().none { it.utfall }
    }
}

class Person(
    val ident: Ident,
    behandlinger: List<Behandlingkjede>,
    utestengninger: List<Utestengningsperiode> = emptyList(),
) : Aktivitetskontekst,
    PersonHåndter,
    PersonObservatør {
    private val observatører =
        mutableSetOf<PersonObservatør>()

    private var rettighetstatus: TemporalCollection<Rettighetstatus> =
        behandlinger.fold(TemporalCollection()) { rettighetstatus, behandlingkjede ->
            behandlingkjede.alleFerdigeLøvnoder.lastOrNull()?.let {
                it.vedtakopplysninger.rettighetsperioder.map { periode ->
                    rettighetstatus.put(
                        periode.fraOgMed,
                        Rettighetstatus(
                            periode.fraOgMed,
                            periode.harRett,
                            it.behandlingId,
                            it.behandlingskjedeId,
                        ),
                    )
                }
            }
            rettighetstatus
        }

    private val utestengninger = utestengninger.toMutableList()

    fun rettighethistorikk() = rettighetstatus.contents()

    fun harRettighet(dato: LocalDate) = runCatching { rettighetstatus.get(dato).utfall }.getOrElse { false }

    fun utestengninghistorikk(): List<Utestengningsperiode> = utestengninger.toList()

    fun erUtestengt(dato: LocalDate): Boolean = utestengninger.any { dato in it.fraOgMed..it.tilOgMed }

    private val behandlingkjeder = behandlinger.toMutableList()

    constructor(ident: Ident) : this(ident, mutableListOf())

    private companion object {
        val logger = KotlinLogging.logger { }
    }

    override fun ferdig(event: BehandlingFerdig) {
        if (event.regelverk == RegelverkType("Utestengning")) {
            event.rettighetsperioder.filter { it.harRett }.forEach {
                utestengninger.add(
                    Utestengningsperiode(it.fraOgMed, it.tilOgMed, event.behandlingId, event.behandlingskjedeId),
                )
            }
            return
        }

        // Unngår å opprette rettighetshistorikk ved avslag
        // Da vet vi hvilke saker vi "eier" i ny løsning
        // TODO: Skal fjernes når vi skal eie avslag også (her venter vi på automatiske brev ved avslag)
        val erAvslag = rettighethistorikk().isEmpty() && event.rettighetsperioder.all { !it.harRett }
        if (erAvslag) return

        event.rettighetsperioder.filter { it.endret }.forEach {
            rettighetstatus.removeRange(it.fraOgMed, it.tilOgMed)
            rettighetstatus.put(
                it.fraOgMed,
                Rettighetstatus(it.fraOgMed, it.harRett, event.behandlingId, event.behandlingskjedeId),
            )

            if (!it.tilOgMed.isEqual(LocalDate.MAX) && it.harRett) {
                rettighetstatus.put(
                    it.tilOgMed.plusDays(1),
                    Rettighetstatus(it.tilOgMed.plusDays(1), false, event.behandlingId, event.behandlingskjedeId),
                )
            }
        }
    }

    override fun håndter(hendelse: StartHendelse) {
        if (behandlingkjeder.flatten().filterNot { it.harTilstand(Avbrutt) }.any { it.behandler.eksternId == hendelse.eksternId }) {
            hendelse.varsel("${hendelse.type} med eksternId ${hendelse.eksternId} er allerede mottatt")
        }

        // 1. Det finnes ingen tidligere behandling = ingen kjede
        // 2. Det finnes tidligere behandling, men ikke ferdig = ingen kjede
        // 3. Det finnes tidligere behandling, men ikke rett på dagpenger = ingen kjede
        // 4. Det finnes tidligere behandling, med rett på dagpenger = kjede
        //      (velger den kjeden som har nyest behandling)
        val kjede =
            behandlingkjeder
                .filter { it.rot.regelverk == hendelse.forretningsprosess.regelverk.navn }
                .filter { it.nesteSomKanBaseresPå != null }
                // nesteSomKanBaseresPå er alltid Ferdig, så sistEndret er ferdigtidspunktet
                .maxByOrNull { it.nesteSomKanBaseresPå!!.sistEndret }

        // Oppskrift for å opprette en behandling
        hendelse.leggTilKontekst(this)
        val behandling =
            when (val resultat = hendelse.behandling(kjede?.nesteSomKanBaseresPå, rettighetstatus)) {
                is StartHendelseResultat.IkkeOpprettet -> {
                    val melding =
                        "Kan ikke starte behandling av ${hendelse.type} med id ${hendelse.eksternId.id}: ${resultat.årsak}"
                    hendelse.varsel(melding)
                    logger.info { melding }
                    return
                }

                is StartHendelseResultat.Opprettet -> {
                    resultat.behandling
                }

                is StartHendelseResultat.OppdaterBehandling -> {
                    val eldsteAktiveBehandling =
                        behandlingkjeder
                            .filter { it.rot.regelverk == hendelse.forretningsprosess.regelverk.navn }
                            .filterNot { it.rot.harTilstand(Ferdig) || it.rot.harTilstand(Avbrutt) }
                            .minByOrNull { it.rot.behandlingId }
                            ?.rot

                    if (eldsteAktiveBehandling == null) {
                        val melding = "Fant ikke en aktiv behandling å legge til oppylysninger i"
                        hendelse.varsel(melding)
                        logger.info { melding }
                        return
                    }

                    eldsteAktiveBehandling
                }
            }

        logger.info {
            """
            Oppretter behandling med behandlingId=${behandling.behandlingId} for 
            hendelse ${hendelse.type} av ${hendelse.eksternId.id}
            basert på behandlingId=${behandling.basertPå?.behandlingId}
            """.trimIndent()
        }
        leggTilBehandling(behandling, kjede)
        behandling.håndter(hendelse)
    }

    private fun leggTilBehandling(
        behandling: Behandling,
        kjede: Behandlingkjede?,
    ) {
        if (kjede == null || behandling.basertPå == null) {
            behandlingkjeder.add(behandling.somKjede())
        } else {
            val index = behandlingkjeder.indexOf(kjede)
            behandlingkjeder[index] = kjede leggTil behandling
        }
        observatører.forEach {
            behandling.registrer(
                PersonObservatørAdapter(ident.identifikator(), it),
            )
        }
    }

    override fun håndter(hendelse: AvklaringIkkeRelevantHendelse) {
        hendelse.leggTilKontekst(this)
        val behandling = behandlingkjeder.finn(hendelse.behandlingId)
        behandling.håndter(hendelse)
    }

    override fun håndter(hendelse: AvklaringKvittertHendelse) {
        hendelse.leggTilKontekst(this)
        val behandling = behandlingkjeder.finn(hendelse.behandlingId)
        behandling.håndter(hendelse)
    }

    override fun håndter(hendelse: OpplysningSvarHendelse) {
        hendelse.leggTilKontekst(this)
        val behandling = behandlingkjeder.finn(hendelse.behandlingId)
        behandling.håndter(hendelse)
    }

    override fun håndter(hendelse: AvbrytBehandlingHendelse) {
        hendelse.leggTilKontekst(this)
        val behandling = behandlingkjeder.finn(hendelse.behandlingId)
        behandling.håndter(hendelse)
    }

    override fun håndter(hendelse: ForslagGodkjentHendelse) {
        hendelse.leggTilKontekst(this)
        val behandling = behandlingkjeder.finn(hendelse.behandlingId)
        behandling.håndter(hendelse)
    }

    override fun håndter(hendelse: LåsHendelse) {
        hendelse.leggTilKontekst(this)
        val behandling = behandlingkjeder.finn(hendelse.behandlingId)
        behandling.håndter(hendelse)
    }

    override fun håndter(hendelse: LåsOppHendelse) {
        hendelse.leggTilKontekst(this)
        val behandling = behandlingkjeder.finn(hendelse.behandlingId)
        behandling.håndter(hendelse)
    }

    override fun håndter(hendelse: PåminnelseHendelse) {
        hendelse.leggTilKontekst(this)
        val behandling = behandlingkjeder.finn(hendelse.behandlingId)
        behandling.håndter(hendelse)
    }

    override fun håndter(hendelse: RekjørBehandlingHendelse) {
        hendelse.leggTilKontekst(this)
        val behandling = behandlingkjeder.finn(hendelse.behandlingId)
        behandling.håndter(hendelse)
    }

    override fun håndter(hendelse: MeldekortInnsendtHendelse) {
        hendelse.leggTilKontekst(this)
        logger.info { "Vet ikke hvordan vi skal behandle meldekort ${hendelse.meldekort.eksternMeldekortId}" }
    }

    override fun håndter(hendelse: GodkjennBehandlingHendelse) {
        hendelse.leggTilKontekst(this)
        val behandling = behandlingkjeder.finn(hendelse.behandlingId)
        krevLineærBehandlingskjede(behandling)

        behandling.håndter(hendelse)
    }

    override fun håndter(hendelse: BesluttBehandlingHendelse) {
        hendelse.leggTilKontekst(this)
        val behandling = behandlingkjeder.finn(hendelse.behandlingId)
        krevLineærBehandlingskjede(behandling)

        behandling.håndter(hendelse)
    }

    override fun håndter(hendelse: SendTilbakeHendelse) {
        hendelse.leggTilKontekst(this)
        val behandling = behandlingkjeder.finn(hendelse.behandlingId)
        behandling.håndter(hendelse)
    }

    override fun håndter(hendelse: FjernOpplysningHendelse) {
        hendelse.leggTilKontekst(this)
        val behandling = behandlingkjeder.finn(hendelse.behandlingId)
        behandling.håndter(hendelse)
    }

    override fun håndter(hendelse: EndreOpplysningHendelse) {
        hendelse.leggTilKontekst(this)
        val behandling = behandlingkjeder.finn(hendelse.behandlingId)
        behandling.håndter(hendelse)
    }

    override fun håndter(hendelse: FlyttBehandlingHendelse) {
        hendelse.leggTilKontekst(this)
        val gammel = behandlingkjeder.finn(hendelse.behandlingId)
        check(gammel.kanRedigeres()) { "Behandlingen kan ikke flyttes i tilstand ${gammel.tilstand().first}" }
        val nyBasertPå = hendelse.nyBasertPåId?.let { behandlingkjeder.finn(it) }
        require(nyBasertPå !== gammel) { "Kan ikke flytte behandlingen til seg selv" }

        if (gammel.erSøskenTil(nyBasertPå)) {
            baserPåSøsken(gammel, nyBasertPå!!, hendelse)
        } else {
            flyttTilAnnenBehandlingskjede(gammel, nyBasertPå, hendelse)
        }
    }

    private fun Behandling.erSøskenTil(annen: Behandling?) = basertPå != null && basertPå === annen?.basertPå

    private fun flyttTilAnnenBehandlingskjede(
        gammel: Behandling,
        nyBasertPå: Behandling?,
        hendelse: FlyttBehandlingHendelse,
    ) {
        val ny = gammel.kopierTil(nyBasertPå)
        gammel.håndter(
            AvbrytBehandlingHendelse(
                meldingsreferanseId = hendelse.meldingsreferanseId(),
                ident = hendelse.ident(),
                behandlingId = gammel.behandlingId,
                årsak = "Flyttet til ny behandling",
                opprettet = hendelse.opprettet,
            ),
        )
        leggTilBehandling(ny, behandlingkjeder.firstOrNull { nyBasertPå in it })
        ny.håndter(hendelse)
    }

    private fun baserPåSøsken(
        gammel: Behandling,
        nyBasertPå: Behandling,
        hendelse: FlyttBehandlingHendelse,
    ) {
        val flyttet = gammel.medNyForelder(nyBasertPå)
        fjernBehandling(gammel)
        leggTilBehandling(flyttet, behandlingkjeder.firstOrNull { nyBasertPå in it })
        flyttet.håndter(hendelse)
    }

    private fun fjernBehandling(behandling: Behandling) {
        val index = behandlingkjeder.indexOfFirst { behandling in it }
        behandlingkjeder[index] = behandlingkjeder[index] uten behandling
    }

    fun behandlinger() = behandlingkjeder.flatten()

    fun registrer(observatør: PersonObservatør) {
        observatører.add(observatør)
        behandlingkjeder.flatten().forEach {
            it.registrer(PersonObservatørAdapter(ident.identifikator(), observatør))
            it.registrer(this)
        }
    }

    private fun PersonHendelse.leggTilKontekst(kontekst: Aktivitetskontekst) {
        kontekst(this)
        kontekst(kontekst)
    }

    private fun krevLineærBehandlingskjede(behandling: Behandling) {
        val relevanteKjeder = behandlingkjeder.filter { it.rot.regelverk == behandling.regelverk }
        if (!relevanteKjeder.harParallelleBehandlinger(behandling)) return
        throw IllegalStateException(
            """Vedtaket kan ikke fattes fordi en nyere åpen behandling er blitt opprettet. Avbryt denne eldre behandlingen og gjør 
            |endringene i siste opprettede behandling. Dersom endringene går tilbake i tid bør en revurderingsbehandling opprettes.
            """.trimMargin(),
        )
    }

    private fun List<Behandlingkjede>.harParallelleBehandlinger(behandling: Behandling): Boolean {
        if (behandling.basertPå == null) return false
        return flatten().any {
            it.harTilstand(Ferdig) && it.basertPå?.behandlingId == behandling.basertPå.behandlingId
        }
    }

    override fun toSpesifikkKontekst(): SpesifikkKontekst = PersonKontekst(ident.identifikator())

    data class PersonKontekst(
        val ident: String,
    ) : SpesifikkKontekst("Person") {
        override val kontekstMap = mapOf("ident" to ident)
    }

    private class PersonObservatørAdapter(
        private val ident: String,
        private val delegate: PersonObservatør,
    ) : PersonObservatør {
        override fun opprettet(event: BehandlingObservatør.BehandlingOpprettet) {
            event.medIdent { delegate.opprettet(it) }
        }

        override fun forslagTilVedtak(event: BehandlingObservatør.BehandlingForslagTilVedtak) {
            event.medIdent { delegate.forslagTilVedtak(it) }
        }

        override fun ferdig(event: BehandlingFerdig) {
            event.medIdent { delegate.ferdig(it) }
        }

        override fun endretTilstand(event: BehandlingEndretTilstand) {
            event.medIdent { delegate.endretTilstand(it) }
        }

        override fun avbrutt(event: BehandlingObservatør.BehandlingAvbrutt) {
            event.medIdent { delegate.avbrutt(it) }
        }

        override fun avklaringLukket(event: BehandlingObservatør.AvklaringLukket) {
            event.medIdent { delegate.avklaringLukket(it) }
        }

        private fun <T : PersonEvent> T.medIdent(block: (T) -> Unit) = block(this.also { it.ident = this@PersonObservatørAdapter.ident })
    }
}

interface PersonObservatør : BehandlingObservatør {
    sealed class PersonEvent(
        var ident: String? = null,
    )
}
