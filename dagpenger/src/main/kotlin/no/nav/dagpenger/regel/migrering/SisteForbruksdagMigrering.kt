package no.nav.dagpenger.regel.migrering

import no.nav.dagpenger.opplysning.Faktum
import no.nav.dagpenger.opplysning.Gyldighetsperiode
import no.nav.dagpenger.opplysning.Migrering
import no.nav.dagpenger.opplysning.Prosesskontekst
import no.nav.dagpenger.regel.regelsett.beregning.Beregning

/**
 * Saker som ble beregnet før [Beregning.sisteForbruksdag] ble skrevet av kvotetellingen mangler opplysningen.
 * Gjenopptak er avhengig av den, så vi utleder den fra dagene som har ført til forbruk.
 */
class SisteForbruksdagMigrering : Migrering {
    override fun migrer(kontekst: Prosesskontekst) {
        val opplysninger = kontekst.opplysninger

        val sisteForbruksdag =
            opplysninger
                .finnAlle(Beregning.forbruk)
                .filter { it.verdi }
                .maxOfOrNull { it.gyldighetsperiode.tilOgMed }
                ?: return

        opplysninger.leggTil(Faktum(Beregning.sisteForbruksdag, sisteForbruksdag, Gyldighetsperiode(sisteForbruksdag)))
    }

    override fun skalMigrere(kontekst: Prosesskontekst): Boolean =
        kontekst.opplysninger.har(Beregning.meldeperiode) && kontekst.opplysninger.mangler(Beregning.sisteForbruksdag)
}
