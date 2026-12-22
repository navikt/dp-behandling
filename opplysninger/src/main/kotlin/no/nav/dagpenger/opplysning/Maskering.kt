package no.nav.dagpenger.opplysning

/**
 * Plugin som lar en prosess skjule arvede opplysninger uten å skrive noe. Maskeringen utledes av prosessen hver gang
 * behandlingen lastes, og trenger derfor ikke lagres. Når den ikke lenger gjelder, brukes den vanlige utflatingen.
 */
interface Maskering {
    /** Typer maskeringen leser fra. Endres disse, løses de maskerte typene opp på nytt. */
    val leserFra: Set<Opplysningstype<*>>

    fun gjelderFor(type: Opplysningstype<*>): Boolean

    /** Returnerer de arvede opplysningene av [type] som skal være synlige. */
    fun maskerArvede(
        type: Opplysningstype<*>,
        arvede: List<Opplysning<*>>,
        kilde: Kilde,
    ): List<Opplysning<*>>

    interface Kilde {
        fun <T : Any> gjeldende(type: Opplysningstype<T>): List<Opplysning<T>>

        fun <T : Any> gjeldendeEgne(type: Opplysningstype<T>): List<Opplysning<T>>

        /** Opplysninger arvet fra forrige behandling, før maskering. */
        fun <T : Any> arvede(type: Opplysningstype<T>): List<Opplysning<T>>
    }
}

/** Klipper bort de delene av arvede opplysninger som dekkes av [perioder]. */
fun List<Opplysning<*>>.skjulPerioder(perioder: List<Gyldighetsperiode>): List<Opplysning<*>> {
    if (perioder.isEmpty()) return this

    return flatMap { opplysning ->
        opplysning.gyldighetsperiode.minus(perioder).map { periode ->
            if (periode == opplysning.gyldighetsperiode) opplysning else opplysning.medGyldighetsperiode(periode)
        }
    }
}
