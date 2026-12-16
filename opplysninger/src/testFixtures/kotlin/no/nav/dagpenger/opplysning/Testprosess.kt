package no.nav.dagpenger.opplysning

import no.nav.dagpenger.opplysning.regelkjøring.Prøvingsperiode
import no.nav.dagpenger.opplysning.regelkjøring.Regelkjøring
import java.time.LocalDate

class Testprosess private constructor(
    val regelsett: List<Regelsett>,
    ønsketResultat: Set<Opplysningstype<*>>? = null,
) : Forretningsprosess(Regelverk(navn = RegelverkType("Regelsettprosess"), regelsett = regelsett.toTypedArray())) {
    // Uten eksplisitt ønske ber testprosessen om alt regelsettene produserer
    val ønsketResultat: Set<Opplysningstype<*>> = ønsketResultat ?: regelsett.flatMapTo(mutableSetOf()) { it.produserer }

    override fun regelkjøring(opplysninger: Opplysninger): Regelkjøring {
        TODO("Not yet implemented")
    }

    override fun kontrollpunkter(): List<IKontrollpunkt> {
        TODO("Not yet implemented")
    }

    override fun kreverTotrinnskontroll(opplysninger: LesbarOpplysninger): Boolean {
        TODO("Not yet implemented")
    }

    override fun virkningsdato(opplysninger: LesbarOpplysninger): LocalDate {
        TODO("Not yet implemented")
    }

    // Testprosessen ignorerer forutsetninger, men må respektere aktivNår siden opplysningene ellers maskeres
    override fun produsenter(
        regelverksdato: LocalDate,
        opplysningerPåPrøvingsdato: LesbarOpplysninger,
    ) = regelsett
        .filter { rs -> rs.aktivOpplysning?.let { opplysningerPåPrøvingsdato.erSann(it) } ?: true }
        .flatMap { it.regler(regelverksdato) }
        .associateBy { it.produserer }

    override fun ønsketResultat(opplysninger: LesbarOpplysninger): Set<Opplysningstype<*>> = ønsketResultat

    companion object {
        fun lagProsess(
            vararg regelsett: Regelsett,
            ønsketResultat: Set<Opplysningstype<*>>? = null,
        ): Forretningsprosess = Testprosess(regelsett.toList(), ønsketResultat)

        fun lagTestprosess(
            regelverksdato: LocalDate,
            opplysninger: Opplysninger,
        ) = lagTestprosess(regelverksdato, opplysninger, null, emptySet())

        fun lagTestprosess(
            regelverksdato: LocalDate,
            opplysninger: Opplysninger,
            vararg regelsett: Regelsett,
        ) = lagTestprosess(regelverksdato, opplysninger, null, regelsett.toList())

        fun lagTestprosess(
            regelverksdato: LocalDate,
            opplysninger: Opplysninger,
            regelsett: Collection<Regelsett>,
        ) = lagTestprosess(regelverksdato, opplysninger, null, regelsett)

        fun lagTestprosess(
            regelverksdato: LocalDate,
            opplysninger: Opplysninger,
            ønsketResultat: Set<Opplysningstype<*>>? = null,
            regelsett: Collection<Regelsett>,
        ): Regelkjøring =
            Regelkjøring(regelverksdato, Prøvingsperiode(regelverksdato), opplysninger, Testprosess(regelsett.toList(), ønsketResultat))
    }
}
