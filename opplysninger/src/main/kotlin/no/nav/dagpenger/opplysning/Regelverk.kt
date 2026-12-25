package no.nav.dagpenger.opplysning

import no.nav.dagpenger.dag.DAG
import no.nav.dagpenger.dag.Edge
import no.nav.dagpenger.dag.Node
import java.time.LocalDate

@JvmInline
value class RegelverkType(
    val navn: String,
) {
    override fun toString() = navn
}

sealed class Avgjørelse {
    data object Innvilgelse : Avgjørelse() {
        override fun toString() = "Innvilgelse"
    }

    data object Avslag : Avgjørelse() {
        override fun toString() = "Avslag"
    }

    data object Stans : Avgjørelse() {
        override fun toString() = "Stans"
    }

    data object Gjenopptak : Avgjørelse() {
        override fun toString() = "Gjenopptak"
    }

    data object Endring : Avgjørelse() {
        override fun toString() = "Endring"
    }

    data object Uavklart : Avgjørelse() {
        override fun toString() = "Uavklart"
    }

    data object Opphør : Avgjørelse() {
        override fun toString() = "Opphør"
    }
}

fun interface Rettighetsperiodeberegning {
    fun rettighetsperioder(opplysninger: LesbarOpplysninger): List<Rettighetsperiode>
}

fun interface Rettighetsgrunnlagberegning {
    fun rettighetsgrunnlag(opplysninger: LesbarOpplysninger): List<Rettighetsgrunnlagperiode>
}

fun interface Utbetalingsberegning {
    fun utbetalinger(opplysninger: LesbarOpplysninger): List<Utbetaling>
}

fun interface Avgjørelsesberegning {
    fun avgjørelse(opplysninger: LesbarOpplysninger): Avgjørelse
}

interface OpplysningMigrering {
    fun kjørMigreringer(kontekst: Prosesskontekst)
}

class OpplysningMigreringer : OpplysningMigrering {
    private val migreringer: MutableList<Migrering> = mutableListOf()

    constructor(vararg migrering: Migrering) {
        migreringer.addAll(migrering)
    }

    fun registrer(migrering: Migrering) = migreringer.add(migrering)

    /**
     * Kjøres når en behandling lastes fra lagring. En feil i en migrering skal ikke stoppe lastingen,
     * så den logges og de andre migreringene kjører videre.
     */
    override fun kjørMigreringer(kontekst: Prosesskontekst) =
        migreringer.filter { it.skalMigrere(kontekst) }.forEach { migrering ->
            migrering.migrer(kontekst)
        }
}

class Regelverk(
    val navn: RegelverkType,
    private val rettighetsperiodeberegning: Rettighetsperiodeberegning = Rettighetsperiodeberegning { emptyList() },
    private val utbetalingsberegning: Utbetalingsberegning = Utbetalingsberegning { emptyList() },
    private val avgjørelsesberegning: Avgjørelsesberegning = Avgjørelsesberegning { Avgjørelse.Uavklart },
    private val kanOppfriskes: (Opplysningstype<*>) -> Boolean = { false },
    private val opplysningMigrering: OpplysningMigrering = OpplysningMigreringer(),
    vararg regelsett: Regelsett,
    private val rettighetsgrunnlagberegning: Rettighetsgrunnlagberegning = Rettighetsgrunnlagberegning { emptyList() },
) : OpplysningMigrering {
    private val produsent = regelsett.flatMap { rs -> rs.produserer.map { it to rs } }.toMap()
    val produserer = regelsett.flatMap { it.produserer }.toSet()
    val regelsett = regelsett.toList()

    internal fun reglerFor(
        opplysningstype: Opplysningstype<*>,
        forDato: LocalDate = LocalDate.MIN,
    ): List<Any> = regelsettFor(opplysningstype).flatMap { it.regler(forDato) }

    fun produsererAvhengigAv(grunnlag: Opplysningstype<*>) = regelsett.flatMap { it.produsererAvhengigAv(grunnlag) }.toSet()

    fun kvoter() = regelsett.flatMap { it.kvoter }

    fun regelsettAvType(type: RegelsettType) = regelsett.filter { it.type == type }

    fun regelsettFor(opplysningstype: Opplysningstype<*>): Set<Regelsett> {
        val nødvendigeRegelsett = mutableSetOf<Regelsett>()

        traverseOpplysningstyper(opplysningstype) { regelsett ->
            nødvendigeRegelsett.add(regelsett)
        }

        return nødvendigeRegelsett.toSet()
    }

    override fun kjørMigreringer(kontekst: Prosesskontekst) {
        opplysningMigrering.kjørMigreringer(kontekst)
    }

    fun regeltreFor(opplysningstype: Opplysningstype<*>): DAG<Regelsett, String> {
        val edges = mutableSetOf<Edge<Regelsett, String>>()

        traverseOpplysningstyper(opplysningstype) { currentRegelsett ->
            for (avhengighet in currentRegelsett.avhengerAv) {
                val til = produsent[avhengighet] ?: continue
                edges.add(Edge(Node(currentRegelsett.navn, currentRegelsett), Node(til.navn, til), "avhenger av"))
            }
        }

        return DAG(edges.toList())
    }

    fun relevanteVilkår(opplysninger: LesbarOpplysninger): List<Regelsett> =
        regelsett
            .filter { it.type == RegelsettType.Vilkår }
            .filter { it.påvirkerResultat(opplysninger) }

    fun relevanteVilkår(
        opplysninger: LesbarOpplysninger,
        påDato: LocalDate,
    ): List<Regelsett> = relevanteVilkår(opplysninger.forDato(påDato))

    fun relevanteFastsettelser(opplysninger: LesbarOpplysninger): List<Regelsett> =
        regelsett
            .filter { it.type == RegelsettType.Fastsettelse }
            .filter { it.påvirkerResultat(opplysninger) }

    fun rettighetsperioder(opplysninger: LesbarOpplysninger) = rettighetsperiodeberegning.rettighetsperioder(opplysninger)

    fun rettighetsgrunnlag(opplysninger: LesbarOpplysninger) = rettighetsgrunnlagberegning.rettighetsgrunnlag(opplysninger)

    fun utbetalinger(opplysninger: LesbarOpplysninger) = utbetalingsberegning.utbetalinger(opplysninger)

    fun avgjørelse(opplysninger: LesbarOpplysninger) = avgjørelsesberegning.avgjørelse(opplysninger)

    val vilkårsopplysninger by lazy {
        regelsett
            .filter { regelsett -> regelsett.type == RegelsettType.Vilkår }
            .flatMap { it.betingelser }
    }

    // Bruker Breadth-First Search (BFS) til å traversere regelsettene
    private fun traverseOpplysningstyper(
        start: Opplysningstype<*>,
        block: (Regelsett) -> Unit,
    ) {
        val visited = mutableSetOf<Opplysningstype<*>>()
        val queue = ArrayDeque<Opplysningstype<*>>()
        queue.add(start)

        while (queue.isNotEmpty()) {
            val gjeldendeOpplysningstype = queue.removeFirst()
            val produseresAv = produsent[gjeldendeOpplysningstype] ?: continue

            if (visited.add(gjeldendeOpplysningstype)) {
                block(produseresAv)
                queue.addAll(produseresAv.avhengerAv)
            }
        }
    }

    fun kanOppfriske(opplysningstype: Opplysningstype<*>): Boolean = kanOppfriskes(opplysningstype)
}

data class Rettighetsperiode(
    val fraOgMed: LocalDate,
    val tilOgMed: LocalDate,
    val harRett: Boolean,
    val endret: Boolean,
    // harRett-verdien til perioden denne erstatter, om noen (null om perioden ikke erstatter noe).
    // Brukes til to formål:
    // 1) Skille en reell (men kalendermessig skjult) gjenopptak fra en ren videreføring, når perioden
    //    opphever en tidligere kjent stans (erstatterHarRett == false) - se harReeltOppholdEtter.
    // 2) Avgjøre forrige tilstand når en tidligere periode er fullstendig omgjort/restatert i samme
    //    behandling (samme fraOgMed, men f.eks. kortere varighet) - da overlever ingen arvet (uendret)
    //    periode å sammenligne med.
    val erstatterHarRett: Boolean? = null,
) : Comparable<Rettighetsperiode> {
    override fun compareTo(other: Rettighetsperiode): Int = fraOgMed.compareTo(other.fraOgMed)
}

/**
 * Hva retten bygger på. Hvilke grunnlag som finnes bestemmes av hvert enkelt regelverk,
 * som implementerer dette grensesnittet (typisk som en enum).
 */
interface Rettighetsgrunnlag {
    val navn: String
}

/**
 * Perioden et rettighetsgrunnlag gjelder for. Grunnlagene har sine egne perioder, som ikke trenger å
 * følge grensene til [Rettighetsperiode]: flere kan gjelde samtidig, og de kan starte og slutte midt i en rettighetsperiode.
 */
data class Rettighetsgrunnlagperiode(
    val grunnlag: Rettighetsgrunnlag,
    val fraOgMed: LocalDate,
    val tilOgMed: LocalDate,
    val endret: Boolean,
)

data class Utbetaling(
    val meldeperiode: String,
    val dato: LocalDate,
    val sats: Int,
    val utbetaling: Int,
    val endret: Boolean,
    val ytelsestype: Ytelsestype,
)

@JvmInline
value class Ytelsestype(
    val navn: String,
)
