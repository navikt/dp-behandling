package no.nav.dagpenger.scenario.assertions

import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.shouldBe
import java.time.LocalDate

/** Verdien som gjelder på datoen. Feiler om ingen eller flere perioder dekker datoen. */
internal fun List<Opplysningsperiode>.entydigVerdiPå(dato: LocalDate): Any {
    shouldNotBeEmpty()
    val dekkende =
        filter { (it.gyldigFraOgMed ?: LocalDate.MIN) <= dato && dato <= (it.gyldigTilOgMed ?: LocalDate.MAX) }
    withClue("Forventet nøyaktig én periode som dekker $dato, men fant $dekkende") { dekkende.size shouldBe 1 }
    return dekkende.single().verdi.verdi
}
