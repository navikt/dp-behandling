package no.nav.dagpenger.opplysning

import io.github.oshai.kotlinlogging.KotlinLogging
import io.opentelemetry.api.GlobalOpenTelemetry
import no.nav.dagpenger.aktivitetslogg.Aktivitetskontekst
import no.nav.dagpenger.aktivitetslogg.Aktivitetslogg
import no.nav.dagpenger.aktivitetslogg.IAktivitetslogg
import no.nav.dagpenger.aktivitetslogg.SpesifikkKontekst
import no.nav.dagpenger.opplysning.regel.Regel
import no.nav.dagpenger.opplysning.regelkjøring.Regelkjøring
import java.time.LocalDate

abstract class Forretningsprosess(
    val regelverk: Regelverk,
) : OpplysningMigrering {
    private val plugins: MutableList<ProsessPlugin> = mutableListOf()

    val navn: String get() = this.javaClass.simpleName

    abstract fun regelkjøring(opplysninger: Opplysninger): Regelkjøring

    abstract fun virkningsdato(opplysninger: LesbarOpplysninger): LocalDate

    open fun ønsketResultat(opplysninger: LesbarOpplysninger): Set<Opplysningstype<*>> =
        regelverk.regelsett.filter { it.skalKjøres(opplysninger) }.flatMapTo(mutableSetOf()) {
            it.ønsketInformasjon
        }

    open fun kontrollpunkter(): List<IKontrollpunkt> = emptyList()

    open fun kreverTotrinnskontroll(opplysninger: LesbarOpplysninger): Boolean = false

    open fun rettighetsperioder(opplysninger: LesbarOpplysninger) = regelverk.rettighetsperioder(opplysninger)

    open fun kanOppfriske(
        opplysninger: LesbarOpplysninger,
        opplysningstype: Opplysningstype<*>,
    ) = regelverk.kanOppfriske(opplysningstype) && opplysninger.kunEgne.har(opplysningstype)

    fun regelsett() = regelverk.regelsett

    fun gjeldendeRegler(regelverksdato: LocalDate): Set<Regel<*>> = regelsett().flatMap { it.regler(regelverksdato) }.toSet()

    fun kanLeggeTil(
        opplysninger: Opplysninger,
        opplysningstype: Opplysningstype<*>,
        påDato: LocalDate?,
    ): Boolean {
        if (påDato == null || påDato == LocalDate.MIN) return true
        val produserende = regelsett().single { it.produserer.contains(opplysningstype) }
        val forDato = opplysninger.forDato(påDato)

        val regelsettKanKjøres = produserende.skalKjøres(forDato)
        val kanEndreEksisterende = forDato.har(opplysningstype) || erMaskert(opplysninger, produserende, opplysningstype, påDato)

        return regelsettKanKjøres || kanEndreEksisterende
    }

    // Maskerte opplysninger finnes fortsatt som rådata, og kan korrigeres selv om regelsettet er avskrudd
    private fun erMaskert(
        opplysninger: Opplysninger,
        regelsett: Regelsett,
        opplysningstype: Opplysningstype<*>,
        påDato: LocalDate,
    ) = regelsett.aktivOpplysning != null &&
        opplysninger.alleRå().any { it.opplysningstype == opplysningstype && it.gyldighetsperiode.inneholder(påDato) }

    fun registrer(handler: ProsessPlugin) = plugins.add(handler)

    fun maskeringer(): List<Maskering> = plugins.flatMap { it.maskeringer() }

    override fun kjørMigreringer(kontekst: Prosesskontekst) {
        tracer.medSpan("forretningsprosess.kjørMigreringer", mapOf("prosess" to navn)) {
            try {
                regelverk.kjørMigreringer(kontekst)
            } catch (e: Exception) {
                logger.error(e) { "Feil i kjøring av migreringer" }
            }
        }
    }

    fun kjørUnderOpprettelse(kontekst: Prosesskontekst) =
        tracer.medSpan("forretningsprosess.kjørUnderOpprettelse", mapOf("prosess" to navn)) {
            plugins.forEach { it.underOpprettelse(kontekst) }
        }

    fun kjørEtterRegelkjøring(kontekst: Prosesskontekst) =
        tracer.medSpan("forretningsprosess.kjørEtterRegelkjøring", mapOf("prosess" to navn)) {
            plugins.forEach { it.etterRegelkjøring(kontekst) }
        }

    fun kjørRegelkjøringFerdig(kontekst: Prosesskontekst) =
        tracer.medSpan("forretningsprosess.kjørRegelkjøringFerdig", mapOf("prosess" to navn)) {
            plugins.forEach { it.regelkjøringFerdig(kontekst) }
        }

    open fun produsenter(
        regelverksdato: LocalDate,
        opplysningerPåPrøvingsdato: LesbarOpplysninger,
    ): Map<Opplysningstype<out Any>, Regel<*>> =
        regelverk.regelsett
            .filter { it.skalKjøres(opplysningerPåPrøvingsdato) }
            .filter { skalRevurderes(it, opplysningerPåPrøvingsdato) }
            .flatMap { it.regler(regelverksdato) }
            .associateBy { it.produserer }

    // Prosesser kan kreve ny vurdering av et regelsett som regelsettet selv mener er ferdig vurdert
    protected open fun skalRevurderes(
        regelsett: Regelsett,
        opplysninger: LesbarOpplysninger,
    ) = regelsett.skalRevurderes(opplysninger)

    private companion object {
        private val logger = KotlinLogging.logger {}
        private val tracer = GlobalOpenTelemetry.getTracer(Forretningsprosess::class.java.name)
    }
}

interface ProsessPlugin : Aktivitetskontekst {
    /** Maskeringer som gjelder så lenge behandlingen kjører under denne prosessen. Utledes på nytt hver gang behandlingen lastes. */
    fun maskeringer(): List<Maskering> = emptyList()

    fun underOpprettelse(kontekst: Prosesskontekst) {}

    fun etterRegelkjøring(kontekst: Prosesskontekst) {}

    fun regelkjøringFerdig(kontekst: Prosesskontekst) {}
}

/**
 * Retter opp opplysninger i behandlinger som ble laget før en endring i regelverket eller modellen.
 * Kjøres hver gang en behandling lastes, så en migrering må være idempotent og bare legge til opplysninger.
 */
interface Migrering {
    val navn: String get() = this.javaClass.simpleName

    fun migrer(kontekst: Prosesskontekst)

    fun skalMigrere(kontekst: Prosesskontekst): Boolean
}

data class Prosesskontekst(
    val opplysninger: Opplysninger,
    private val aktivitetslogg: IAktivitetslogg = Aktivitetslogg(),
) : Aktivitetskontekst,
    IAktivitetslogg by aktivitetslogg {
    init {
        aktivitetslogg.kontekst(this)
    }

    private val rekjøringshistorikk = mutableListOf<Historikkpost>()

    private val rekjøringer get() = rekjøringshistorikk.filterIsInstance<Historikkpost.Rekjøring>()

    val kreverRekjøring: Boolean get() = rekjøringshistorikk.lastOrNull() is Historikkpost.Rekjøring

    val antallRekjøringerRunder: Int get() = rekjøringer.map { it.runde }.distinct().size

    val rekjøringerPerÅrsak: Map<String, Int> get() = rekjøringer.groupingBy { it.årsak }.eachCount()

    fun startNyRunde() {
        check(antallRekjøringerRunder <= MAKS_REKJØRINGER) {
            val årsaker = rekjøringerPerÅrsak.toSortedMap().entries.joinToString { "${it.key}=${it.value}" }
            "Fanget i uendelig løkke: Regler og plugins blir aldri enige. Rekjøringsårsaker: $årsaker"
        }
        rekjøringshistorikk.add(Historikkpost.Startet)
    }

    fun beOmRekjøring(årsak: String) {
        val runde = rekjøringshistorikk.count { it is Historikkpost.Startet }
        val post = Historikkpost.Rekjøring(runde, årsak)
        if (post in rekjøringshistorikk) return

        rekjøringshistorikk.add(post)
        val antall = rekjøringerPerÅrsak.getValue(årsak)
        info("$årsak har bedt om rekjøring $antall ganger.")
    }

    override fun toSpesifikkKontekst(): SpesifikkKontekst =
        SpesifikkKontekst(
            "Prosesskontekst",
        )

    private companion object {
        const val MAKS_REKJØRINGER = 10
    }

    private sealed interface Historikkpost {
        data object Startet : Historikkpost

        data class Rekjøring(
            val runde: Int,
            val årsak: String,
        ) : Historikkpost
    }
}

class Prosessregister {
    private val forretningsprosesser = mutableMapOf<String, Forretningsprosess>()

    fun registrer(forretningsprosess: Forretningsprosess) {
        forretningsprosesser[forretningsprosess.navn] = forretningsprosess
    }

    fun opprett(string: String): Forretningsprosess =
        forretningsprosesser[string] ?: throw IllegalArgumentException("Ukjent forretningsprosess: $string")
}
