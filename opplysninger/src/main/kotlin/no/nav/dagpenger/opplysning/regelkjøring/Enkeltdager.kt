package no.nav.dagpenger.opplysning.regelkjøring

import java.time.LocalDate

class Enkeltdager(
    private val datoer: Collection<LocalDate>,
) : Prøvingsdatoer {
    constructor(vararg dato: LocalDate) : this(dato.toList())

    override fun iterator() = datoer.iterator()
}
