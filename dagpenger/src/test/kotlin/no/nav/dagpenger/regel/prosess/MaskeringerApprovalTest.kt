package no.nav.dagpenger.regel.prosess

import no.nav.dagpenger.opplysning.ProsessPlugin
import no.nav.dagpenger.regel.RegelverkDagpenger
import org.approvaltests.Approvals
import org.junit.jupiter.api.Test

class MaskeringerApprovalTest {
    @Test
    fun `søknadsopplysninger maskeres ved ny søknad`() = Approvals.verify(maskeringer(SøknadsopplysningerPlugin()))

    @Test
    fun `omgjøring maskerer avslag og ny inntekt`() = Approvals.verify(maskeringer(OmgjøringMaskeringPlugin()))

    private fun maskeringer(plugin: ProsessPlugin): String {
        val alle = RegelverkDagpenger.produserer.sortedBy { it.navn }
        return plugin.maskeringer().joinToString("\n\n") { maskering ->
            val maskerte = alle.filter { maskering.gjelderFor(it) }
            buildString {
                appendLine(maskering::class.simpleName)
                appendLine("Leser fra: ${maskering.leserFra.map { it.navn }.sorted()}")
                appendLine("Maskerer ${maskerte.size} av ${alle.size} opplysninger:")
                maskerte.forEach { appendLine("- ${it.navn}") }
            }.trimEnd()
        }
    }
}
