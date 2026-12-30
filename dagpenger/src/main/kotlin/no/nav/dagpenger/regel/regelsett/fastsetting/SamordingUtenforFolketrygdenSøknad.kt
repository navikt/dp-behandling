package no.nav.dagpenger.regel.regelsett.fastsetting

import no.nav.dagpenger.opplysning.dsl.fastsettelse
import no.nav.dagpenger.opplysning.folketrygden
import no.nav.dagpenger.opplysning.regel.innhentMed
import no.nav.dagpenger.regel.Porter
import no.nav.dagpenger.regel.regelsett.fastsetting.SamordingUtenforFolketrygden.andreYtelser
import no.nav.dagpenger.regel.regelsett.vilkår.Søknadstidspunkt.søknadIdOpplysningstype

/**
 * Henter oppgitte andre ytelser fra søknaden når alder og minsteinntekt/verneplikt er oppfylt.
 * Ligger utenfor [SamordingUtenforFolketrygden] for at opplysningen ikke skal ryddes bort
 * når andre vilkår faller bort, og deretter spørres på nytt.
 */
object SamordingUtenforFolketrygdenSøknad {
    val regelsett by lazy {
        fastsettelse(folketrygden.hjemmel(4, 26, "Samordning med ytelser utenfor folketrygden", "Andre ytelser oppgitt i søknaden")) {
            forutsetter(Porter.minsteinntektEllerVerneplikt)

            regel(andreYtelser) { innhentMed(søknadIdOpplysningstype) }

            ønsketResultat(andreYtelser)
        }
    }
}
