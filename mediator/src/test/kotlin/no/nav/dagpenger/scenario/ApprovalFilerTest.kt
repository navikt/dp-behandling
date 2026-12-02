package no.nav.dagpenger.scenario

import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldBeEmpty
import org.junit.jupiter.api.Test
import java.io.File

class ApprovalFilerTest {
    private val testRoot = File("src/test")
    private val kotlinRoot = File(testRoot, "kotlin")
    private val resourceRoot = File(testRoot, "resources")

    private val approvalFil = Regex("""^(.+?)\.(.+)\.(approved|received)\.txt$""")
    private val testFunksjon = Regex("""fun\s+(?:`([^`]+)`|(\w+))\s*\(""")

    @Test
    fun `det finnes ingen approval-filer uten tilhørende test`() {
        val kildefiler = kotlinRoot.walkTopDown().filter { it.extension == "kt" }.toList()

        val testnavnPerKlasse =
            kildefiler.associate { fil ->
                fil.nameWithoutExtension to
                    testFunksjon
                        .findAll(fil.readText())
                        .map { it.groupValues[1].ifEmpty { it.groupValues[2] } }
                        .toSet()
            }

        val foreldreløse =
            resourceRoot
                .walkTopDown()
                .filter { it.isFile }
                .mapNotNull { fil -> approvalFil.matchEntire(fil.name)?.let { fil to it.groupValues } }
                .filter { (_, deler) -> deler[2] !in testnavnPerKlasse[deler[1]].orEmpty() }
                .map { (fil, _) -> fil.canonicalPath }
                .sorted()
                .toList()

        withClue("Approval-filer uten tilhørende test:\n${foreldreløse.joinToString("\n")}\n") {
            foreldreløse.shouldBeEmpty()
        }
    }
}
