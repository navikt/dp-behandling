package no.nav.dagpenger.opplysning.regelkjøring

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import no.nav.dagpenger.opplysning.TestOpplysningstyper.a
import no.nav.dagpenger.opplysning.TestOpplysningstyper.b
import no.nav.dagpenger.opplysning.dsl.vilkår
import no.nav.dagpenger.opplysning.regel.enAv
import no.nav.dagpenger.opplysning.regel.innhentes
import org.junit.jupiter.api.Test

class LoopbeskyttetPlanleggerTest {
    private val regelsett =
        vilkår("regelsett") {
            regel(a) { innhentes }
            regel(b) { enAv(a) }
        }
    private val regelA = regelsett.regler().first { it.produserer == a }
    private val regelB = regelsett.regler().first { it.produserer == b }

    private val planMedB = Produksjonsplan(ekstern = emptySet(), intern = listOf(regelB))
    private val tomPlan = Produksjonsplan(ekstern = emptySet(), intern = emptyList())

    private fun planlegger(vararg planer: Produksjonsplan): Planlegger {
        val køen = planer.toMutableList()
        return LoopbeskyttetPlanlegger(
            object : Planlegger {
                override fun planlegg() = køen.removeFirst()
            },
        )
    }

    @Test
    fun `første plan kan aldri trigge loop`() {
        planlegger(planMedB).planlegg() shouldBe planMedB
    }

    @Test
    fun `ulike interne planer slipper gjennom`() {
        val planlegger = planlegger(planMedB, tomPlan)

        planlegger.planlegg() shouldBe planMedB
        planlegger.planlegg() shouldBe tomPlan
    }

    @Test
    fun `samme interne plan to ganger på rad er en loop`() {
        val planlegger = planlegger(planMedB, planMedB)
        planlegger.planlegg()

        val feil = shouldThrow<PlanKonvergerteIkkeException> { planlegger.planlegg() }

        feil.plan shouldBe planMedB
    }

    @Test
    fun `ekstern del av planen påvirker ikke loopdeteksjonen`() {
        val planlegger =
            planlegger(
                Produksjonsplan(ekstern = setOf(regelA), intern = listOf(regelB)),
                Produksjonsplan(ekstern = emptySet(), intern = listOf(regelB)),
            )
        planlegger.planlegg()

        shouldThrow<PlanKonvergerteIkkeException> { planlegger.planlegg() }
    }

    @Test
    fun `historikken inneholder tidligere planer, men ikke den som feilet`() {
        val førstePlan = Produksjonsplan(ekstern = setOf(regelA), intern = emptyList())
        val planlegger = planlegger(førstePlan, planMedB, planMedB)
        planlegger.planlegg()
        planlegger.planlegg()

        val feil = shouldThrow<PlanKonvergerteIkkeException> { planlegger.planlegg() }

        feil.historikk shouldContainExactly listOf(førstePlan)
    }
}
