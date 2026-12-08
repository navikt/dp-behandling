package no.nav.dagpenger.mediator.api

import io.kotest.matchers.shouldBe
import no.nav.dagpenger.api.behandling.models.SakStatusDTO
import no.nav.dagpenger.mediator.objectMapper
import org.junit.jupiter.api.Test

class SakStatusSerialiseringTest {
    @Test
    fun `felter uten verdi droppes fra JSON, de er ikke null`() {
        val json = objectMapper.readTree(objectMapper.writeValueAsString(SakStatusDTO(harLøpendeRett = false)))

        json.propertyNames().asSequence().toSet() shouldBe setOf("harLøpendeRett")
    }

    @Test
    fun `felter med verdi tas med, også false og 0`() {
        val status =
            SakStatusDTO(
                harLøpendeRett = true,
                gjenståendeDager = 0,
                gjenståendeSanksjonsdager = 3,
                gjenståendeBortfallsdager = 0,
                antallStønadsuker = 104,
                fastsattArbeidstidPerUke = 37.5,
                antallBarnSomGirRettTilBarnetillegg = 2,
                underUtdanningEllerOpplæring = false,
            )

        val json = objectMapper.readTree(objectMapper.writeValueAsString(status))

        json["gjenståendeDager"].asInt() shouldBe 0
        json["gjenståendeSanksjonsdager"].asInt() shouldBe 3
        json["gjenståendeBortfallsdager"].asInt() shouldBe 0
        json["antallStønadsuker"].asInt() shouldBe 104
        json["fastsattArbeidstidPerUke"].asDouble() shouldBe 37.5
        json["antallBarnSomGirRettTilBarnetillegg"].asInt() shouldBe 2
        json["underUtdanningEllerOpplæring"].asBoolean() shouldBe false
        json.has("fraOgMed") shouldBe false
    }
}
