package no.nav.dagpenger.regel.prosess

import no.nav.dagpenger.opplysning.Forbrukstype.Rettighet
import no.nav.dagpenger.opplysning.KvoteDefinisjon
import no.nav.dagpenger.opplysning.LesbarOpplysninger
import no.nav.dagpenger.opplysning.sanksjonerSortert
import no.nav.dagpenger.regel.Kvotetelling
import no.nav.dagpenger.regel.Kvotetellingsresultat
import no.nav.dagpenger.regel.regelsett.beregning.Beregningresultat.Beregningsdag
import java.time.LocalDate

internal fun KvoteDefinisjon.tell(
    opplysninger: LesbarOpplysninger,
    fraOgMed: LocalDate,
    dager: List<LocalDate>,
    beregningsdager: List<Beregningsdag>,
): Kvotetellingsresultat =
    Kvotetelling.tell(
        tildeltKapasitetOppslag(opplysninger),
        forrigeForbruk(opplysninger, fraOgMed),
        dager,
        beregningsdager,
    )

internal class Kvoteteller private constructor(
    private val kvoter: List<KvoteDefinisjon>,
    private val beregningsdager: List<Beregningsdag>,
    private val rettighetsdager: List<LocalDate>,
    private val sanksjonsdager: List<LocalDate>,
) {
    constructor(kvoter: List<KvoteDefinisjon>, beregningsdager: List<Beregningsdag>) : this(
        kvoter,
        beregningsdager,
        rettighetsdager = beregningsdager.map { it.dag.dato },
        sanksjonsdager = beregningsdager.filter { it.avviklerSanksjon }.map { it.dag.dato }.sorted(),
    )

    fun beregn(
        opplysninger: LesbarOpplysninger,
        fraOgMed: LocalDate,
    ): Map<KvoteDefinisjon, Kvotetellingsresultat> =
        fordelDagerPåKvoter(opplysninger, fraOgMed).mapValues { (kvote, telledager) ->
            kvote.tell(opplysninger, fraOgMed, telledager, beregningsdager)
        }

    private fun fordelDagerPåKvoter(
        opplysninger: LesbarOpplysninger,
        fraOgMed: LocalDate,
    ): Map<KvoteDefinisjon, List<LocalDate>> {
        val rettigheter =
            kvoter
                .filter { it.teller(Rettighet) }
                .associateWith { kvotedefinisjon ->
                    rettighetsdager
                        .filter {
                            opplysninger.forDato(it).finnNullableOpplysning(kvotedefinisjon.tellesNår)?.verdi ?: false
                        }
                }

        // Alle kvoter som teller sanksjon må telle i rekkefølge
        val sanksjoner = sanksjonsdagerPerSanksjon(opplysninger, fraOgMed)

        return rettigheter + sanksjoner
    }

    private fun sanksjonsdagerPerSanksjon(
        opplysninger: LesbarOpplysninger,
        fraOgMed: LocalDate,
    ): Map<KvoteDefinisjon, List<LocalDate>> {
        val kø = ArrayDeque(sanksjonsdager)
        // Kapasiteten kan først gjelde midt i meldeperioden, f.eks. når sanksjonen ilegges senere
        val kapasitetFra = sanksjonsdager.firstOrNull() ?: fraOgMed
        return kvoter
            .sanksjonerSortert(opplysninger)
            .associateWith { kvote ->
                val kapasitet = kvote.gjenståendeVed(opplysninger, fraOgMed, kapasitetFra)
                kø.trekk(minOf(kapasitet, kø.size))
            }
    }

    private fun <T> ArrayDeque<T>.trekk(antall: Int): List<T> = (1..antall).map { removeFirst() }
}
