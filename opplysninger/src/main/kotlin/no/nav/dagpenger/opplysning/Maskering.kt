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
    }
}
