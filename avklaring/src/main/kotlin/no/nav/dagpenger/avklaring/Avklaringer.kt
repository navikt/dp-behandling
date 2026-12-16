package no.nav.dagpenger.avklaring

import no.nav.dagpenger.opplysning.IKontrollpunkt
import no.nav.dagpenger.opplysning.IKontrollpunkt.Kontrollresultat.KreverAvklaring
import no.nav.dagpenger.opplysning.Kilde
import no.nav.dagpenger.opplysning.LesbarOpplysninger
import no.nav.dagpenger.opplysning.Saksbehandlerkilde
import no.nav.dagpenger.opplysning.regelkjøring.RegelkjøringObserver
import no.nav.dagpenger.opplysning.regelkjøring.Regelkjøringsrapport
import java.util.UUID

class Avklaringer(
    private val kontrollpunkter: List<IKontrollpunkt>,
    avklaringer: List<Avklaring> = emptyList(),
) : RegelkjøringObserver {
    internal val avklaringer = avklaringer.toMutableSet()

    fun avklaringer() = avklaringer

    fun måAvklares() = avklaringer.filter { it.måAvklares() }

    fun leggTil(avklaring: Avklaring) = avklaringer.add(avklaring)

    override fun evaluert(
        rapport: Regelkjøringsrapport,
        alleOpplysninger: LesbarOpplysninger,
        aktiveOpplysninger: LesbarOpplysninger,
    ) {
        vurderAvklaringer(alleOpplysninger, aktiveOpplysninger)
    }

    fun gjenåpne(avklaringId: UUID): Boolean = avklaringer.find { it.id == avklaringId }?.gjenåpne() ?: false

    fun avklar(
        avklaringId: UUID,
        kilde: Kilde,
    ): Boolean = avklaringer.find { it.id == avklaringId }?.avklar(kilde) ?: false

    fun kvitter(
        avklaringId: UUID,
        kilde: Saksbehandlerkilde,
        begrunnelse: String,
    ): Boolean = avklaringer.find { it.id == avklaringId }?.kvitter(kilde, begrunnelse) ?: false

    private fun vurderAvklaringer(
        alleOpplysninger: LesbarOpplysninger,
        aktiveOpplysninger: LesbarOpplysninger,
    ): List<Avklaring> {
        val aktiveAvklaringer: List<KreverAvklaring> =
            kontrollpunkter
                .map { it.evaluer(alleOpplysninger, aktiveOpplysninger) }
                .filterIsInstance<KreverAvklaring>()
                .groupBy { it.avklaringkode }
                .map { (_, treff) -> treff.slåSammen() }

        // Avbryt alle avklaringer som ikke lenger er aktive
        avklaringer
            .filter { it.måAvklares() && !aktiveAvklaringer.any { aktiv -> aktiv.avklaringkode == it.kode } }
            .filter { it.kode.kanAvbrytes }
            .forEach { it.avbryt() }

        // Gjenåpne avklaringer som er aktive igjen, men har blitt avbrutt tidligere
        // Avklaringer som er kvittert skal ikke gjenåpnes
        aktiveAvklaringer
            .mapNotNull { aktiv ->
                avklaringer
                    .find { eksisterendeAvklaring ->
                        eksisterendeAvklaring.kode == aktiv.avklaringkode &&
                            eksisterendeAvklaring.erAvbrutt() &&
                            eksisterendeAvklaring.sistEndret.isBefore(aktiv.sisteOpplysning)
                    }?.let { it to aktiv }
            }.forEach { (avklaring, aktiv) -> avklaring.gjenåpne(aktiv.opplysningIder) }

        // Legg til nye avklaringer
        avklaringer.addAll(aktiveAvklaringer.map { Avklaring(it.avklaringkode, it.opplysningIder) })

        return avklaringer.toList()
    }

    // Flere kontrollpunkter kan i teorien kreve avklaring med samme kode. Slå sammen slik at ingen
    // opplysninger som bidro til avklaringen går tapt, siden avklaringer kun holdes én gang per kode.
    private fun List<KreverAvklaring>.slåSammen(): KreverAvklaring =
        reduce { a, b -> a.copy(opplysninger = (a.opplysninger + b.opplysninger).distinctBy { it.id }) }
}
