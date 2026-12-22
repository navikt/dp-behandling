package no.nav.dagpenger.opplysning

/**
 * Holder de gjeldende (overlapp-oppløste) opplysningene per opplysningstype for én
 * [Opplysninger]-instans, og husker hvilke typer som er påvirket av siste mutasjon - slik at
 * bare disse må løses opp på nytt, i stedet for alle typer i behandlingen.
 *
 * Rå kilder er delt i to: [arvedePerType] (fra en tidligere behandling i en revurderingskjede,
 * immutabel etter konstruksjon) og opplysninger lagt til i denne behandlingen ("egne"), som
 * vedlikeholdes inkrementelt via [leggTilEgen]/[fjernEgen].
 *
 * Merk: cachen forutsetter at `id` og `gyldighetsperiode` på en [Opplysning] er immutable -
 * om det noen gang endres, må cachen invalideres eksplisitt.
 */
internal class Opplysningsindeks(
    private val arvedePerType: Map<Opplysningstype<*>, List<Opplysning<*>>>,
    egneVedOppstart: List<Opplysning<*>>,
) {
    private val egnePerType: MutableMap<Opplysningstype<*>, MutableList<Opplysning<*>>> =
        egneVedOppstart.groupByTo(mutableMapOf()) { it.opplysningstype }

    private val egneOpplysninger: MutableSet<Opplysning<*>> = egneVedOppstart.toHashSet()

    // Typer som er maskert av en aktiv-opplysning, slik at de løses opp på nytt når denne endres
    private val maskertAvAktiv = mutableMapOf<Opplysningstype<*>, MutableSet<Opplysningstype<*>>>()

    private val maskeringer = mutableListOf<Maskering>()

    private val gjeldendePerType = mutableMapOf<Opplysningstype<*>, List<Opplysning<*>>>()
    private val gjeldendeEgnePerType = mutableMapOf<Opplysningstype<*>, List<Opplysning<*>>>()

    // To uavhengige dirty-sets: "alle" (arvet+egen) leses på nesten hvert oppslag under
    // regelkjøring, mens "kunEgne" bare trengs av et fåtall kallere (API-mapping, forDato-visning
    // i regelkjøring). Ved å holde dem separate slår vi ikke opp/oppløser kunEgne-varianten for
    // typer ingen faktisk spør om kunEgne for.
    private val påvirkedeTyper: MutableSet<Opplysningstype<*>> = (arvedePerType.keys + egnePerType.keys).toMutableSet()
    private val påvirkedeEgneTyper: MutableSet<Opplysningstype<*>> = egnePerType.keys.toMutableSet()
    private var gjeldendeFlat: List<Opplysning<*>>? = null
    private var gjeldendeEgenFlat: List<Opplysning<*>>? = null

    /** Gjeldende opplysninger av én type, sortert på fraOgMed. Tom liste om typen ikke finnes. */
    @Suppress("UNCHECKED_CAST")
    fun <T : Any> gjeldende(type: Opplysningstype<T>): List<Opplysning<T>> {
        oppfrisk(type)
        return gjeldendePerType[type].orEmpty() as List<Opplysning<T>>
    }

    /** Som [gjeldende], men uten maskering av inaktive perioder. Brukes av de som skriver opplysninger utenfor regelmotoren. */
    @Suppress("UNCHECKED_CAST")
    fun <T : Any> gjeldendeUtenMaskering(type: Opplysningstype<T>): List<Opplysning<T>> =
        løsOppOverlappInnadIType(
            arvedePerType[type].orEmpty() + egnePerType[type].orEmpty().kunSisteHvisKrevd(type),
            type.overlappStrategi,
        ).filterNot { it is Tombstone<*> } as List<Opplysning<T>>

    /** Som [gjeldende], men kun egne (ikke-arvede) opplysninger. */
    @Suppress("UNCHECKED_CAST")
    fun <T : Any> gjeldendeEgne(type: Opplysningstype<T>): List<Opplysning<T>> {
        oppfriskEgen(type)
        return gjeldendeEgnePerType[type].orEmpty() as List<Opplysning<T>>
    }

    /** Alle gjeldende opplysninger på tvers av typer: typer i rekkefølge etter første innsetting, hver type sortert på fraOgMed. */
    val alle: List<Opplysning<*>>
        get() = gjeldendeFlat ?: flatt(gjeldendePerType, ::oppfriskAlle).also { gjeldendeFlat = it }

    /** Som [alle], men kun egne (ikke-arvede) opplysninger. */
    val kunEgne: List<Opplysning<*>>
        get() = gjeldendeEgenFlat ?: flatt(gjeldendeEgnePerType, ::oppfriskAlleEgne).also { gjeldendeEgenFlat = it }

    /** Typer som har minst én gjeldende (synlig) opplysning. */
    fun typerMedGjeldende(): Set<Opplysningstype<*>> {
        oppfriskAlle()
        return gjeldendePerType.keys.toSet()
    }

    fun egneAvType(type: Opplysningstype<*>): List<Opplysning<*>> = egnePerType[type].orEmpty().toList()

    fun installer(maskering: Maskering) {
        maskeringer += maskering
        (arvedePerType.keys + egnePerType.keys).filter(maskering::gjelderFor).forEach(::merkPåvirket)
    }

    fun harEgen(opplysning: Opplysning<*>) = opplysning in egneOpplysninger

    fun leggTilEgen(opplysning: Opplysning<*>) {
        egnePerType.getOrPut(opplysning.opplysningstype) { mutableListOf() }.add(opplysning)
        egneOpplysninger.add(opplysning)
        merkPåvirket(opplysning.opplysningstype)
    }

    fun fjernEgen(opplysning: Opplysning<*>) {
        egnePerType[opplysning.opplysningstype]?.remove(opplysning)
        egneOpplysninger.remove(opplysning)
        merkPåvirket(opplysning.opplysningstype)
    }

    private fun merkPåvirket(type: Opplysningstype<*>) {
        påvirkedeTyper += type
        påvirkedeEgneTyper += type
        gjeldendeFlat = null
        gjeldendeEgenFlat = null
        // Typer som maskeres av denne kan selv være aktiv-opplysning for andre typer
        maskertAvAktiv[type]?.forEach { if (it !in påvirkedeTyper) merkPåvirket(it) }
    }

    private fun flatt(
        kilde: Map<Opplysningstype<*>, List<Opplysning<*>>>,
        oppfriskAlt: () -> Unit,
    ): List<Opplysning<*>> {
        oppfriskAlt()
        return kilde.values.sortedBy { gruppe -> gruppe.minOf { it.id } }.flatten()
    }

    private fun oppfriskAlle() {
        while (påvirkedeTyper.isNotEmpty()) oppfrisk(påvirkedeTyper.first())
    }

    private fun oppfrisk(type: Opplysningstype<*>) {
        if (!påvirkedeTyper.remove(type)) return
        settGjeldende(gjeldendePerType, type, arvedeEtterMaskering(type) + egnePerType[type].orEmpty().kunSisteHvisKrevd(type))
    }

    private fun arvedeEtterMaskering(type: Opplysningstype<*>): List<Opplysning<*>> =
        maskeringer.filter { it.gjelderFor(type) }.fold(arvedePerType[type].orEmpty()) { arvede, maskering ->
            maskering.leserFra.forEach { maskertAvAktiv.getOrPut(it) { mutableSetOf() }.add(type) }
            maskering.maskerArvede(type, arvede, kilde)
        }

    private val kilde =
        object : Maskering.Kilde {
            override fun <T : Any> gjeldende(type: Opplysningstype<T>) = this@Opplysningsindeks.gjeldende(type)

            override fun <T : Any> gjeldendeEgne(type: Opplysningstype<T>) = this@Opplysningsindeks.gjeldendeEgne(type)

            @Suppress("UNCHECKED_CAST")
            override fun <T : Any> arvede(type: Opplysningstype<T>) = arvedePerType[type].orEmpty() as List<Opplysning<T>>
        }

    private fun oppfriskAlleEgne() {
        while (påvirkedeEgneTyper.isNotEmpty()) oppfriskEgen(påvirkedeEgneTyper.first())
    }

    private fun oppfriskEgen(type: Opplysningstype<*>) {
        if (!påvirkedeEgneTyper.remove(type)) return
        settGjeldende(gjeldendeEgnePerType, type, egnePerType[type].orEmpty().kunSisteHvisKrevd(type))
    }

    // KUN_SISTE gjelder kun egne opplysninger; arvede (basertPå) tas alltid med
    private fun List<Opplysning<*>>.kunSisteHvisKrevd(type: Opplysningstype<*>) =
        if (type.overlappStrategi == OverlappStrategi.KUN_SISTE && isNotEmpty()) listOf(maxBy { it.id }) else this

    private fun settGjeldende(
        gjeldende: MutableMap<Opplysningstype<*>, List<Opplysning<*>>>,
        type: Opplysningstype<*>,
        rå: List<Opplysning<*>>,
    ) {
        if (rå.isEmpty()) {
            gjeldende.remove(type)
            return
        }
        val utflatet = løsOppOverlappInnadIType(rå, type.overlappStrategi)
        val synlige = utflatet.filterNot { it is Tombstone<*> }.utenInaktivePerioder(type)
        if (synlige.isEmpty()) gjeldende.remove(type) else gjeldende[type] = synlige
    }

    private fun List<Opplysning<*>>.utenInaktivePerioder(type: Opplysningstype<*>): List<Opplysning<*>> {
        val aktiv = type.maskertAv ?: return this
        maskertAvAktiv.getOrPut(aktiv) { mutableSetOf() }.add(type)
        val inaktive = gjeldende(aktiv).filter { !it.verdi }.map { it.gyldighetsperiode }
        if (inaktive.isEmpty()) return this

        return flatMap { opplysning ->
            opplysning.gyldighetsperiode.minus(inaktive).map { periode ->
                if (periode == opplysning.gyldighetsperiode) opplysning else opplysning.medGyldighetsperiode(periode)
            }
        }
    }

    companion object {
        /**
         * Løser opp overlapp/erstatning/forkorting innad i ÉN opplysningstype. Input må være
         * opplysninger av samme type (typisk en per-type-gruppe). Resultatet er sortert på
         * `gyldighetsperiode.fraOgMed`. Id (innsettingsrekkefølge) avgjør kun hvilke som blir med.
         */
        private fun løsOppOverlappInnadIType(
            gruppe: List<Opplysning<*>>,
            strategi: OverlappStrategi,
        ): List<Opplysning<*>> {
            val dekket = mutableListOf<Gyldighetsperiode>()
            val resultat = mutableListOf<Opplysning<*>>()

            // En revisjon erstatter hele opplysningen den endrer, uavhengig av periode
            val sisteRevisjoner = gruppe.groupBy { it.identitetId }.values.map { rader -> rader.maxBy { it.id } }

            // Nyeste først: en opplysning gjelder kun for de dagene ingen nyere opplysning dekker.
            // Segmentene beholder id-en til opprinnelig opplysning, slik at utledetAv fortsatt peker riktig.
            sisteRevisjoner.sortedByDescending { it.id }.forEach { opplysning ->
                val overlappende = dekket.filter { it.overlapper(opplysning.gyldighetsperiode) }
                val rester = opplysning.gyldighetsperiode.minus(overlappende)
                val synlige =
                    when (strategi) {
                        OverlappStrategi.BEVAR_HØYRE -> rester
                        else -> rester.filter { rest -> overlappende.none { it.erFør(rest) } }
                    }
                synlige.forEach { periode ->
                    resultat.add(if (periode == opplysning.gyldighetsperiode) opplysning else opplysning.medGyldighetsperiode(periode))
                }
                dekket.add(opplysning.gyldighetsperiode)
            }
            resultat.sortBy { it.gyldighetsperiode.fraOgMed }
            return resultat
        }
    }
}
