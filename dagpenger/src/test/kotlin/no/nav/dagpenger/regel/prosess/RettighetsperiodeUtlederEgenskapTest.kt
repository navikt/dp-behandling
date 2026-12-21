package no.nav.dagpenger.regel.prosess

import io.kotest.matchers.shouldBe
import no.nav.dagpenger.opplysning.Boolsk
import no.nav.dagpenger.opplysning.Faktum
import no.nav.dagpenger.opplysning.Gyldighetsperiode
import no.nav.dagpenger.opplysning.Opplysning
import no.nav.dagpenger.opplysning.Opplysninger
import no.nav.dagpenger.opplysning.Opplysningstype
import no.nav.dagpenger.opplysning.PeriodisertVerdi
import no.nav.dagpenger.uuid.UUIDv7
import java.time.LocalDate
import kotlin.random.Random
import kotlin.test.Test

// Dedupen i utlederen skal aldri endre hvilken rett som gjelder på en dag, bare hva som markeres som nytt.
class RettighetsperiodeUtlederEgenskapTest {
    private val type = Opplysningstype.boolsk(Opplysningstype.Id(UUIDv7.ny(), Boolsk), "harLøpendeRett")
    private val start = LocalDate.of(2024, 1, 1)
    private val dager = 60

    private fun dato(dag: Int) = start.plusDays(dag.toLong())

    // Sammenhengende segmenter fra `fra`, nabo-segmenter har ulik verdi, og siste er åpent eller lukket
    private fun tilfeldigeSegmenter(
        random: Random,
        fra: Int,
        medHull: Boolean,
    ): List<PeriodisertVerdi<Boolean>> {
        val grenser = (fra + 1 until dager).filter { random.nextInt(8) == 0 }
        val startpunkter = listOf(fra) + grenser
        var verdi = random.nextBoolean()
        val åpentSlutt = !medHull || random.nextBoolean()
        return startpunkter.mapIndexed { i, s ->
            val slutt = startpunkter.getOrNull(i + 1)?.let { dato(it - 1) } ?: if (åpentSlutt) LocalDate.MAX else dato(maxOf(s, dager - 5))
            PeriodisertVerdi(dato(s), slutt, verdi).also { verdi = !verdi }
        }
    }

    private fun effektiv(
        opplysninger: Opplysninger,
        dag: Int,
    ) = opplysninger.forDato(dato(dag)).finnNullableOpplysning(type)?.verdi

    private fun basis(arvet: List<PeriodisertVerdi<Boolean>>): Opplysninger =
        Opplysninger.med(arvet.map { Faktum(type, it.verdi, Gyldighetsperiode(it.fraOgMed, it.tilOgMed)) })

    @Test
    fun `dedup endrer aldri effektiv rett per dag sammenlignet med å overskrive alt`() {
        val random = Random(42)
        repeat(5000) { runde ->
            val arvet = tilfeldigeSegmenter(random, random.nextInt(0, 10), medHull = false)
            val kandidater = tilfeldigeSegmenter(random, random.nextInt(0, 10), medHull = true)

            val eksisterende: List<Opplysning<Boolean>> =
                basis(arvet).alleRå().filterIsInstance<Opplysning<Boolean>>()

            val medDedup = Opplysninger.basertPå(basis(arvet))
            RettighetsperiodeUtleder.utledNyeRettighetsperioder(eksisterende, kandidater).forEach {
                medDedup.leggTil(Faktum(type, it.verdi, it.gyldighetsperiode))
            }

            val overskrivAlt = Opplysninger.basertPå(basis(arvet))
            kandidater.forEach { overskrivAlt.leggTil(Faktum(type, it.verdi, Gyldighetsperiode(it.fraOgMed, it.tilOgMed))) }

            (0 until dager).forEach { dag ->
                withClue("runde $runde dag $dag arvet=$arvet kandidater=$kandidater") {
                    effektiv(medDedup, dag) shouldBe effektiv(overskrivAlt, dag)
                }
            }
        }
    }

    private inline fun withClue(
        clue: String,
        block: () -> Unit,
    ) = io.kotest.assertions.withClue(clue, block)
}
