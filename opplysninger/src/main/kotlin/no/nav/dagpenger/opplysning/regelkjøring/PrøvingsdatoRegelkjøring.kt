package no.nav.dagpenger.opplysning.regelkjøring

import io.github.oshai.kotlinlogging.KotlinLogging
import no.nav.dagpenger.opplysning.Forretningsprosess
import no.nav.dagpenger.opplysning.Opplysninger
import no.nav.dagpenger.opplysning.regel.Regel
import java.time.LocalDate

// Evaluerer én prøvingsdato: planlegg og kjør runde for runde til planen er tom, rydd opp og lag rapport.
internal class PrøvingsdatoRegelkjøring(
    private val regelverksdato: LocalDate,
    private val opplysninger: Opplysninger,
    private val forretningsprosess: Forretningsprosess,
) {
    private val opprydding = Opprydding(regelverksdato, forretningsprosess, opplysninger)

    fun kjørFor(prøvingsdato: LocalDate): Regelkjøringsrapport {
        val stabilt = kjørTilStabilt(prøvingsdato)

        opprydding.fjernUtlededeSomIkkeTrengs(prøvingsdato, stabilt.plan.ekstern)
        opplysninger.markerBehandlet(prøvingsdato)

        return Regelkjøringsrapport(
            kjørteRegler = stabilt.kjørteRegler,
            mangler = stabilt.plan.trenger,
            informasjonsbehov = stabilt.plan.informasjonsbehov(opplysninger.forDato(prøvingsdato)),
            fjernet = opplysninger.fjernet(),
            prøvingsdato = listOf(prøvingsdato),
        )
    }

    private fun kjørTilStabilt(prøvingsdato: LocalDate): Stabilt {
        val planlegger = LoopbeskyttetPlanlegger(Dagsplanlegger(regelverksdato, prøvingsdato, opplysninger, forretningsprosess))
        return try {
            planleggOgKjør(planlegger, Regelkjører(prøvingsdato, opplysninger))
        } catch (feil: PlanKonvergerteIkkeException) {
            throw Loopdiagnostikk(prøvingsdato, opplysninger.forDato(prøvingsdato)).rapporter(feil)
        }
    }

    // Kjører planen helt til den ikke lenger planlegger nye regler
    private fun planleggOgKjør(
        planlegger: Planlegger,
        regelkjører: Regelkjører,
    ): Stabilt {
        var plan = planlegger.planlegg()
        val kjørte = mutableListOf<Regel<*>>()
        try {
            while (plan.skalKjøres) {
                kjørte.addAll(regelkjører.kjør(plan))
                plan = planlegger.planlegg()
            }
        } catch (feil: RegelkjøringException) {
            loggFeil(feil, plan, kjørte)
            throw feil
        }
        return Stabilt(plan, kjørte.toSet())
    }

    private fun loggFeil(
        feil: RegelkjøringException,
        plan: Produksjonsplan,
        kjørte: List<Regel<*>>,
    ) = logger.info {
        """
        Feil for med regel: ${feil.regel.produserer.navn}
        Skal kjøre: 
        ${plan.intern.joinToString("\n") { it.produserer.navn }}
        Har kjørt: 
        ${kjørte.joinToString("\n") { it.produserer.navn }}
        """.trimIndent()
    }

    // Planen reglene konvergerte til, og reglene som ble kjørt på veien dit.
    private data class Stabilt(
        val plan: Produksjonsplan,
        val kjørteRegler: Set<Regel<*>>,
    )

    private companion object {
        private val logger = KotlinLogging.logger { }
    }
}
