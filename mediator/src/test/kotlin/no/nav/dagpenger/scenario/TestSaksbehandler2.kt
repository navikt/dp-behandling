package no.nav.dagpenger.scenario

import com.github.navikt.tbd_libs.rapids_and_rivers.test_support.TestRapid
import io.kotest.matchers.nulls.shouldNotBeNull
import no.nav.dagpenger.api.behandling.models.OpplysningerDTO
import no.nav.dagpenger.avklaring.Avklaring
import no.nav.dagpenger.mediator.IHendelseMediator
import no.nav.dagpenger.mediator.repository.PersonRepository
import no.nav.dagpenger.modell.Behandling
import no.nav.dagpenger.modell.Ident.Companion.tilPersonIdentfikator
import no.nav.dagpenger.modell.hendelser.AvbrytBehandlingHendelse
import no.nav.dagpenger.modell.hendelser.AvklaringKvittertHendelse
import no.nav.dagpenger.modell.hendelser.BesluttBehandlingHendelse
import no.nav.dagpenger.modell.hendelser.EndreOpplysningHendelse
import no.nav.dagpenger.modell.hendelser.FjernOpplysningHendelse
import no.nav.dagpenger.modell.hendelser.FlyttBehandlingHendelse
import no.nav.dagpenger.modell.hendelser.GodkjennBehandlingHendelse
import no.nav.dagpenger.modell.hendelser.OpplysningSvar
import no.nav.dagpenger.modell.hendelser.OpplysningSvarHendelse
import no.nav.dagpenger.modell.hendelser.RekjørBehandlingHendelse
import no.nav.dagpenger.modell.hendelser.SendTilbakeHendelse
import no.nav.dagpenger.opplysning.Avklaringkode
import no.nav.dagpenger.opplysning.Faktum
import no.nav.dagpenger.opplysning.Gyldighetsperiode
import no.nav.dagpenger.opplysning.Opplysningstype
import no.nav.dagpenger.opplysning.Saksbehandler
import no.nav.dagpenger.opplysning.Saksbehandlerbegrunnelse
import no.nav.dagpenger.opplysning.Saksbehandlerkilde
import no.nav.dagpenger.regel.hendelse.SøknadInnsendtHendelse.Companion.fagsakIdOpplysningstype
import no.nav.dagpenger.uuid.UUIDv7
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

internal class TestSaksbehandler2(
    private val testPerson: Mennesket,
    private val hendelseMediator: IHendelseMediator,
    private val personRepository: PersonRepository,
    private val rapid: TestRapid,
) {
    fun beslutt(eksternHendelseId: UUID? = null) {
        val behandlingId =
            if (eksternHendelseId != null) {
                finnBehandlingBasertEllerSiste(eksternHendelseId).behandlingId
            } else {
                testPerson.behandlingId
            }
        hendelseMediator.behandle(
            BesluttBehandlingHendelse(
                meldingsreferanseId = UUIDv7.ny(),
                ident = testPerson.ident,
                behandlingId = behandlingId,
                opprettet = LocalDateTime.now(),
                besluttetAv = Saksbehandler("NAV987987"),
            ),
            rapid,
        )
    }

    fun godkjenn(eksternHendelseId: UUID? = null) {
        val behandlingId =
            if (eksternHendelseId != null) {
                finnBehandlingBasertEllerSiste(eksternHendelseId).behandlingId
            } else {
                testPerson.behandlingId
            }

        hendelseMediator.behandle(
            GodkjennBehandlingHendelse(
                meldingsreferanseId = UUIDv7.ny(),
                ident = testPerson.ident,
                behandlingId = behandlingId,
                godkjentAv = Saksbehandler("NAV123123"),
                opprettet = LocalDateTime.now(),
            ),
            rapid,
        )
    }

    fun sendTilbake() {
        hendelseMediator.behandle(
            SendTilbakeHendelse(
                meldingsreferanseId = UUIDv7.ny(),
                ident = testPerson.ident,
                behandlingId = testPerson.behandlingId,
                opprettet = LocalDateTime.now(),
            ),
            rapid,
        )
    }

    @Deprecated(
        "Denne fases ut til fordel for omgjøring",
        ReplaceWith("saksbehandler.omgjørBehandling(fraDato)"),
    )
    fun lagBehandling(gjelder: LocalDate) {
        rapid.sendTestMessage(Meldingskatalog.opprettBehandling(testPerson.ident, gjelder), testPerson.ident)
    }

    fun lukkAlleAvklaringer(eksternHendelseId: UUID? = null): List<Avklaringkode> {
        val behandling = finnBehandlingBasertEllerSiste(eksternHendelseId)
        behandling.shouldNotBeNull()
        val avklaringer: List<Avklaring> = behandling.aktiveAvklaringer()

        avklaringer.forEach { avklaring ->
            hendelseMediator.behandle(
                AvklaringKvittertHendelse(
                    meldingsreferanseId = UUIDv7.ny(),
                    ident = testPerson.ident,
                    avklaringId = avklaring.id,
                    behandlingId = behandling.behandlingId,
                    saksbehandler = "NAV123123",
                    begrunnelse = "",
                    opprettet = LocalDateTime.now(),
                ),
                rapid,
            )
        }

        return avklaringer.map { it.kode }
    }

    fun åpneAvklaringer(eksternHendelseId: UUID? = null): List<Avklaringkode> {
        val behandling = finnBehandlingBasertEllerSiste(eksternHendelseId)
        behandling.shouldNotBeNull()
        return behandling.aktiveAvklaringer().map { it.kode }
    }

    private fun finnBehandlingBasertEllerSiste(eksternHendelseId: UUID?): Behandling {
        val behandling =
            if (eksternHendelseId != null) {
                personRepository
                    .hent(testPerson.ident.tilPersonIdentfikator())
                    ?.behandlinger()
                    ?.find {
                        it.behandler.eksternId.id
                            .toString() == eksternHendelseId.toString()
                    }
            } else {
                // personRepository.hent(testPerson.ident.tilPersonIdentfikator())?.behandlinger()?.last()
                personRepository
                    .hent(testPerson.ident.tilPersonIdentfikator())
                    ?.behandlinger()
                    ?.maxByOrNull { it.behandlingId }!!
            }
        return behandling.shouldNotBeNull()
    }

    fun <T : Any> leggTilOpplysning(
        opplysningstype: Opplysningstype<T>,
        verdi: T,
        begrunnelse: String = "",
        gyldighetsperiode: Gyldighetsperiode = Gyldighetsperiode(),
    ): UUID {
        val meldingsreferanseId = UUIDv7.ny()
        val kildeId = UUIDv7.ny()
        hendelseMediator.behandle(
            OpplysningSvarHendelse(
                meldingsreferanseId = meldingsreferanseId,
                ident = testPerson.ident,
                behandlingId = testPerson.behandlingId,
                listOf(
                    OpplysningSvar(
                        opplysningstype = opplysningstype,
                        verdi = verdi,
                        tilstand = OpplysningSvar.Tilstand.Faktum,
                        gyldighetsperiode = gyldighetsperiode,
                        kilde =
                            Saksbehandlerkilde(
                                meldingsreferanseId = meldingsreferanseId,
                                saksbehandler = Saksbehandler("NAV123123"),
                                begrunnelse = Saksbehandlerbegrunnelse(begrunnelse),
                                opprettet = LocalDateTime.now(),
                                id = kildeId,
                            ),
                    ),
                ),
                opprettet = LocalDateTime.now(),
            ),
            rapid,
        )

        return kildeId
    }

    fun endreOpplysning(
        opplysningstype: Opplysningstype<*>,
        verdi: Any? = null,
        begrunnelse: String = "",
        gyldighetsperiode: Gyldighetsperiode? = null,
        behandlingId: UUID = testPerson.behandlingId,
    ) {
        val opplysning = testPerson.behandling(behandlingId).opplysninger.last { it.opplysningTypeId == opplysningstype.id.uuid }
        val meldingsreferanseId = UUIDv7.ny()

        hendelseMediator.behandle(
            EndreOpplysningHendelse(
                meldingsreferanseId = meldingsreferanseId,
                ident = testPerson.ident,
                behandlingId = behandlingId,
                opplysningId = opplysning.perioder.last().id,
                verdi = verdi,
                gyldighetsperiode = gyldighetsperiode,
                kilde =
                    Saksbehandlerkilde(
                        meldingsreferanseId = meldingsreferanseId,
                        saksbehandler = Saksbehandler("NAV123123"),
                        begrunnelse = Saksbehandlerbegrunnelse(begrunnelse),
                        opprettet = LocalDateTime.now(),
                    ),
                opprettet = LocalDateTime.now(),
            ),
            rapid,
        )
    }

    fun fjernOpplysning(opplysningstype: Opplysningstype<*>): OpplysningerDTO {
        val opplysningSomSkalFjernes = testPerson.behandling.opplysninger.last { it.opplysningTypeId == opplysningstype.id.uuid }

        hendelseMediator.behandle(
            FjernOpplysningHendelse(
                meldingsreferanseId = UUIDv7.ny(),
                ident = testPerson.ident,
                behandlingId = testPerson.behandlingId,
                opplysningId = opplysningSomSkalFjernes.perioder.last().id,
                behovId = opplysningstype.behovId,
                opprettet = LocalDateTime.now(),
            ),
            rapid,
        )

        return opplysningSomSkalFjernes
    }

    fun flyttBehandlingTilNyKjede(
        behandlingId: UUID,
        nyBehandlingskjedeId: UUID? = null,
        fagsakId: Int? = null,
    ) {
        hendelseMediator.behandle(
            FlyttBehandlingHendelse(
                meldingsreferanseId = UUIDv7.ny(),
                ident = testPerson.ident,
                behandlingId = behandlingId,
                nyBasertPåId = nyBehandlingskjedeId,
                opplysninger =
                    listOfNotNull(
                        fagsakId?.let { Faktum(fagsakIdOpplysningstype, fagsakId) },
                    ),
                opprettet = LocalDateTime.now(),
            ),
            rapid,
        )
    }

    fun omgjørBehandling(gjelderDato: LocalDate) {
        rapid.sendTestMessage(Meldingskatalog.omgjørBehandling(testPerson.ident, gjelderDato))
    }

    /**
     * Simulerer at et eksternt verktøy (f.eks. inntektsløsningen) ber oss om å rekjøre
     * behandlingen og innhente en eller flere opplysningstyper på nytt, via
     * `rekjør_behandling` + `oppfriskOpplysningIder` - slik det faktisk skjer i produksjon.
     */
    fun rekjørBehandling(oppfriskOpplysningIder: List<Opplysningstype<*>> = emptyList()) {
        hendelseMediator.behandle(
            RekjørBehandlingHendelse(
                meldingsreferanseId = UUIDv7.ny(),
                ident = testPerson.ident,
                behandlingId = testPerson.behandlingId,
                opprettet = LocalDateTime.now(),
                oppfriskOpplysningIder = oppfriskOpplysningIder,
            ),
            rapid,
        )
    }

    fun avbryt(
        årsak: String = "Avbryt",
        behandlingId: UUID = testPerson.behandlingId,
    ) {
        hendelseMediator.behandle(
            AvbrytBehandlingHendelse(
                meldingsreferanseId = UUIDv7.ny(),
                ident = testPerson.ident,
                behandlingId = behandlingId,
                opprettet = LocalDateTime.now(),
                årsak = årsak,
            ),
            rapid,
        )
    }

    fun vurderSøknadPåNytt(sisteSøknadId: UUID) {
        rapid.sendTestMessage(
            Meldingskatalog.søknadInnsendt(
                ident = testPerson.ident,
                innsendt = testPerson.sisteSøknadsdato.atStartOfDay(),
                fagsakId = 1,
                søknadId = sisteSøknadId,
            ),
            testPerson.ident,
        )
    }
}
