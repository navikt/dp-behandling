package no.nav.dagpenger.opplysning.regelkjøring

import java.time.LocalDate

data class Prøvingsperiode(
    private val start: LocalDate,
    private val endInclusive: LocalDate,
) : Prøvingsdatoer {
    constructor(dag: LocalDate) : this(dag, dag)

    init {
        require(start != LocalDate.MIN) { "Periode.start kan ikke være LocalDate.MIN" }
        require(start != LocalDate.MAX) { "Periode.start kan ikke være LocalDate.MAX" }
        require(endInclusive != LocalDate.MIN) { "Periode.endInclusive $endInclusive kan ikke være LocalDate.MIN" }
        require(endInclusive != LocalDate.MAX) { "Periode.endInclusive $endInclusive kan ikke være LocalDate.MAX" }
        require(start <= endInclusive) { "Periode.endInclusive $endInclusive kan ikke være før Periode.start $start" }
    }

    override fun iterator() =
        object : Iterator<LocalDate> {
            private var current = start

            override fun hasNext() = current <= endInclusive

            override fun next(): LocalDate = current.apply { current = current.plusDays(1) }
        }
}
