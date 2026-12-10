package no.nav.dagpenger.regel.prosess

import no.nav.dagpenger.aktivitetslogg.SpesifikkKontekst
import no.nav.dagpenger.opplysning.Faktum
import no.nav.dagpenger.opplysning.Gyldighetsperiode
import no.nav.dagpenger.opplysning.ProsessPlugin
import no.nav.dagpenger.opplysning.Prosesskontekst
import no.nav.dagpenger.regel.regelsett.beregning.Beregning

/**
 * Saker som ble beregnet før [Beregning.sisteForbruksdag] ble skrevet av kvotetellingen mangler opplysningen.
 * Gjenopptak er avhengig av den, så vi utleder den fra dagene som har ført til forbruk.
 */
class SisteForbruksdagPlugin : ProsessPlugin {
    override fun underOpprettelse(kontekst: Prosesskontekst) {
        val opplysninger = kontekst.opplysninger
        if (opplysninger.har(Beregning.sisteForbruksdag)) return

        val sisteForbruksdag =
            opplysninger
                .finnAlle(Beregning.forbruk)
                .filter { it.verdi }
                .maxOfOrNull { it.gyldighetsperiode.tilOgMed }
                ?: return

        kontekst.kontekst(this)
        kontekst.info("Utleder ${Beregning.sisteForbruksdag.navn} til $sisteForbruksdag fra dager med forbruk")
        opplysninger.leggTil(Faktum(Beregning.sisteForbruksdag, sisteForbruksdag, Gyldighetsperiode(sisteForbruksdag)))
    }

    override fun toSpesifikkKontekst() = SpesifikkKontekst("SisteForbruksdagPlugin")
}
