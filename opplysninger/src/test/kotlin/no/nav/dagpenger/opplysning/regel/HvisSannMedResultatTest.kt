package no.nav.dagpenger.opplysning.regel

import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import no.nav.dagpenger.opplysning.Desimaltall
import no.nav.dagpenger.opplysning.Faktum
import no.nav.dagpenger.opplysning.Gyldighetsperiode
import no.nav.dagpenger.opplysning.Hypotese
import no.nav.dagpenger.opplysning.Opplysninger
import no.nav.dagpenger.opplysning.Opplysningstype
import no.nav.dagpenger.opplysning.Penger
import no.nav.dagpenger.opplysning.TestOpplysningstyper.a
import no.nav.dagpenger.opplysning.Testprosess
import no.nav.dagpenger.opplysning.Testprosess.Companion.lagTestprosess
import no.nav.dagpenger.opplysning.dsl.vilkår
import no.nav.dagpenger.opplysning.mai
import no.nav.dagpenger.opplysning.regelkjøring.Plantraverserer
import no.nav.dagpenger.opplysning.regelkjøring.Regelkjøring
import no.nav.dagpenger.opplysning.verdier.Beløp
import no.nav.dagpenger.uuid.UUIDv7
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

internal class HvisSannMedResultatTest {
    private val hvisSannVerdi = Opplysningstype.desimaltall(Opplysningstype.Id(UUIDv7.ny(), Desimaltall), "HvisSannVerdi")
    private val hvisUsannVerdi = Opplysningstype.desimaltall(Opplysningstype.Id(UUIDv7.ny(), Desimaltall), "HvisUsannVerdi")
    private val resultat = Opplysningstype.desimaltall(Opplysningstype.Id(UUIDv7.ny(), Desimaltall), "Resultat")

    private val regelsett =
        vilkår("Test") {
            regel(a) { innhentes }
            regel(hvisSannVerdi) { innhentes }
            regel(hvisUsannVerdi) { innhentes }
            regel(resultat) { hvisSannMedResultat(a, hvisSannVerdi, hvisUsannVerdi) }
        }

    private val opplysninger = Opplysninger()
    private lateinit var regelkjøring: Regelkjøring

    @BeforeEach
    fun setup() {
        regelkjøring = Testprosess.lagTestprosess(23.mai(2024), opplysninger = opplysninger, regelsett)
    }

    @Test
    fun `returnerer hvisSann-verdi når sjekk er true`() {
        opplysninger.leggTil(Faktum(a, true))
        opplysninger.leggTil(Faktum(hvisSannVerdi, 100.0))
        opplysninger.leggTil(Faktum(hvisUsannVerdi, 50.0))
        regelkjøring.evaluer()

        opplysninger.finnOpplysning(resultat).verdi shouldBe 100.0
    }

    @Test
    fun `returnerer hvisUsann-verdi når sjekk er false`() {
        opplysninger.leggTil(Faktum(a, false))
        opplysninger.leggTil(Faktum(hvisSannVerdi, 100.0))
        opplysninger.leggTil(Faktum(hvisUsannVerdi, 50.0))
        regelkjøring.evaluer()

        opplysninger.finnOpplysning(resultat).verdi shouldBe 50.0
    }

    @Test
    fun `re-evaluerer når hvisSann-verdi endres`() {
        opplysninger.leggTil(Faktum(a, true))
        opplysninger.leggTil(Faktum(hvisSannVerdi, 100.0))
        opplysninger.leggTil(Faktum(hvisUsannVerdi, 50.0))
        regelkjøring.evaluer()

        opplysninger.finnOpplysning(resultat).verdi shouldBe 100.0

        // hvisSann endrer seg – resultat skal oppdateres
        opplysninger.leggTil(Faktum(hvisSannVerdi, 200.0))
        regelkjøring.evaluer()

        opplysninger.finnOpplysning(resultat).verdi shouldBe 200.0
    }

    @Test
    fun `re-evaluerer når hvisUsann-verdi endres`() {
        opplysninger.leggTil(Faktum(a, false))
        opplysninger.leggTil(Faktum(hvisSannVerdi, 100.0))
        opplysninger.leggTil(Faktum(hvisUsannVerdi, 50.0))
        regelkjøring.evaluer()

        opplysninger.finnOpplysning(resultat).verdi shouldBe 50.0

        // hvisUsann endrer seg – resultat skal oppdateres
        opplysninger.leggTil(Faktum(hvisUsannVerdi, 75.0))
        regelkjøring.evaluer()

        opplysninger.finnOpplysning(resultat).verdi shouldBe 75.0
    }

    @Test
    fun `re-evaluerer ikke i loop når verdier er uendret`() {
        opplysninger.leggTil(Faktum(a, true))
        opplysninger.leggTil(Faktum(hvisSannVerdi, 100.0))
        opplysninger.leggTil(Faktum(hvisUsannVerdi, 50.0))
        val rapport = regelkjøring.evaluer()

        // Ingen regler skal kjøre på nytt – alt er stabilt
        rapport.kjørteRegler.size shouldBe 1
        opplysninger.finnOpplysning(resultat).verdi shouldBe 100.0
    }

    @Test
    fun `re-evaluerer korrekt ved omgjøring når hvisSann er endret til ny mellomberegning (reproduserer erErstattet-bug)`() {
        // Simluerer et scenario der koden endres mellom to evalueringer:
        // Gammelt regelsett: resultat = hvisSannMedResultat(a, direkteBeløp, nullBeløp)
        // Nytt regelsett:    resultat = hvisSannMedResultat(a, avrundtBeløp, nullBeløp)
        //                    der avrundtBeløp er en ny mellomberegning (avrund) av direkteBeløp
        //
        // Uten fiksen: når direkteBeløp erstattes i omgjøring, legger Regel.lagPlanFraUtledning
        // HvisSannMedResultat direkte i planen (erErstattet-caset) uten å sjekke at
        // avrundtBeløp (ny hvisSann) finnes — og kjør() kaster IllegalStateException.

        val direkteBeløp = Opplysningstype.beløp(Opplysningstype.Id(UUIDv7.ny(), Penger), "DirekteBelop")
        val nullBeløp = Opplysningstype.beløp(Opplysningstype.Id(UUIDv7.ny(), Penger), "NullBelop")
        val beløpResultat = Opplysningstype.beløp(Opplysningstype.Id(UUIDv7.ny(), Penger), "BelopResultat")

        // Gammelt regelsett: beløpResultat bruker direkteBeløp som hvisSann
        val gammeltRegelsett =
            vilkår("TestGammelt") {
                regel(a) { innhentes }
                regel(direkteBeløp) { innhentes }
                regel(nullBeløp) { somUtgangspunkt(Beløp(0)) }
                regel(beløpResultat) { hvisSannMedResultat(a, direkteBeløp, nullBeløp) }
            }

        val opplysninger = Opplysninger()
        val gammelRegelkjøring = Testprosess.lagTestprosess(23.mai(2024), opplysninger, gammeltRegelsett)
        opplysninger.leggTil(Faktum(a, true))
        // DENNE BLIR MED OM DEN FINNES; IKKE OM DEN IKKE FINNES. Det burde nok vært determnisitisk
        // opplysninger.leggTil(Faktum(nullBeløp, Beløp(0)))
        opplysninger.leggTil(Faktum(direkteBeløp, Beløp(100)))
        gammelRegelkjøring.evaluer()
        opplysninger.finnOpplysning(beløpResultat).verdi shouldBe Beløp(100)

        val avrundtBeløp = Opplysningstype.beløp(Opplysningstype.Id(UUIDv7.ny(), Penger), "AvrundtBelop")
        // Nytt regelsett: beløpResultat bruker avrundtBeløp (ny mellomberegning) som hvisSann
        val nyttRegelsett =
            vilkår("TestNytt") {
                regel(a) { innhentes }
                regel(direkteBeløp) { innhentes }
                regel(nullBeløp) { somUtgangspunkt(Beløp(0)) }
                regel(avrundtBeløp) { avrund(direkteBeløp) }
                regel(beløpResultat) { hvisSannMedResultat(a, avrundtBeløp, nullBeløp) }
            }

        // "Omgjøring"
        val nyeOpplysninger = Opplysninger.basertPå(opplysninger)

        nyeOpplysninger.leggTil(Faktum(direkteBeløp, Beløp(150.5)))
        val nyRegelkjøring = Testprosess.lagTestprosess(23.mai(2024), nyeOpplysninger, nyttRegelsett)

        // kaster IllegalStateException("Har ikke opplysning AvrundtBelop som er gyldig")
        shouldNotThrowAny { nyRegelkjøring.evaluer() }

        nyeOpplysninger.finnOpplysning(beløpResultat).verdi shouldBe Beløp(151)
    }

    @Test
    fun `planlegger ingenting når produsenten av sjekk mangler i regelkartet`() {
        // F.eks. når regelsettet som produserer sjekk ikke kan kjøre fordi det den avhenger av er skjult
        val regel = HvisSannMedResultat(resultat, a, hvisSannVerdi, hvisUsannVerdi)
        val traverserer = Plantraverserer(Opplysninger(), emptyMap())

        shouldNotThrowAny { traverserer.planlegg(regel) }

        traverserer.plan().intern shouldBe emptyList()
    }

    @Test
    fun `planlegger ingenting når produsenten av valgt gren mangler i regelkartet`() {
        val opplysninger = Opplysninger()
        opplysninger.leggTil(Faktum(a, true))
        val regel = HvisSannMedResultat(resultat, a, hvisSannVerdi, hvisUsannVerdi)
        val traverserer = Plantraverserer(opplysninger, emptyMap())

        shouldNotThrowAny { traverserer.planlegg(regel) }

        traverserer.plan().intern shouldBe emptyList()
    }

    @Test
    fun `endring i ikke-valgt gren gir ikke ny beregning av resultatet`() {
        opplysninger.leggTil(Faktum(a, true))
        opplysninger.leggTil(Faktum(hvisSannVerdi, 100.0))
        opplysninger.leggTil(Faktum(hvisUsannVerdi, 50.0))
        regelkjøring.evaluer()
        val førsteResultat = opplysninger.finnOpplysning(resultat)

        opplysninger.leggTil(Faktum(hvisUsannVerdi, 75.0))
        val rapport = regelkjøring.evaluer()

        rapport.kjørteRegler shouldBe emptyList()
        opplysninger.finnOpplysning(resultat) shouldBe førsteResultat
    }

    @Test
    fun `endring i valgt gren gir ny beregning av resultatet (ønsket)`() {
        opplysninger.leggTil(Faktum(a, true))
        opplysninger.leggTil(Faktum(hvisSannVerdi, 100.0))
        opplysninger.leggTil(Faktum(hvisUsannVerdi, 50.0))
        regelkjøring.evaluer()

        opplysninger.leggTil(Faktum(hvisSannVerdi, 150.0))
        val rapport = regelkjøring.evaluer()

        rapport.kjørteRegler.map { it.produserer } shouldBe listOf(resultat)
        opplysninger.finnOpplysning(resultat).verdi shouldBe 150.0
    }

    @Test
    fun `hypotese i ikke-valgt gren gjør ikke resultatet til hypotese`() {
        opplysninger.leggTil(Faktum(a, true))
        opplysninger.leggTil(Faktum(hvisSannVerdi, 100.0))
        opplysninger.leggTil(Hypotese(hvisUsannVerdi, 50.0))
        regelkjøring.evaluer()

        opplysninger.finnOpplysning(resultat).verdi shouldBe 100.0
        opplysninger.finnOpplysning(resultat).shouldBeInstanceOf<Faktum<*>>()
    }

    @Test
    fun `hypotese i valgt gren gjør resultatet til hypotese (ønsket)`() {
        opplysninger.leggTil(Faktum(a, true))
        opplysninger.leggTil(Hypotese(hvisSannVerdi, 100.0))
        opplysninger.leggTil(Faktum(hvisUsannVerdi, 50.0))
        regelkjøring.evaluer()

        opplysninger.finnOpplysning(resultat).shouldBeInstanceOf<Hypotese<*>>()
    }

    @Test
    fun `gyldighetsperioden til ikke-valgt gren begrenser ikke resultatet`() {
        opplysninger.leggTil(Faktum(a, true))
        opplysninger.leggTil(Faktum(hvisSannVerdi, 100.0))
        opplysninger.leggTil(Faktum(hvisUsannVerdi, 50.0, Gyldighetsperiode(1.mai(2024), 31.mai(2024))))
        regelkjøring.evaluer()

        opplysninger.finnOpplysning(resultat).gyldighetsperiode shouldBe Gyldighetsperiode(fraOgMed = 23.mai(2024))
    }

    @Test
    fun `gyldighetsperioden til valgt gren begrenser resultatet (ønsket)`() {
        opplysninger.leggTil(Faktum(a, true))
        opplysninger.leggTil(Faktum(hvisSannVerdi, 100.0, Gyldighetsperiode(1.mai(2024), 31.mai(2024))))
        opplysninger.leggTil(Faktum(hvisUsannVerdi, 50.0))
        regelkjøring.evaluer()

        opplysninger.finnOpplysning(resultat).gyldighetsperiode shouldBe Gyldighetsperiode(1.mai(2024), 31.mai(2024))
    }

    @Test
    fun `produsent av ikke-valgt gren planlegges ikke når resultatet allerede er utledet`() {
        val ikkeValgt = Opplysningstype.desimaltall(Opplysningstype.Id(UUIDv7.ny(), Desimaltall), "IkkeValgt")
        val grunnlag = Opplysningstype.desimaltall(Opplysningstype.Id(UUIDv7.ny(), Desimaltall), "Grunnlag")
        val regelsett =
            vilkår("Test") {
                regel(a) { innhentes }
                regel(hvisSannVerdi) { innhentes }
                regel(grunnlag) { innhentes }
                regel(ikkeValgt) { minstAv(grunnlag) }
                regel(resultat) { hvisSannMedResultat(a, hvisSannVerdi, ikkeValgt) }
            }
        val opplysninger = Opplysninger()
        val regelkjøring = lagTestprosess(23.mai(2024), opplysninger, setOf(resultat), listOf(regelsett))
        opplysninger.leggTil(Faktum(a, true))
        opplysninger.leggTil(Faktum(hvisSannVerdi, 100.0))
        opplysninger.leggTil(Faktum(grunnlag, 50.4))

        val rapport = regelkjøring.evaluer()

        rapport.kjørteRegler.map { it.produserer } shouldBe listOf(resultat)
        opplysninger.finnNullableOpplysning(ikkeValgt) shouldBe null
    }
}
