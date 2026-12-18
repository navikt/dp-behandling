package no.nav.dagpenger.opplysning

import java.time.LocalDate
import java.util.UUID

// Sporer hvilke opplysninger som har vært i bruk
class LesbarOpplysningerMedLogg(
    private val opplysninger: LesbarOpplysninger,
) : LesbarOpplysninger {
    private val oppslag = mutableListOf<Opplysning<*>>()

    override val id get() = opplysninger.id

    // Alle opplysninger som har blitt slått opp, uten duplikater
    val brukteOpplysninger: List<Opplysning<*>>
        get() = oppslag.distinctBy { it.id }

    override fun <T : Any> finnOpplysning(opplysningstype: Opplysningstype<T>) =
        opplysninger.finnOpplysning(opplysningstype).apply {
            oppslag.add(this)
        }

    override fun <T : Any> finnOpplysning(
        opplysningstype: Opplysningstype<T>,
        gjelderFor: LocalDate,
    ) = opplysninger.finnOpplysning(opplysningstype, gjelderFor).apply {
        oppslag.add(this)
    }

    override fun <T : Any> finnNullableOpplysning(opplysningstype: Opplysningstype<T>): Opplysning<T>? =
        opplysninger.finnNullableOpplysning(opplysningstype)?.apply {
            oppslag.add(this)
        }

    override fun finnOpplysning(opplysningId: UUID) =
        opplysninger.finnOpplysning(opplysningId).apply {
            oppslag.add(this)
        }

    override fun <T : Any> har(opplysningstype: Opplysningstype<T>) =
        opplysninger.har(opplysningstype).also { harOpplysning ->
            if (harOpplysning) {
                oppslag.add(opplysninger.finnOpplysning(opplysningstype))
            }
        }

    override fun <T : Any> har(
        opplysningstype: Opplysningstype<T>,
        gjelderFor: LocalDate,
    ) = opplysninger.har(opplysningstype, gjelderFor).also { harOpplysning ->
        if (harOpplysning) {
            oppslag.add(opplysninger.finnOpplysning(opplysningstype, gjelderFor))
        }
    }

    override fun erSann(opplysningstype: Opplysningstype<Boolean>) =
        opplysninger.erSann(opplysningstype).also {
            if (opplysninger.har(opplysningstype)) {
                oppslag.add(opplysninger.finnOpplysning(opplysningstype))
            }
        }

    override fun erSann(
        opplysningstype: Opplysningstype<Boolean>,
        gjelderFor: LocalDate,
    ) = opplysninger.erSann(opplysningstype, gjelderFor).also {
        if (opplysninger.har(opplysningstype, gjelderFor)) {
            oppslag.add(opplysninger.finnOpplysning(opplysningstype, gjelderFor))
        }
    }

    override fun finnFlere(opplysningstyper: Collection<Opplysningstype<*>>) = TODO("Not yet implemented")

    override fun <T : Any> finnAlle(opplysningstyper: List<Opplysningstype<T>>) = TODO("Not yet implemented")

    override fun <T : Any> finnAlle(opplysningstype: Opplysningstype<T>) =
        opplysninger.finnAlle(opplysningstype).also { oppslag.addAll(it) }

    override fun <T : Any> finnAlleUavhengigAvDato(opplysningstype: Opplysningstype<T>) =
        opplysninger.finnAlleUavhengigAvDato(opplysningstype).also { oppslag.addAll(it) }

    override fun erErstattet(opplysninger: List<Opplysning<*>>) = TODO("Not yet implemented")

    override fun erEgen(opplysning: Opplysning<*>) = opplysninger.erEgen(opplysning)

    override val kunEgne: LesbarOpplysninger get() = TODO("Not yet implemented")

    override fun somListe(filter: LesbarOpplysninger.Filter) = TODO("Not yet implemented")

    override fun forDato(gjelderFor: LocalDate) = TODO()
}
