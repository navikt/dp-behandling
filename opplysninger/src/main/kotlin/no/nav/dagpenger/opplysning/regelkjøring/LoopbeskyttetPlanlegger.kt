package no.nav.dagpenger.opplysning.regelkjøring

internal class PlanKonvergerteIkkeException(
    val plan: Produksjonsplan,
    val historikk: List<Produksjonsplan>,
) : RuntimeException("Planlegger samme plan som forrige gang")

// Har tilstand (forrige plan), så det må lages én per prøvingsdato.
internal class LoopbeskyttetPlanlegger(
    private val planlegger: Planlegger,
) : Planlegger {
    private var forrige: Produksjonsplan? = null
    private val historikk = mutableListOf<Produksjonsplan>()

    override fun planlegg(): Produksjonsplan {
        val plan = planlegger.planlegg()

        if (plan.intern.toSet() == forrige?.intern?.toSet()) throw PlanKonvergerteIkkeException(plan, historikk.toList())

        forrige?.let(historikk::add)
        forrige = plan
        return plan
    }
}
