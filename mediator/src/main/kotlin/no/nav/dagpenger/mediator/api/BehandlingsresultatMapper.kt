package no.nav.dagpenger.mediator.api

import io.github.oshai.kotlinlogging.withLoggingContext
import no.nav.dagpenger.api.behandling.models.BehandletAvDTO
import no.nav.dagpenger.api.behandling.models.BehandletAvDTORolleDTO
import no.nav.dagpenger.api.behandling.models.BehandlingsresultatDTO
import no.nav.dagpenger.api.behandling.models.OpplysningerDTO
import no.nav.dagpenger.api.behandling.models.SaksbehandlerDTO
import no.nav.dagpenger.api.behandling.models.UtbetalingDTO
import no.nav.dagpenger.api.behandling.models.UtbetalingDTODagpengeTypeDTO.FERIETILLEGG
import no.nav.dagpenger.api.behandling.models.UtbetalingDTODagpengeTypeDTO.ORDINÆRE_DAGPENGER
import no.nav.dagpenger.modell.Behandling
import no.nav.dagpenger.opplysning.LesbarOpplysninger
import no.nav.dagpenger.opplysning.Opplysning
import no.nav.dagpenger.opplysning.Ytelsestype

internal fun Behandling.VedtakOpplysninger.tilBehandlingsresultatDTO(ident: String): BehandlingsresultatDTO =
    withLoggingContext("behandlingId" to this.behandlingId.toString()) {
        val opplysningSet = opplysninger.somListe()
        val erEgen: (Opplysning<*>) -> Boolean = opplysninger::erEgen

        BehandlingsresultatDTO(
            behandlingId = behandlingId,
            ident = ident,
            automatisk = automatiskBehandlet,
            basertPå = basertPåBehandling,
            regelverk = regelverk.navn,
            behandlingskjedeId = behandlingskjedeId,
            behandletHendelse = behandlingAv.tilHendelseDTO(),
            rettighetsperioder = rettighetsperioder(),
            rettighetsgrunnlag = rettighetsgrunnlag(),
            opplysninger =
                opplysningSet.somOpplysningperiode { type, opplysninger ->
                    OpplysningerDTO(
                        opplysningTypeId = type.id.uuid,
                        navn = type.navn,
                        datatype = type.datatype.tilDataTypeDTO(),
                        perioder = opplysninger.map { opplysning -> opplysning.tilOpplysningsperiodeDTO(erEgen) },
                    )
                },
            utbetalinger = tilUtbetalingDTO(opplysninger),
            behandletAv = this.tilBehandletAvDTO(),
            førteTil = avgjørelse.tilAvgjørelseDTO(),
            opprettet = opprettet,
            sistEndret = sistEndret,
        )
    }

private fun Behandling.VedtakOpplysninger.tilBehandletAvDTO(): List<BehandletAvDTO> =
    listOfNotNull(
        godkjentAv.takeIf { it.erUtført }?.let {
            BehandletAvDTO(
                BehandletAvDTORolleDTO.SAKSBEHANDLER,
                SaksbehandlerDTO(it.utførtAv.ident),
            )
        },
        besluttetAv.takeIf { it.erUtført }?.let {
            BehandletAvDTO(
                BehandletAvDTORolleDTO.BESLUTTER,
                SaksbehandlerDTO(it.utførtAv.ident),
            )
        },
    )

internal fun Behandling.VedtakOpplysninger.tilUtbetalingDTO(opplysninger: LesbarOpplysninger): List<UtbetalingDTO> {
    val utbetalinger = behandlingAv.forretningsprosess.regelverk.utbetalinger(opplysninger)
    return utbetalinger.map {
        UtbetalingDTO(
            meldeperiode = it.meldeperiode,
            dato = it.dato,
            sats = it.sats,
            utbetaling = it.utbetaling,
            opprinnelse = it.endret.tilOpprinnelseDTO(),
            dagpengeType =
                when (it.ytelsestype) {
                    Ytelsestype("Ordinær") -> ORDINÆRE_DAGPENGER
                    Ytelsestype("Ferietillegg") -> FERIETILLEGG
                    else -> error("Ukjent ytelsestype: ${it.ytelsestype}")
                },
        )
    }
}
