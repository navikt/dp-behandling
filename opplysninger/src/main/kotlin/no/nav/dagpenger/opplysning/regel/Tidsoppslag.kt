package no.nav.dagpenger.opplysning.regel

import no.nav.dagpenger.opplysning.LesbarOpplysninger
import no.nav.dagpenger.opplysning.Opplysningstype
import no.nav.dagpenger.opplysning.Saksbehandlerkilde
import java.time.LocalDate

/**
 * Slår opp verdi på datoen regelkjøringen evaluerer, ikke på en opplysning. Endrer verdien seg
 * mellom to regelkjøringsdatoer produseres en ny opplysning som gjelder fra den datoen, slik at
 * f.eks. satser skifter underveis i en løpende sak uten at saken må berøres proaktivt.
 */
class Tidsoppslag<T : Any> internal constructor(
    produserer: Opplysningstype<T>,
    private val block: (LocalDate) -> T,
) : Regel<T>(produserer) {
    override fun planvalg(opplysninger: LesbarOpplysninger): Planvalg {
        val produkt = opplysninger.finnNullableOpplysning(produserer)
        // Verdier overstyrt av saksbehandler skal ikke skrives over
        if (produkt?.kilde is Saksbehandlerkilde) return Planvalg.UTELAT

        val regelkjøringsdato = opplysninger.gjelderFor ?: return Planvalg.UTELAT
        return if (produkt == null || produkt.verdi != block(regelkjøringsdato)) Planvalg.INKLUDER else Planvalg.UTELAT
    }

    override fun kjør(
        opplysninger: LesbarOpplysninger,
        prøvingsdato: LocalDate,
    ): T = block(prøvingsdato)

    override fun toString() = "Slår opp gjeldende verdi for $produserer på regelkjøringsdato"
}

fun <T : Any> Opplysningstype<T>.tidsoppslag(block: (LocalDate) -> T) = Tidsoppslag(this, block)
