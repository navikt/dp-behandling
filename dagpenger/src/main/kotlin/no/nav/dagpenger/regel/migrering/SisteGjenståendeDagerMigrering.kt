package no.nav.dagpenger.regel.migrering

import no.nav.dagpenger.opplysning.Faktum
import no.nav.dagpenger.opplysning.Gyldighetsperiode
import no.nav.dagpenger.opplysning.Migrering
import no.nav.dagpenger.opplysning.Prosesskontekst
import no.nav.dagpenger.regel.regelsett.beregning.Beregning

class SisteGjenståendeDagerMigrering : Migrering {
    override fun migrer(kontekst: Prosesskontekst) {
        val opplysninger = kontekst.opplysninger

        val sisteForbruksdag =
            opplysninger
                .finnAlle(Beregning.gjenståendeDager)
                .sortedBy { it.gyldighetsperiode.fraOgMed }
                .lastOrNull()
                ?: return

        opplysninger.leggTil(
            Faktum(
                Beregning.sisteGjenståendeDager,
                sisteForbruksdag.verdi,
                Gyldighetsperiode(sisteForbruksdag.gyldighetsperiode.fraOgMed),
            ),
        )
    }

    override fun skalMigrere(kontekst: Prosesskontekst): Boolean =
        kontekst.opplysninger.har(Beregning.meldeperiode) && kontekst.opplysninger.mangler(Beregning.sisteForbruksdag)
}
