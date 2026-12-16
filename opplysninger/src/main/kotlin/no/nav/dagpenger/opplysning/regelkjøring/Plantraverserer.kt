package no.nav.dagpenger.opplysning.regelkjøring

import no.nav.dagpenger.opplysning.LesbarOpplysninger
import no.nav.dagpenger.opplysning.Opplysningstype
import no.nav.dagpenger.opplysning.OverlappStrategi
import no.nav.dagpenger.opplysning.Utledning
import no.nav.dagpenger.opplysning.regel.Ekstern
import no.nav.dagpenger.opplysning.regel.Planvalg
import no.nav.dagpenger.opplysning.regel.Regel

// Traverserer regelgrafen fra ønsket resultat og nedover (dybde først). Oppstrøms regler planlegges før
// regelen selv, så planen får avhengighetsrekkefølge. Hver regel besøkes høyst én gang.
internal class Plantraverserer(
    private val opplysninger: LesbarOpplysninger,
    private val produsenter: Map<Opplysningstype<out Any>, Regel<*>>,
) {
    private val utkast = Planutkast()
    private val besøkt = mutableSetOf<Regel<*>>()

    fun plan(): Produksjonsplan = utkast.ferdigstill()

    fun planlegg(regel: Regel<*>) {
        when (regel.planvalg(opplysninger)) {
            Planvalg.INKLUDER -> utkast.inkluder(regel)
            Planvalg.UTELAT -> Unit
            Planvalg.TRAVERSER -> traverser(regel)
        }
    }

    private fun traverser(regel: Regel<*>) {
        if (!besøkt.add(regel)) return

        val produkt = opplysninger.finnNullableOpplysning(regel.produserer)
        when {
            produkt == null -> planleggNårProduktMangler(regel)

            produkt.utledetAv != null -> planleggFraUtledning(regel, produkt.utledetAv)

            // opplysningen er ikke utledet av noe ELLER overstyrt av saksbehandler
            else -> Unit
        }
    }

    private fun planleggNårProduktMangler(regel: Regel<*>) {
        val avhengigheter = regel.avhengigheter(opplysninger)
        planleggOppstrøms(avhengigheter)

        if (venterPåOppstrøms(avhengigheter) || !regel.erKlarTilKjøring(opplysninger)) {
            utkast.utsett(regel)
        } else {
            utkast.inkluder(regel)
        }
    }

    private fun planleggFraUtledning(
        regel: Regel<*>,
        utledning: Utledning,
    ) {
        val avhengigheter = regel.avhengigheter(opplysninger)
        planleggOppstrøms(avhengigheter)

        if (venterPåOppstrøms(avhengigheter)) {
            utkast.utsett(regel)
            return
        }

        val sammeGrunnlag = opplysninger.finnFlere(avhengigheter).toSet() == utledning.opplysninger.toSet()
        if (sammeGrunnlag && !internOppstrømsSkalBeregnesPåNytt(avhengigheter)) return

        if (regel.skalBeregnesPåNytt(opplysninger) && regel.erKlarTilKjøring(opplysninger)) utkast.inkluder(regel)
    }

    // Planlegges en intern oppstrøms regel blir også dette produktet utdatert, selv om det fortsatt
    // stemmer overens med oppstrøms produkter som snart erstattes
    private fun internOppstrømsSkalBeregnesPåNytt(avhengigheter: Set<Opplysningstype<*>>) =
        avhengigheter.any { type ->
            val produsent = produsenter[type] ?: return@any false

            produsent !is Ekstern<*> &&
                type.overlappStrategi != OverlappStrategi.KUN_SISTE &&
                utkast.erInkludert(produsent)
        }

    private fun planleggOppstrøms(avhengigheter: Set<Opplysningstype<*>>) {
        avhengigheter.forEach { produsenter[it]?.let(::planlegg) }
    }

    // Hvis noen avhengigheter er planlagt, men ikke ferdig, må vi vente med å planlegge regelen
    private fun venterPåOppstrøms(avhengigheter: Set<Opplysningstype<*>>) =
        avhengigheter.any { produsenter[it]?.let(utkast::erUtsatt) == true }
}
