package no.nav.dagpenger.scenario

import com.github.navikt.tbd_libs.rapids_and_rivers.asLocalDate
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldBeMonotonicallyIncreasing
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainOnly
import io.kotest.matchers.collections.shouldEndWith
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.collections.shouldStartWith
import io.kotest.matchers.comparables.shouldBeGreaterThan
import io.kotest.matchers.comparables.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import no.nav.dagpenger.dato.april
import no.nav.dagpenger.mediator.august
import no.nav.dagpenger.mediator.desember
import no.nav.dagpenger.mediator.februar
import no.nav.dagpenger.mediator.januar
import no.nav.dagpenger.mediator.juli
import no.nav.dagpenger.mediator.juni
import no.nav.dagpenger.mediator.mai
import no.nav.dagpenger.mediator.mars
import no.nav.dagpenger.mediator.november
import no.nav.dagpenger.mediator.oktober
import no.nav.dagpenger.mediator.september
import no.nav.dagpenger.modell.hendelser.MeldekortId
import no.nav.dagpenger.opplysning.Avgjørelse.Avslag
import no.nav.dagpenger.opplysning.Avgjørelse.Endring
import no.nav.dagpenger.opplysning.Avgjørelse.Gjenopptak
import no.nav.dagpenger.opplysning.Avgjørelse.Stans
import no.nav.dagpenger.opplysning.Gyldighetsperiode
import no.nav.dagpenger.opplysning.verdier.Beløp
import no.nav.dagpenger.opplysning.verdier.Periode
import no.nav.dagpenger.regel.Avklaringspunkter.JobbetOverTerskel
import no.nav.dagpenger.regel.regelsett.beregning.Beregning
import no.nav.dagpenger.regel.regelsett.beregning.Beregning.oppfyllerKravTilTaptArbeidstidIPerioden
import no.nav.dagpenger.regel.regelsett.fastsetting.DagpengenesStørrelse
import no.nav.dagpenger.regel.regelsett.fastsetting.Egenandel
import no.nav.dagpenger.regel.regelsett.fastsetting.PermitteringFastsetting
import no.nav.dagpenger.regel.regelsett.fastsetting.Sanksjonsperiode
import no.nav.dagpenger.regel.regelsett.fastsetting.Vanligarbeidstid.fastsattVanligArbeidstid
import no.nav.dagpenger.regel.regelsett.vilkår.KravPåDagpenger.harLøpendeRett
import no.nav.dagpenger.regel.regelsett.vilkår.Opphold
import no.nav.dagpenger.regel.regelsett.vilkår.RegistrertArbeidssøker
import no.nav.dagpenger.regel.regelsett.vilkår.TapAvArbeidsinntektOgArbeidstid
import no.nav.dagpenger.regel.regelsett.vilkår.TreMeldePerioderUtentilstrekkeligTapAvArbeidstid.trePåfølgendePerioderUtenTilstrekkeligTap
import no.nav.dagpenger.regel.regelsett.vilkår.Utdanning.deltakelseIArbeidsmarkedstiltak
import no.nav.dagpenger.regel.regelsett.vilkår.Utdanning.godkjentUnntakForUtdanning
import no.nav.dagpenger.regel.regelsett.vilkår.Utdanning.kravTilUtdanning
import no.nav.dagpenger.regel.regelsett.vilkår.Utdanning.tarUtdanning
import no.nav.dagpenger.scenario.SimulertDagpengerSystem.Companion.nyttScenario
import no.nav.dagpenger.scenario.SimulertDagpengerSystem.ScenarioBarn
import no.nav.dagpenger.scenario.assertions.Opplysningsperiode
import no.nav.dagpenger.scenario.assertions.entydigVerdiPå
import org.junit.jupiter.api.Disabled
import org.junit.jupiter.api.Test
import kotlin.math.round

class BeregningTest {
    @Test
    @Disabled("Det er noe galt med implementasjonen av §4-8. Det er noen dager som burde få trekk.")
    fun `første meldekort vurder ikke meldt i tide`() {
        nyttScenario {
            inntektSiste12Mnd = 391316
        }.test {
            person.søkDagpenger(3.juni(2026), ønskerFraDato = 1.juli(2026))

            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat(1) {
                rettighetsperioder {
                    fra(1.juli(2026)) harRett true
                }
            }

            // Send inn meldekort (uke 25-26)
            person.sendInnMeldekort(2, meldtITide = false)
            meldekortBatch(markerFerdig = true)

            behandlingsresultat(1) {
                // Meldekortet dekkes ikke av periode med rett og beregnes ikke
            }

            // Send inn meldekort (uke 27-28)
            person.sendInnMeldekort(
                3,
                aktiviteter =
                    listOf(
                        MeldekortAktivitet.Arbeid(timer = 7),
                        MeldekortAktivitet.Arbeid(timer = 7),
                        MeldekortAktivitet.IngenAktivitet,
                        MeldekortAktivitet.IngenAktivitet,
                        MeldekortAktivitet.IngenAktivitet,
                        MeldekortAktivitet.IngenAktivitet,
                        MeldekortAktivitet.IngenAktivitet,
                        MeldekortAktivitet.Fravær,
                        MeldekortAktivitet.Fravær,
                        MeldekortAktivitet.Fravær,
                        MeldekortAktivitet.Fravær,
                        MeldekortAktivitet.Fravær,
                        MeldekortAktivitet.Fravær,
                        MeldekortAktivitet.Fravær,
                    ),
                meldtITide = false,
            )
            meldekortBatch(markerFerdig = true)

            behandlingsresultat(2) {
                opplysninger(Beregning.utbetalingForPeriode) {
                    this shouldHaveSize 1
                    this[0].verdi.verdi shouldBe 0
                }
                opplysninger(Beregning.forbruktEgenandel) {
                    this shouldHaveSize 1
                    this[0].verdi.verdi shouldNotBe 0
                }
            }

            // Send inn meldekort (uke 29-30)
            person.sendInnMeldekort(
                4,
                aktiviteter =
                    listOf(
                        MeldekortAktivitet.Fravær,
                        MeldekortAktivitet.IngenAktivitet,
                        MeldekortAktivitet.IngenAktivitet,
                        MeldekortAktivitet.IngenAktivitet,
                        MeldekortAktivitet.IngenAktivitet,
                        MeldekortAktivitet.IngenAktivitet,
                        MeldekortAktivitet.IngenAktivitet,
                        MeldekortAktivitet.IngenAktivitet,
                        MeldekortAktivitet.IngenAktivitet,
                        MeldekortAktivitet.IngenAktivitet,
                        MeldekortAktivitet.IngenAktivitet,
                        MeldekortAktivitet.IngenAktivitet,
                        MeldekortAktivitet.IngenAktivitet,
                        MeldekortAktivitet.IngenAktivitet,
                    ),
                meldtITide = false,
            )
            meldekortBatch(markerFerdig = true)

            behandlingsresultat(3) {
                opplysninger(Beregning.meldtITide) {
                    this shouldHaveSize 2
                }
                opplysninger(Beregning.utbetalingForPeriode) {
                    this shouldHaveSize 2
                    this[0].verdi.verdi shouldBe 0
                    this[1].verdi.verdi shouldBe 0
                }
            }

            // Send inn meldekort (uke 31-32)
            person.sendInnMeldekort(
                5,
                aktiviteter =
                    listOf(
                        MeldekortAktivitet.IngenAktivitet,
                        MeldekortAktivitet.IngenAktivitet,
                        MeldekortAktivitet.IngenAktivitet,
                        MeldekortAktivitet.IngenAktivitet,
                        MeldekortAktivitet.IngenAktivitet,
                        MeldekortAktivitet.IngenAktivitet,
                        MeldekortAktivitet.IngenAktivitet,
                        MeldekortAktivitet.Arbeid(7),
                        MeldekortAktivitet.Arbeid(7),
                        MeldekortAktivitet.Arbeid(7),
                        MeldekortAktivitet.Arbeid(7),
                        MeldekortAktivitet.Arbeid(9),
                        MeldekortAktivitet.IngenAktivitet,
                        MeldekortAktivitet.IngenAktivitet,
                    ),
                meldtITide = true,
            )
            meldekortBatch(markerFerdig = true)

            // For mange seine meldekortr
            val dagerSomSkalHaTrekk =
                listOf(
                    27.juli(2026),
                    28.juli(2026),
                    29.juli(2026),
                    30.juli(2026),
                )
            behandlingsresultat(4) {
                opplysninger(Beregning.meldtITide) {
                    this shouldHaveSize 3
                }
                opplysninger(Beregning.utbetaling) {
                    this.filter { it.gyldigFraOgMed in dagerSomSkalHaTrekk }.sumOf { it.verdi.verdi as Int } shouldBe 0
                }
                val sats = opplysninger(DagpengenesStørrelse.dagsatsEtterSamordningMedBarnetillegg).single().verdi.verdi
                opplysninger(Beregning.utbetalingForPeriode) {
                    this shouldHaveSize 3
                    this[0].verdi.verdi shouldBe 0
                    this[1].verdi.verdi shouldBe 0
                    this[2].verdi.verdi shouldBe sats
                }
            }
        }
    }

    @Test
    fun `beregning av et meldekort med utdanning som starter tidligere enn løpende rett`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
        }.test {
            person.søkDagpenger(6.oktober(2026))

            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat {
                rettighetsperioder {
                    fra(6.oktober(2026)) harRett true
                }
            }

            // Send inn meldekort
            val dager =
                List(14) {
                    MeldekortAktivitet.Utdanning(0.0) as MeldekortAktivitet
                }.toMutableList().apply {
                    this[0] = MeldekortAktivitet.Arbeid(7.5)
                    this[1] = MeldekortAktivitet.Arbeid(7.5)
                    this[2] = MeldekortAktivitet.Arbeid(7.5)
                }

            person.sendInnMeldekort(1, offset = -1, aktiviteter = dager)

            // Systemet kjører beregningsbatchen
            meldekortBatch(markerFerdig = false)

            behandlingsresultatForslag {
                rettighetsperioder {
                    fra(6.oktober(2026)) til 11.oktober(2026) harRett false
                    fra(12.oktober(2026)) harRett true
                }
                førteTil shouldBe Endring.toString()

                with(opplysninger(Beregning.forbruk)) {
                    this shouldHaveSize 14

                    this.first().gyldigFraOgMed shouldBe 28.september(2026)
                    this.last().gyldigFraOgMed shouldBe 11.oktober(2026)
                    none { it.verdi.verdi == true } shouldBe true
                }

                utbetalinger.toList().sumOf { it["utbetaling"].asInt() } shouldBe 0
            }
            saksbehandler.åpneAvklaringer().map { it.kode } shouldContainOnly listOf("MeldekortMedUtdanning")

            saksbehandler.leggTilOpplysning(
                tarUtdanning,
                true,
                "Tar utdanning",
                Gyldighetsperiode(6.oktober(2026), 11.november(2026)),
            )
            saksbehandler.leggTilOpplysning(
                tarUtdanning,
                false,
                "Tar ikke lenger utdanning",
                Gyldighetsperiode(11.oktober(2026)),
            )
            saksbehandler.leggTilOpplysning(
                godkjentUnntakForUtdanning,
                true,
                "Godkjent utdanning",
                Gyldighetsperiode(6.oktober(2026), 11.november(2026)),
            )
            behovsløsere.løsTilForslag()

            behandlingsresultatForslag {
                rettighetsperioder {
                    fra(6.oktober(2026)) harRett true
                }
                førteTil shouldBe Endring.toString()

                with(opplysninger(Beregning.forbruk)) {
                    this shouldHaveSize 14

                    this.first().gyldigFraOgMed shouldBe 28.september(2026)
                    this.last().gyldigFraOgMed shouldBe 11.oktober(2026)
                    count { it.verdi.verdi == true } shouldBe 4
                }

                utbetalinger.toList().sumOf { it["utbetaling"].asInt() } shouldBe 1200
            }
        }
    }

    @Test
    fun `beregning av et meldekort`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
        }.test {
            person.søkDagpenger(21.juni(2018))

            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat {
                rettighetsperioder {
                    fra(21.juni(2018)) harRett true
                }
            }

            // Send inn meldekort
            person.sendInnMeldekort(1)

            // Systemet kjører beregningsbatchen
            meldekortBatch(markerFerdig = true)

            behandlingsresultat {
                rettighetsperioder {
                    fra(21.juni(2018)) harRett true
                }

                with(opplysninger(Beregning.forbruk)) {
                    this shouldHaveSize 14

                    // Første dag i meldekort
                    this.first().gyldigFraOgMed shouldBe 18.juni(2018)

                    // Første forbruksdag
                    this.first { it.verdi.verdi == true }.gyldigFraOgMed shouldBe 21.juni(2018)

                    // Siste dag i meldekort
                    this.last().gyldigFraOgMed shouldBe 1.juli(2018)
                }

                // Første forbruksdag er 21, så 11 dager i perioden gir utbetaling
                utbetalinger.toList() shouldHaveSize 11

                utbetalinger.toList().sumOf { it["utbetaling"].asInt() } shouldBe 4968

                with(opplysninger(Beregning.forbrukt)) {
                    none { it.opprinnelse == Opplysningsperiode.Periodestatus.Arvet } shouldBe true
                    // Kun forbruksdager skrives — ikke-forbruksdager (helg, dager før virkningstidspunkt) gir ingen fakta
                    map { it.verdi.verdi }.shouldContainExactly(0, 0, 0, 1, 2, 2, 2, 3, 4, 5, 6, 7, 7, 7)
                }

                opplysning(Sanksjonsperiode.harSanksjon) {
                    fra(19.juni(2018)) verdi false
                }
                opplysninger(Beregning.forbruktSanksjonsdager) shouldHaveSize 14
            }
        }
    }

    @Test
    fun `beregning av flere meldekort etter hverandre`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
        }.test {
            person.søkDagpenger(21.juni(2018))

            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat {
                rettighetsperioder {
                    fra(21.juni(2018)) harRett true
                }
            }

            // Send inn meldekort
            person.sendInnMeldekort(1)
            person.sendInnMeldekort(2)
            person.sendInnMeldekort(3)
            person.sendInnMeldekort(4)

            // Systemet kjører beregningsbatchen
            meldekortBatch(markerFerdig = true)
            meldekortBatch(markerFerdig = true)
            meldekortBatch(markerFerdig = true)
            meldekortBatch(markerFerdig = true)

            behandlingsresultat {
                utbetalinger.toList().sumOf { it["utbetaling"].asInt() } shouldBe 42228

                // Bare de siste 14 dagene skal markeres som ny for de tilhører siste meldeperiode
                utbetalinger.toList().count { it["opprinnelse"].asString() == "Ny" } shouldBe 14

                with(opplysninger(Beregning.forbrukt)) {
                    val forbruksdager = map { it.verdi.verdi as Int }
                    forbruksdager.shouldBeMonotonicallyIncreasing()

                    // Alle dager telles med verdi - 0 == ikke forbrukt
                    forbruksdager.shouldStartWith(0)
                    forbruksdager.shouldEndWith(37)
                }
            }
        }
    }

    @Test
    fun `vi kan beregne meldekort og endre rettighetsperiode i samme behandling`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
        }.test {
            person.søkDagpenger(21.juni(2018))

            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat {
                rettighetsperioder {
                    fra(21.juni(2018)) harRett true
                }
            }

            // Send inn meldekort
            person.sendInnMeldekort(1)
            person.sendInnMeldekort(2)

            // Systemet kjører beregningsbatchen
            meldekortBatch(markerFerdig = true)

            behandlingsresultat {
                with(opplysninger(Beregning.forbruk)) {
                    this shouldHaveSize 14

                    // Første dag i meldekort
                    this.first().gyldigFraOgMed shouldBe 18.juni(2018)

                    // Første forbruksdag
                    this.first { it.verdi.verdi == true }.gyldigFraOgMed shouldBe 21.juni(2018)

                    // Siste dag i meldekort
                    this.last().gyldigFraOgMed shouldBe 1.juli(2018)
                }
            }

            // Systemet kjører beregningsbatchen
            meldekortBatch(markerFerdig = true)

            // Vi lager et forslag om beregning for hele meldeperioden
            behandlingsresultat {
                with(opplysninger(Beregning.forbruk)) {
                    this shouldHaveSize 28
                    this.count { it.verdi.verdi == true } shouldBe 17

                    // Første dag i ny meldeperiode
                    this.first { it.opprinnelse != Opplysningsperiode.Periodestatus.Arvet }.gyldigFraOgMed shouldBe 2.juli(2018)

                    // Siste dag i ny meldeperiode
                    this.last().gyldigFraOgMed shouldBe 15.juli(2018)

                    // Siste dag med forbruk
                    this.last { it.verdi.verdi == true }.gyldigFraOgMed shouldBe 13.juli(2018)
                }
            }

            saksbehandler.omgjørBehandling(6.juli(2018))

            // Vilkår blir vurderte som ikke oppfylt, rettighetsperiode stanses automatisk som følge av dette
            saksbehandler.leggTilOpplysning(Opphold.oppholdINorge, false, "", Gyldighetsperiode(8.juli(2018)))

            // Verifiser at behandlingen nå bare beregner et subset av meldeperioden
            behandlingsresultatForslag {
                with(opplysninger(harLøpendeRett)) {
                    this shouldHaveSize 2
                    this.first().gyldigFraOgMed shouldBe 21.juni(2018)
                    this.last().gyldigFraOgMed shouldBe 8.juli(2018)
                }
                opplysning(Opphold.oppfyllerKravetTilOpphold) {
                    fra(21.juni(2018)) til 7.juli(2018) verdi true
                    fra(8.juli(2018)) verdi false
                }

                with(opplysninger(Beregning.forbruk)) {
                    this shouldHaveSize 28
                    this.count { it.verdi.verdi == true } shouldBeLessThan 17
                    this.count { it.verdi.verdi == true } shouldBe 12 // Dagene på slutten er ikke forbruksdager lengre

                    // Første dag i ny meldeperiode
                    this.first().gyldigFraOgMed shouldBe 18.juni(2018)

                    // Siste dag i ny meldeperiode
                    this.last().gyldigFraOgMed shouldBe 15.juli(2018)

                    // Siste dag med forbruk (8. juli er søndag, så siste forbruksdag blir fredag 6. juli)
                    this.last { it.verdi.verdi == true }.gyldigFraOgMed shouldBe 6.juli(2018)
                }
            }
        }
    }

    @Test
    fun `meldekort blir satt på vent når det ikke er overlappende rettighetsperioder`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
        }.test {
            person.søkDagpenger(21.juni(2018))

            // Send inn meldekort før vedtak
            person.sendInnMeldekort(Periode(28.mai(2018), 10.juni(2018)))
            person.sendInnMeldekort(Periode(11.juni(2018), 24.juni(2018)))

            // Systemet kjører beregningsbatchen
            meldekortBatch(markerFerdig = false)

            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat {
                rettighetsperioder {
                    fra(21.juni(2018)) harRett true
                }
            }

            // Send inn meldekort
            person.sendInnMeldekort(Periode(25.juni(2018), 8.juli(2018)))

            // Systemet kjører beregningsbatchen
            meldekortBatch(markerFerdig = true)
            meldekortBatch(markerFerdig = true)
        }
    }

    @Test
    fun `vi kan reberegne meldekort når de korrigeres (forrige periode)`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
        }.test {
            person.søkDagpenger(21.juni(2018))

            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat {
                rettighetsperioder {
                    fra(21.juni(2018)) harRett true
                }
            }

            // Send inn meldekort
            val meldekortId = person.sendInnMeldekort(1)

            // Systemet kjører beregningsbatchen
            meldekortBatch(markerFerdig = true)

            behandlingsresultat {
                with(opplysninger(Beregning.forbruk)) {
                    this shouldHaveSize 14

                    // Første dag i meldekort
                    this.first().gyldigFraOgMed shouldBe 18.juni(2018)

                    // Første forbruksdag
                    this.first { it.verdi.verdi == true }.gyldigFraOgMed shouldBe 21.juni(2018)

                    // Siste dag i meldekort
                    this.last().gyldigFraOgMed shouldBe 1.juli(2018)
                }

                opplysning(Beregning.utbetalingForPeriode) {
                    fra(18.juni(2018)) til 1.juli(2018) verdi Beløp(4968)
                }

                opplysning(Beregning.gjenståendeEgenandel) {
                    fra(18.juni(2018)) til 1.juli(2018) verdi Beløp(0)
                }
                opplysning(Beregning.forbruktEgenandel) {
                    fra(18.juni(2018)) til 1.juli(2018) verdi Beløp(3726)
                }
                opplysning(Beregning.oppfyllerKravTilTaptArbeidstidIPerioden) {
                    fra(18.juni(2018)) til 1.juli(2018) verdi true
                }
            }

            // Send inn korrigering av forrige meldekort
            person.sendInnMeldekort(
                1,
                korrigeringAv = meldekortId,
                korrigertAv =
                    Meldingskatalog.MeldekortKilde(
                        Meldingskatalog.MeldekortKilde.Rolle.Saksbehandler,
                        ident = "NAV123123",
                    ),
                timer = List(14) { 7 },
            )

            // Systemet kjører beregningsbatchen
            meldekortBatch(markerFerdig = false)

            // Verifiser at vi lager en avklaring om korrigert meldekort
            person.avklaringer.first().kode shouldBe "KorrigeringUtbetaltPeriode"

            // Vi lager et forslag om reberegning av forrige periode
            behandlingsresultatForslag {
                with(opplysninger(Beregning.forbruk)) {
                    this shouldHaveSize 14

                    // Ingen opplysninger om forbruk skal være arvet
                    this.none { it.opprinnelse == Opplysningsperiode.Periodestatus.Arvet } shouldBe true

                    // Første dag i ny meldeperiode
                    this.first().gyldigFraOgMed shouldBe 18.juni(2018)

                    // Nå er det jobbet over terskel og det skal ikke være noen forbruksdager
                    this.none { it.verdi.verdi == true } shouldBe true

                    // Siste dag i meldekort
                    this.last().gyldigFraOgMed shouldBe 1.juli(2018)
                }

                opplysning(Beregning.utbetalingForPeriode) {
                    fra(18.juni(2018)) til 1.juli(2018) verdi Beløp(0)
                }
                opplysning(Beregning.oppfyllerKravTilTaptArbeidstidIPerioden) {
                    // Jobber 7 timer hver dag og vil være over terskel
                    fra(18.juni(2018)) til 1.juli(2018) verdi false
                }
            }
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()
        }
    }

    @Test
    fun `korrigering av meldekort uten utdanning fjerner tarUtdanning fra forrige meldekort`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
        }.test {
            person.søkDagpenger(21.juni(2018))

            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            val utdanningsdager =
                List(14) { MeldekortAktivitet.Arbeid(0.0) as MeldekortAktivitet }
                    .toMutableList()
                    .apply {
                        this[5] = MeldekortAktivitet.Utdanning(0.0)
                        this[6] = MeldekortAktivitet.Utdanning(0.0)
                    }
            val meldekortId = person.sendInnMeldekort(1, aktiviteter = utdanningsdager)
            meldekortBatch(markerFerdig = false)

            val utdanningsdag = 23.juni(2018)
            val dagMedUtdanningIKorrigering = 24.juni(2018)
            val manuellPeriode = Gyldighetsperiode(18.juni(2018), 31.juli(2018))
            val førsteDagEtterMeldeperioden = 2.juli(2018)
            saksbehandler.leggTilOpplysning(godkjentUnntakForUtdanning, true, "Godkjent", Gyldighetsperiode(utdanningsdag, utdanningsdag))
            // Saksbehandler har en overlappende periode som dekker hele meldeperioden og noe mer
            saksbehandler.leggTilOpplysning(tarUtdanning, true, "Manuell", manuellPeriode)
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()
            meldekortFerdig(MeldekortId(meldekortId.toString()))

            // Korrigering med utdanning kun på én av dagene
            person.sendInnMeldekort(
                1,
                korrigeringAv = meldekortId,
                aktiviteter =
                    List(14) { MeldekortAktivitet.Arbeid(0.0) as MeldekortAktivitet }
                        .toMutableList()
                        .apply { this[6] = MeldekortAktivitet.Utdanning(0.0) },
            )
            meldekortBatch(markerFerdig = false)

            behandlingsresultatForslag {
                val meldeperiode = Gyldighetsperiode(18.juni(2018), 1.juli(2018))
                meldeperiode.datoer().forEach { dato ->
                    // Meldekortets verdi vinner over saksbehandlers periode i hele meldeperioden
                    opplysninger(tarUtdanning).entydigVerdiPå(dato) shouldBe (dato == dagMedUtdanningIKorrigering)
                }
                opplysninger(tarUtdanning).entydigVerdiPå(utdanningsdag) shouldBe false

                // Saksbehandlers verdi etter meldeperioden er bevart
                Gyldighetsperiode(førsteDagEtterMeldeperioden, manuellPeriode.tilOgMed).datoer().forEach { dato ->
                    opplysninger(tarUtdanning).entydigVerdiPå(dato) shouldBe true
                }

                opplysninger(kravTilUtdanning).entydigVerdiPå(utdanningsdag) shouldBe true
                opplysninger(kravTilUtdanning).entydigVerdiPå(dagMedUtdanningIKorrigering) shouldBe false

                // Utdanningsdagen uten godkjent unntak gir stans; dagene uten utdanning i korrigeringen gir ikke det
                rettighetsperioder {
                    fra(21.juni(2018)) til 23.juni(2018) harRett true
                    fra(24.juni(2018)) til 24.juni(2018) harRett false
                    fra(25.juni(2018)) til 1.juli(2018) harRett true
                    fra(2.juli(2018)) til 31.juli(2018) harRett false
                    fra(1.august(2018)) harRett true
                }
            }
        }
    }

    @Test
    fun `arbeid akkurat på terskel etter korrigering gir utbetaling`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
        }.test {
            person.søkDagpenger(21.juni(2018))

            behovsløsere.løsTilForslag()
            saksbehandler.leggTilOpplysning(TapAvArbeidsinntektOgArbeidstid.beregnetArbeidstid, 21.5)
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat {
                opplysning(TapAvArbeidsinntektOgArbeidstid.beregnetArbeidstid) {
                    periode(null, null) verdi 21.5
                }
                opplysning(fastsattVanligArbeidstid) {
                    fra(21.juni(2018)) verdi 21.5
                }
            }

            // send inn første meldekort
            person.sendInnMeldekort(1)
            meldekortBatch(markerFerdig = true)

            // send inn andre meldekort med 22.5 timer som er 1 time over terskel (21.5)
            // skal gi null utbetaling
            val timerOverTerskel =
                List(14) {
                    MeldekortAktivitet.IngenAktivitet as MeldekortAktivitet
                }.toMutableList().apply {
                    this[0] = MeldekortAktivitet.Arbeid(7.5)
                    this[1] = MeldekortAktivitet.Arbeid(7.5)
                    this[2] = MeldekortAktivitet.Arbeid(7.5)
                }
            val meldekortId = person.sendInnMeldekort(2, aktiviteter = timerOverTerskel)
            meldekortBatch(markerFerdig = true)

            behandlingsresultat {
                opplysning(Beregning.utbetalingForPeriode) {
                    fra(18.juni(2018)) til 1.juli(2018) verdi Beløp(4968)
                    fra(2.juli(2018)) til 15.juli(2018) verdi Beløp(0)
                }
                opplysning(Beregning.oppfyllerKravTilTaptArbeidstidIPerioden) {
                    fra(18.juni(2018)) til 1.juli(2018) verdi true
                    fra(2.juli(2018)) til 15.juli(2018) verdi false
                }
            }

            // send inn meldekort som er akkurat på terskel (21.5)
            // skal gi utbetaling
            val timerPåTerskel =
                timerOverTerskel.toMutableList().apply {
                    this[2] = MeldekortAktivitet.Arbeid(6.5)
                }
            person.sendInnMeldekort(2, korrigeringAv = meldekortId, aktiviteter = timerPåTerskel)
            meldekortBatch(markerFerdig = false)

            person.avklaringer.first().kode shouldBe "KorrigeringUtbetaltPeriode"

            behandlingsresultatForslag {
                with(opplysninger(Beregning.utbetalingForPeriode)) {
                    this shouldHaveSize 2
                    this[1].verdi.verdi shouldNotBe 0
                }
                opplysning(Beregning.oppfyllerKravTilTaptArbeidstidIPerioden) {
                    fra(18.juni(2018)) til 1.juli(2018) verdi true
                    fra(2.juli(2018)) til 15.juli(2018) verdi true
                }
            }

            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat {
                with(opplysninger(Beregning.utbetalingForPeriode)) {
                    this shouldHaveSize 2
                    this[1].verdi.verdi shouldNotBe 0
                }
                opplysning(Beregning.oppfyllerKravTilTaptArbeidstidIPerioden) {
                    fra(18.juni(2018)) til 1.juli(2018) verdi true
                    fra(2.juli(2018)) til 15.juli(2018) verdi true
                }
            }
        }
    }

    @Test
    fun `vi kan reberegne meldekort når de korrigeres (tidligere periode)`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
        }.test {
            person.søkDagpenger(21.juni(2018))

            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat {
                rettighetsperioder {
                    fra(21.juni(2018)) harRett true
                }
            }

            // Send inn meldekort
            person.sendInnMeldekort(1)
            val meldekortId = person.sendInnMeldekort(2)
            person.sendInnMeldekort(3)

            // Systemet kjører beregningsbatchen
            meldekortBatch(markerFerdig = true)
            meldekortBatch(markerFerdig = true)
            meldekortBatch(markerFerdig = true)

            behandlingsresultat {
                with(opplysninger(Beregning.forbruk)) {
                    this shouldHaveSize 42

                    // Første dag i meldekort
                    this.first().gyldigFraOgMed shouldBe 18.juni(2018)

                    // Første forbruksdag
                    this.first { it.verdi.verdi == true }.gyldigFraOgMed shouldBe 21.juni(2018)

                    // Siste dag i meldekort
                    this.last().gyldigFraOgMed shouldBe 29.juli(2018)
                }

                opplysning(Beregning.utbetalingForPeriode) {
                    fra(18.juni(2018)) til 1.juli(2018) verdi Beløp(4968)
                    fra(2.juli(2018)) til 15.juli(2018) verdi Beløp(12420)
                    fra(16.juli(2018)) til 29.juli(2018) verdi Beløp(12420)
                }
            }

            val sisteBehandlingId = person.behandlingId

            // Send inn korrigering av forrige meldekort
            person.sendInnMeldekort(2, korrigeringAv = meldekortId, timer = List(14) { 7 })

            // Systemet kjører beregningsbatchen
            meldekortBatch(markerFerdig = false)

            person.avklaringer.first().kode shouldBe "KorrigeringUtbetaltPeriode"

            // Vi lager et forslag om reberegning av forrige periode
            behandlingsresultatForslag {
                basertPå shouldBe sisteBehandlingId

                opplysning(Beregning.utbetalingForPeriode) {
                    fra(18.juni(2018)) til 1.juli(2018) verdi Beløp(4968)
                    fra(2.juli(2018)) til 15.juli(2018) verdi Beløp(0)
                    fra(16.juli(2018)) til 29.juli(2018) verdi Beløp(12420)
                }
                with(opplysninger(Beregning.forbruk)) {
                    this shouldHaveSize 42

                    // Ingen opplysninger om forbruk skal være arvet
                    this.none { it.opprinnelse == Opplysningsperiode.Periodestatus.Arvet } shouldBe true

                    // Første dag i ny meldeperiode
                    this.first().gyldigFraOgMed shouldBe 18.juni(2018)

                    // Siste dag i meldekort
                    this.last().gyldigFraOgMed shouldBe 29.juli(2018)
                }
            }
        }
    }

    @Test
    fun `vi kan håndtere endring av barnetillegg og sats midt i meldekort`() {
        nyttScenario {
            inntektSiste12Mnd = 300000
            barn =
                listOf(
                    ScenarioBarn(
                        fødselsdato = 21.juni(2014),
                        kvalifiserer = true,
                    ),
                )
        }.test {
            person.søkDagpenger(21.juni(2018))

            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            // Send inn meldekort
            person.sendInnMeldekort(1)

            // Systemet kjører beregningsbatchen
            meldekortBatch(markerFerdig = true)

            // Verifiser gammel sats
            behandlingsresultat {
                val satsPerDag = utbetalinger.toList().map { it["sats"].asInt() }
                val utbetalingPerDag = utbetalinger.toList().map { it["utbetaling"].asInt() }
                satsPerDag.shouldContainExactly(762, 762, 762, 762, 762, 762, 762, 762, 762, 762, 762)
                utbetalingPerDag.shouldContainExactly(435, 435, 0, 0, 435, 435, 435, 435, 438, 0, 0)
            }

            saksbehandler.omgjørBehandling(22.juni(2018))
            // Endre barnetillegg midt i meldekortbehandlingen
            saksbehandler.leggTilOpplysning(
                DagpengenesStørrelse.barnetilleggetsStørrelse,
                Beløp(380.0),
                "",
                Gyldighetsperiode(25.juni(2018)),
            )

            // Verifiser at vi får ny og høyere sats fra og med 25. juni
            behandlingsresultatForslag {
                val satsPerDag = utbetalinger.toList().map { it["sats"].asInt() }
                val utbetalingPerDag = utbetalinger.toList().map { it["utbetaling"].asInt() }
                satsPerDag.shouldContainExactly(762, 762, 762, 762, 1074, 1074, 1074, 1074, 1074, 1074, 1074)
                utbetalingPerDag.shouldContainExactly(509, 510, 0, 0, 717, 717, 717, 717, 721, 0, 0)
            }
        }
    }

    @Test
    fun `økt barnetillegg gjelder fra neste meldekort`() {
        nyttScenario {
            inntektSiste12Mnd = 300000
            barn = listOf(ScenarioBarn(fødselsdato = 21.juni(2014), kvalifiserer = true))
        }.test {
            person.søkDagpenger(25.desember(2023))
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            person.sendInnMeldekort(1)
            meldekortBatch(markerFerdig = true)

            var satsFørNyttår = 0
            behandlingsresultat {
                satsFørNyttår = utbetalinger.toList().filter { it["dato"].asLocalDate() < 1.januar(2024) }.maxOf { it["sats"].asInt() }
                val satsEtterNyttår =
                    utbetalinger
                        .toList()
                        .filter { it["dato"].asLocalDate() >= 1.januar(2024) }
                        .maxOf { it["sats"].asInt() }

                satsEtterNyttår shouldBeGreaterThan satsFørNyttår
            }

            // Barnetilleggssatsen økes fra 35 til 36 kroner 1. januar 2024, første dag i meldekort 2 (se BarnetilleggSats)
            person.sendInnMeldekort(2)
            meldekortBatch(markerFerdig = true)

            var satsMeldekort2 = 0
            behandlingsresultat(3) {
                satsMeldekort2 =
                    utbetalinger.toList().filter { it["dato"].asLocalDate() >= 1.januar(2024) }.maxOf { it["sats"].asInt() }
            }

            satsMeldekort2 shouldBeGreaterThan satsFørNyttår
        }
    }

    @Test
    fun `arbeid over terskel 3 meldekort på rad`() {
        nyttScenario {
            inntektSiste12Mnd = 300000
        }.test {
            person.søkDagpenger(21.juni(2018))

            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            // Send inn meldekort (18. juni - 1. juli)
            person.sendInnMeldekort(1)
            meldekortBatch(markerFerdig = true)

            // Send inn meldekort hvor en har jobbet for mye (2. juli - 15. juli)
            person.sendInnMeldekort(2, timer = List(14) { 7 })
            meldekortBatch(markerFerdig = true)

            // Send inn meldekort hvor en har jobbet for mye (16. juli - 29. juli)
            person.sendInnMeldekort(3, timer = List(14) { 7 })
            meldekortBatch(markerFerdig = true)

            // Send inn meldekort hvor en har jobbet for mye (30. juli - 12. august)
            person.sendInnMeldekort(4, timer = List(14) { 7 })
            meldekortBatch(markerFerdig = false)

            saksbehandler.åpneAvklaringer().first().kode shouldBe JobbetOverTerskel.kode

            behandlingsresultatForslag {
                opplysninger(oppfyllerKravTilTaptArbeidstidIPerioden).last().verdi.verdi shouldBe false
                rettighetsperioder {
                    fra(21.juni(2018)) til 1.juli(2018) harRett true
                    fra(2.juli(2018)) harRett false
                }

                opplysning(RegistrertArbeidssøker.registrertArbeidssøker) {
                    fra(21.juni(2018)) verdi true
                }

                førteTil shouldBe Stans.toString()
            }
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()

            // Verifiser at vi kan håndtere melding om avsluttet arbeidssøkerperiode etter stans
            person.avsluttArbeidssøkerperiode(
                fastsattMeldingsdag = 4.juli(2018),
                avsluttetTidspunkt = 4.juli(2018).atTime(11, 21),
            )
            behovsløsere.løsTilForslag()

            // Stans på stans skal fortsatt være stans
            behandlingsresultat {
                førteTil shouldBe Endring.toString()
                rettighetsperioder {
                    fra(21.juni(2018)) til 1.juli(2018) harRett true
                    fra(2.juli(2018)) harRett false
                }
                opplysning(RegistrertArbeidssøker.registrertArbeidssøker) {
                    fra(21.juni(2018)) til 4.juli(2018) verdi true
                    fra(5.juli(2018)) verdi false
                }
            }

            person.søkDagpenger(13.august(2018))
            behovsløsere.løsTilForslag()
            saksbehandler.leggTilOpplysning(
                RegistrertArbeidssøker.oppyllerKravTilRegistrertArbeidssøker,
                true,
                "test",
                Gyldighetsperiode(13.august(2018)),
            )
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat {
                førteTil shouldBe Gjenopptak.toString()
                rettighetsperioder {
                    fra(21.juni(2018)) til 1.juli(2018) harRett true
                    fra(2.juli(2018)) til 12.august(2018) harRett false
                    fra(13.august(2018)) harRett true
                }
            }
        }
    }

    @Test
    fun `arbeid over terskel 3 meldekort på rad uten noe forbruk`() {
        nyttScenario {
            inntektSiste12Mnd = 300000
        }.test {
            person.søkDagpenger(21.juni(2018))

            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            // Send inn meldekort hvor en har jobbet for mye
            person.sendInnMeldekort(1, timer = List(14) { 7 })
            meldekortBatch(markerFerdig = true)

            // Send inn meldekort hvor en har jobbet for mye
            person.sendInnMeldekort(2, timer = List(14) { 7 })
            meldekortBatch(markerFerdig = true)

            // Send inn meldekort hvor en har jobbet for mye
            person.sendInnMeldekort(3, timer = List(14) { 7 })
            meldekortBatch(markerFerdig = false)

            saksbehandler.åpneAvklaringer().first().kode shouldBe JobbetOverTerskel.kode

            behandlingsresultatForslag {
                rettighetsperioder {
                    fra(21.juni(2018)) harRett false
                }
                // TODO: Burde det egentlig det?
                førteTil shouldBe Avslag.toString()
            }
        }
    }

    @Test
    fun `ny stans på 3 meldekort på rad etter gjenopptak starter ved første meldeperiode uten tapt arbeidstid`() {
        nyttScenario {
            inntektSiste12Mnd = 300000
        }.test {
            person.søkDagpenger(21.juni(2018))

            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            person.sendInnMeldekort(1)
            meldekortBatch(markerFerdig = true)

            // Første stans (2. juli)
            person.sendInnMeldekort(2, timer = List(14) { 7 })
            meldekortBatch(markerFerdig = true)
            person.sendInnMeldekort(3, timer = List(14) { 7 })
            meldekortBatch(markerFerdig = true)
            val meldekortNr4 = person.sendInnMeldekort(4, timer = List(14) { 7 })
            meldekortBatch(markerFerdig = false)
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            this.meldekortFerdig(MeldekortId(meldekortNr4.toString()))

            behandlingsresultat(5) {
                rettighetsperioder {
                    fra(21.juni(2018)) til 1.juli(2018) harRett true
                    fra(2.juli(2018)) harRett false
                }
            }

            person.søkGjenopptak(13.august(2018))
            behovsløsere.løsTilForslag()

            saksbehandler.leggTilOpplysning(
                trePåfølgendePerioderUtenTilstrekkeligTap,
                true,
                gyldighetsperiode = Gyldighetsperiode(13.august(2018)),
            )
            behovsløsere.løsTilForslag()

            behandlingsresultatForslag {
                rettighetsperioder {
                    fra(21.juni(2018)) til 1.juli(2018) harRett true
                    fra(2.juli(2018)) til 12.august(2018) harRett false
                    fra(13.august(2018)) harRett true
                }
            }
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            person.sendInnMeldekort(5)
            meldekortBatch(markerFerdig = true)

            // Andre stans (27. august)
            person.sendInnMeldekort(6, timer = List(14) { 7 })
            meldekortBatch(markerFerdig = true)
            person.sendInnMeldekort(7, timer = List(14) { 7 })
            meldekortBatch(markerFerdig = true)
            val meldekortNr8 = person.sendInnMeldekort(8, timer = List(14) { 7 })
            meldekortBatch(markerFerdig = false)
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            this.meldekortFerdig(MeldekortId(meldekortNr8.toString()))

            behandlingsresultat {
                rettighetsperioder {
                    fra(21.juni(2018)) til 1.juli(2018) harRett true
                    fra(2.juli(2018)) til 12.august(2018) harRett false
                    fra(13.august(2018)) til 26.august(2018) harRett true
                    fra(27.august(2018)) harRett false
                }
            }
        }
    }

    @Test
    fun `Beregne meldekort etter stans og gjenopptak der meldekortet treffer perioden etter stansen og før gjenopptaket`() {
        nyttScenario {
            inntektSiste12Mnd = 300000
        }.test {
            person.søkDagpenger(1.januar(2018))

            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            person.sendInnMeldekort(1)
            meldekortBatch(markerFerdig = true)
            person.sendInnMeldekort(2)
            meldekortBatch(markerFerdig = true)

            behandlingsresultat(3) {
                utbetalinger shouldHaveSize 28
            }

            saksbehandler.lagBehandling(1.februar(2018))
            saksbehandler.leggTilOpplysning(
                Opphold.oppholdINorge,
                false,
                "test",
                Gyldighetsperiode(1.februar(2018)),
            )
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()
            behandlingsresultat(4) {
                rettighetsperioder.size shouldBe 2
            }

            person.søkGjenopptak(12.februar(2018))
            saksbehandler.leggTilOpplysning(
                Opphold.oppholdINorge,
                true,
                "test",
                Gyldighetsperiode(12.februar(2018)),
            )
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat(5) {
                rettighetsperioder {
                    fra(1.januar(2018)) til 31.januar(2018) harRett true
                    fra(1.februar(2018)) til 11.februar(2018) harRett false
                    fra(12.februar(2018)) harRett true
                }
            }

            person.sendInnMeldekort(3)
            meldekortBatch(markerFerdig = true)

            behandlingsresultat(6) {
                utbetalinger.shouldHaveSize(31)
            }

            person.sendInnMeldekort(4)
            meldekortBatch(markerFerdig = true)

            behandlingsresultat(7) {
                utbetalinger.shouldHaveSize(45)
            }
        }
    }

    @Test
    fun `Korrigerer fra arbeid til syk`() {
        nyttScenario {
            inntektSiste12Mnd = 300000
        }.test {
            person.søkDagpenger(1.januar(2018))

            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            // Originalt meldekort: Ingen aktivitet
            val meldekortId = person.sendInnMeldekort(1)
            meldekortBatch(markerFerdig = true)

            behandlingsresultat(2) {
                with(opplysninger(Beregning.forbruk)) {
                    this shouldHaveSize 14

                    // Første dag i meldekort
                    this.first().gyldigFraOgMed shouldBe 1.januar(2018)

                    // Alle forbruksdager siden det ikke er meldt noen aktivitet
                    this.count { it.verdi.verdi == true } shouldBe 10

                    // Siste dag i meldekort
                    this.last().gyldigFraOgMed shouldBe 14.januar(2018)
                }
            }

            // Korrigering: dag 1 endres fra arbeid til syk
            val korrigerteAktiviteter = MutableList<MeldekortAktivitet>(14) { MeldekortAktivitet.IngenAktivitet }
            korrigerteAktiviteter[0] = MeldekortAktivitet.Syk
            person.sendInnMeldekort(1, korrigeringAv = meldekortId, aktiviteter = korrigerteAktiviteter)
            meldekortBatch(markerFerdig = false)

            behandlingsresultatForslag(3) {
                with(opplysninger(Beregning.arbeidsdag)) {
                    this.count { it.verdi.verdi == false } shouldBe 1
                }
                with(opplysninger(Beregning.forbruk)) {
                    this shouldHaveSize 14

                    // Første dag i meldekort
                    this.first().gyldigFraOgMed shouldBe 1.januar(2018)

                    // Alle bortsett fra sykedagen skal være forbruksdager
                    this.count { it.verdi.verdi == true } shouldBe 9

                    // Siste dag i meldekort
                    this.last().gyldigFraOgMed shouldBe 14.januar(2018)
                }
            }
        }
    }

    @Test
    fun `Korrigerer fra arbeid til syk med korrigering og gjennopptak`() {
        nyttScenario {
            inntektSiste12Mnd = 300000
        }.test {
            person.søkDagpenger(30.mars(2026))
            behovsløsere.løsTilForslag()
            saksbehandler.leggTilOpplysning(
                TapAvArbeidsinntektOgArbeidstid.kravPåLønn,
                false,
                "test",
                Gyldighetsperiode(30.mars(2026), 12.april(2026)),
            )
            behovsløsere.løsTilForslag()
            saksbehandler.leggTilOpplysning(
                TapAvArbeidsinntektOgArbeidstid.kravPåLønn,
                true,
                "test",
                Gyldighetsperiode(13.april(2026), 26.april(2026)),
            )
            behovsløsere.løsTilForslag()
            saksbehandler.leggTilOpplysning(
                TapAvArbeidsinntektOgArbeidstid.kravPåLønn,
                false,
                "test",
                Gyldighetsperiode(27.april(2026), 24.mai(2026)),
            )
            behovsløsere.løsTilForslag()
            saksbehandler.leggTilOpplysning(
                TapAvArbeidsinntektOgArbeidstid.kravPåLønn,
                true,
                "test",
                Gyldighetsperiode(25.mai(2026)),
            )
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat {
                rettighetsperioder.size shouldBe 4
            }

            // Originalt meldekort: Ingen aktivitet
            person.sendInnMeldekort(1)
            meldekortBatch(markerFerdig = true)
            person.sendInnMeldekort(2)
            meldekortBatch(markerFerdig = true)
            val meldekortId = person.sendInnMeldekort(4) // Bruker har ikke sendt inn meldekort
            meldekortBatch(markerFerdig = true)

            saksbehandler.lukkAlleAvklaringer()

            behandlingsresultat(3) {
                with(opplysninger(Beregning.forbruk)) {
                    this shouldHaveSize 28

                    // Første dag i meldekort
                    this.first().gyldigFraOgMed shouldBe 30.mars(2026)

                    // Alle forbruksdager siden det ikke er meldt noen aktivitet
                    this.count { it.verdi.verdi == true } shouldBe 20

                    // Siste dag i meldekort
                    this.last().gyldigFraOgMed shouldBe 24.mai(2026)
                }
            }

            person.søkGjenopptak(11.juni(2026))
            behovsløsere.løsTilForslag()

            saksbehandler.leggTilOpplysning(
                TapAvArbeidsinntektOgArbeidstid.kravPåLønn,
                false,
                "test",
                Gyldighetsperiode(
                    11.juni(2026),
                    11.juni(2026),
                ),
            )
            behovsløsere.løsTilForslag()

            saksbehandler.leggTilOpplysning(
                TapAvArbeidsinntektOgArbeidstid.kravPåLønn,
                true,
                "test",
                Gyldighetsperiode(
                    12.juni(2026),
                ),
            )

            behovsløsere.løsTilForslag()

            behandlingsresultatForslag {
                rettighetsperioder.size shouldBe 6
            }

            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            // Korrigering: dag 1 endres fra arbeid til syk
            val korrigerteAktiviteter = MutableList<MeldekortAktivitet>(14) { MeldekortAktivitet.IngenAktivitet }
            korrigerteAktiviteter[0] = MeldekortAktivitet.Syk
            person.sendInnMeldekort(4, korrigeringAv = meldekortId, aktiviteter = korrigerteAktiviteter)
            meldekortBatch(markerFerdig = false)

            behandlingsresultatForslag {
                with(opplysninger(Beregning.forbruk)) {
                    this shouldHaveSize 28
                    // Første dag i meldekort
                    this.first().gyldigFraOgMed shouldBe 30.mars(2026)

                    // Alle bortsett fra sykedagen skal være forbruksdager
                    this.count { it.verdi.verdi == true } shouldBe 19
                    // Siste dag i meldekort
                    this.last().gyldigFraOgMed shouldBe 24.mai(2026)
                }
            }
        }
    }

    // Dette er et behov for POPP i framtida. De trenger å vite hvor mye som er utbetalt som dagpenger ekslusive barnetillegg
    @Test
    fun `beregning av hvor mye barnetillegg utgjør av utbetalt`() {
        nyttScenario {
            inntektSiste12Mnd = 300000
            barn = listOf(ScenarioBarn(fødselsdato = 21.juni(2014), kvalifiserer = true))
        }.test {
            person.søkDagpenger(18.juni(2018))
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            // Send inn meldekort
            person.sendInnMeldekort(1)
            meldekortBatch(markerFerdig = true)
            person.sendInnMeldekort(2, timer = List(14) { 2 })
            meldekortBatch(markerFerdig = true)
            person.sendInnMeldekort(3, timer = List(14) { 2 })
            meldekortBatch(markerFerdig = true)
            person.sendInnMeldekort(4, timer = List(14) { 2 })
            meldekortBatch(markerFerdig = true)

            behandlingsresultat(5) {
                val bruttoUtbetalt = opplysninger(Beregning.utbetalingForPeriode).sumOf { it.verdi.verdi as Int }
                bruttoUtbetalt shouldBe 19659

                val alleBarnetillegg = opplysninger(DagpengenesStørrelse.barnetillegg)
                val snittBarnetillegg = alleBarnetillegg.sumOf { it.verdi.verdi as Int } / alleBarnetillegg.size
                snittBarnetillegg shouldBe 17

                val dagerMedForbruk = opplysninger(Beregning.forbruk).count { it.verdi.verdi == true }
                val totalBarnetillegg = dagerMedForbruk * snittBarnetillegg
                totalBarnetillegg shouldBe 680

                val gradering = opplysninger(Beregning.prosentfaktor)
                val snittGradering = gradering.sumOf { it.verdi.verdi as Double } / gradering.size
                snittGradering shouldBe 0.7200000000000002

                val andelBarnetillegg = round(totalBarnetillegg * snittGradering)
                andelBarnetillegg shouldBe 490
            }
        }
    }

    @Test
    fun `meldekort med utdanning uten godkjent utdanning gir avklaring som gir stans`() {
        nyttScenario {
            inntektSiste12Mnd = 300000
        }.test {
            person.søkDagpenger(11.juni(2018))
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            // Send inn meldekort
            person.sendInnMeldekort(1)
            meldekortBatch(markerFerdig = true)
            person.sendInnMeldekort(2, aktiviteter = listOf(MeldekortAktivitet.Utdanning(timer = 0)))
            meldekortBatch(markerFerdig = false)

            behandlingsresultatForslag(3) {
                // Første mandag i meldekort 2 er 25.juni
                rettighetsperioder {
                    fra(11.juni(2018)) til 24.juni(2018) harRett true
                    fra(25.juni(2018)) til 25.juni(2018) harRett false
                    fra(26.juni(2018)) harRett true
                }
                opplysninger(Beregning.forbruk) {
                    filter { it.verdi.verdi == true } shouldHaveSize 19
                }
            }

            person.avklaringer.map { it.kode } shouldContain "MeldekortMedUtdanning"
        }
    }

    @Test
    fun `avklaring om meldekort med utdanning forsvinner når tiltak legges inn av ekstern tjeneste`() {
        nyttScenario {
            inntektSiste12Mnd = 300000
        }.test {
            person.søkDagpenger(11.juni(2018))
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            person.sendInnMeldekort(1)
            meldekortBatch(markerFerdig = true)
            person.sendInnMeldekort(2, aktiviteter = listOf(MeldekortAktivitet.Utdanning(timer = 0)))
            meldekortBatch(markerFerdig = false)

            saksbehandler.åpneAvklaringer().map { it.kode } shouldContain "MeldekortMedUtdanning"

            // En ekstern tjeneste lytter på avklaringen og legger inn tiltak for dagen det er meldt utdanning
            saksbehandler.leggTilOpplysning(
                deltakelseIArbeidsmarkedstiltak,
                true,
                "Tiltak fra register",
                Gyldighetsperiode(25.juni(2018), 8.juli(2018)),
            )

            saksbehandler.åpneAvklaringer().map { it.kode } shouldNotContain "MeldekortMedUtdanning"

            behandlingsresultatForslag(4) {
                rettighetsperioder {
                    fra(11.juni(2018)) harRett true
                }
            }
        }
    }

    @Test
    fun `rekjøring fører ikke til duplikate opplysninger`() {
        nyttScenario {
            inntektSiste12Mnd = 300000
        }.test {
            person.søkDagpenger(11.juni(2018))
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            // Send inn meldekort
            person.sendInnMeldekort(1)
            meldekortBatch(markerFerdig = true)
            person.sendInnMeldekort(2, aktiviteter = listOf(MeldekortAktivitet.Utdanning(timer = 0)))
            meldekortBatch(markerFerdig = false)

            val antallOpplysninger = antallLagredeOpplysninger()
            repeat(3) { saksbehandler.rekjørBehandling() }
            antallLagredeOpplysninger() shouldBe antallOpplysninger
        }
    }

    @Test
    @Disabled("Tiltak bakover i tid")
    fun `meldekort med utdanning hvor tiltaksregisteret svarer med perioder utenfor og innenfor meldeperioden`() {
        // Simulerer en app som lytter på MeldekortMedUtdanning-avklaringen, slår opp i tiltaksregisteret
        // og svarer med en liste av tiltaksperioder. Her ligger periodene både bak og fram i tid i
        // forhold til meldeperioden som beregnes (25.juni - 8.juli 2018), samt én periode som treffer
        // midt i meldeperioden.
        nyttScenario {
            inntektSiste12Mnd = 300000
        }.test {
            person.søkDagpenger(11.juni(2018))
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            // Send inn meldekort
            person.sendInnMeldekort(1)
            meldekortBatch(markerFerdig = true)
            person.sendInnMeldekort(2, aktiviteter = listOf(MeldekortAktivitet.Utdanning(timer = 0)))
            meldekortBatch(markerFerdig = false)

            behandlingsresultatForslag(3) {
                // Første mandag i meldekort 2 er 25.juni
                rettighetsperioder {
                    fra(11.juni(2018)) til 24.juni(2018) harRett true
                    fra(25.juni(2018)) harRett false
                }
            }

            person.avklaringer.map { it.kode } shouldContain "MeldekortMedUtdanning"

            // Tiltaksregisteret svarer med tre perioder - én langt bak i tid, én fram i tid,
            // og én som treffer midt i meldeperioden (25.juni - 8.juli 2018).
            saksbehandler.leggTilOpplysning(
                deltakelseIArbeidsmarkedstiltak,
                true,
                "Tiltak fra register (historisk)",
                // Må ligge etter søknadstidspunktet (11.juni) og innenfor en periode med rett,
                // ellers finnes det ikke data å knytte opplysningen til.
                Gyldighetsperiode(12.juni(2018), 20.juni(2018)),
            )
            saksbehandler.leggTilOpplysning(
                deltakelseIArbeidsmarkedstiltak,
                true,
                "Tiltak fra register (i meldeperioden)",
                Gyldighetsperiode(25.juni(2018), 2.juli(2018)),
            )
            saksbehandler.leggTilOpplysning(
                tarUtdanning,
                false,
                "Tiltak fra register (i meldeperioden)",
                Gyldighetsperiode(26.juni(2018)),
            )
            saksbehandler.leggTilOpplysning(
                deltakelseIArbeidsmarkedstiltak,
                true,
                "Tiltak fra register (framtidig)",
                Gyldighetsperiode(1.august(2018), 1.september(2018)),
            )

            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat(3) {
                // Perioden 28.juni-2.juli dekkes av tiltak, og gir dermed rett i den delen av meldeperioden
                rettighetsperioder {
                    fra(11.juni(2018)) harRett true
                }

                opplysninger(deltakelseIArbeidsmarkedstiltak) {
                    // Utgangspunkt (false) + de tre periodene fra registeret
                    shouldHaveSize(4)
                    count { it.verdi.verdi == true } shouldBe 3
                }
            }
        }
    }

    @Test
    fun `meldekort med utdanning og godkjent utdanning går automatisk`() {
        nyttScenario {
            inntektSiste12Mnd = 300000
            oppgirUtdanning = true
        }.test {
            person.søkDagpenger(18.juni(2018))
            behovsløsere.løsTilForslag()
            saksbehandler.leggTilOpplysning(godkjentUnntakForUtdanning, true, "Ser topp ut", Gyldighetsperiode(18.juni(2018)))
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            // Send inn meldekort
            person.sendInnMeldekort(1, aktiviteter = listOf(MeldekortAktivitet.Utdanning(timer = 0)))
            meldekortBatch(markerFerdig = true)

            behandlingsresultat(2) {
                opplysninger(Beregning.forbruk) {
                    this shouldHaveSize 14
                }
            }
            person.avklaringer.map { it.kode } shouldNotContain "MeldekortMedUtdanning"
        }
    }

    @Test
    fun `stanses fram i tid for siste meldekort`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
        }.test {
            person.søkDagpenger(21.juni(2018))
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat(1) {
                rettighetsperioder {
                    fra(21.juni(2018)) harRett true
                }
            }

            person.sendInnMeldekort(1)
            meldekortBatch(markerFerdig = true)

            val fastsattMeldedato = person.fastsattMeldedato(2)
            person.avsluttArbeidssøkerperiode(
                fastsattMeldingsdag = fastsattMeldedato,
                avsluttetTidspunkt = fastsattMeldedato.plusDays(5).atTime(12, 21),
                manueltAvregistrert = true,
            )
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()

            behandlingsresultat(3) {
                rettighetsperioder shouldHaveSize 2

                førteTil shouldBe "Stans"

                with(rettighetsperioder[0]) {
                    harRett shouldBe true
                    fraOgMed shouldBe 21.juni(2018)
                    tilOgMed shouldBe 7.juli(2018)
                }
                with(rettighetsperioder[1]) {
                    harRett shouldBe false
                    fraOgMed shouldBe 8.juli(2018)
                    tilOgMed shouldBe null
                }
            }

            person.sendInnMeldekort(2)
            meldekortBatch(markerFerdig = true)

            behandlingsresultat(4) {
                rettighetsperioder shouldHaveSize 2

                førteTil shouldBe "Endring"
            }
        }
    }

    @Test
    fun `alle dager er fravær`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
        }.test {
            person.søkDagpenger(1.juni(2018))
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat(1) {
                opplysninger(PermitteringFastsetting.innenforFritaksperioden).shouldBeEmpty()
            }

            val aktiviteter = MutableList<MeldekortAktivitet>(14) { MeldekortAktivitet.Fravær }
            person.sendInnMeldekort(1, aktiviteter = aktiviteter)
            meldekortBatch(markerFerdig = true)

            behandlingsresultat {
                opplysninger(Beregning.forbruk) {
                    this shouldHaveSize 14
                    all { it.verdi.verdi as Boolean } shouldBe false
                }
                opplysninger(Beregning.sisteForbruksdag).shouldBeEmpty()
            }
        }
    }

    @Test
    fun `Barn blir 18 under meldekortberegning`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
            barn =
                listOf(
                    ScenarioBarn(fødselsdato = 8.juni(2008), kvalifiserer = true), // Barn 1 er 18 år 8.juni 2026
                    ScenarioBarn(fødselsdato = 1.juni(2012), kvalifiserer = true), // Barn 2 er 18 år 1.juni 2030
                )
        }.test {
            person.søkDagpenger(1.juni(2026))
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            person.sendInnMeldekort(1)
            meldekortBatch(markerFerdig = true)
            behandlingsresultat {
                rettighetsperioder.single().tilOgMed shouldBe null

                opplysninger(Beregning.forbruk) {
                    this shouldHaveSize 14
                }
                opplysning(DagpengenesStørrelse.barnetillegg) {
                    fra(1.juni(2026)) til 7.juni(2026) verdi Beløp(76) // 7. juni er siste dag med barnetillegg for 2 barn
                    fra(8.juni(2026)) til 31.mai(2030) verdi Beløp(38) // 8. juni er første dag med barnetillegg for 1 barn
                }

                opplysninger(Egenandel.egenandel) {
                    this shouldHaveSize 1
                }

                opplysninger(DagpengenesStørrelse.barnSomGirTillegg) {
                    this shouldHaveSize 2
                    first().gyldigTilOgMed shouldBe 7.juni(2026) // 7. juni er siste dag med barnetillegg for 2 barn
                    last().gyldigFraOgMed shouldBe 8.juni(2026) // 8. juni er første dag med barnetillegg for 1 barn
                }
                opplysning(DagpengenesStørrelse.dagsatsEtterSamordningMedBarnetillegg) {
                    fra(1.juni(2026)) til 7.juni(2026) verdi Beløp(1335)
                    fra(8.juni(2026)) til 31.mai(2030) verdi Beløp(1297)
                }
                val satsPerDag = utbetalinger.toList().map { it["sats"].asInt() }
                val utbetalingPerDag = utbetalinger.toList().map { it["utbetaling"].asInt() }
                satsPerDag.shouldContainExactly(1335, 1335, 1335, 1335, 1335, 1335, 1335, 1297, 1297, 1297, 1297, 1297, 1297, 1297)
                utbetalingPerDag.shouldContainExactly(928, 928, 928, 928, 932, 0, 0, 902, 902, 902, 902, 903, 0, 0)
            }
        }
    }

    @Test
    fun `Avklaring på en allerede behandlet meldekort uavhengig av rekkefølge`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
        }.test {
            person.søkDagpenger(1.juni(2026))
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            val meldekort1 = person.sendInnMeldekort(1)
            meldekortBatch(markerFerdig = true)

            val meldekort2 = person.sendInnMeldekort(2)
            meldekortBatch(markerFerdig = true)

            val korrigertMeldekort2 =
                person.sendInnMeldekort(
                    1,
                    korrigeringAv = meldekort1,
                    aktiviteter = listOf(MeldekortAktivitet.Arbeid(timer = 7), MeldekortAktivitet.Arbeid(timer = 7)),
                )
            meldekortBatch(markerFerdig = false)
            saksbehandler.åpneAvklaringer().shouldNotBeEmpty()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()
            meldekortFerdig(MeldekortId(korrigertMeldekort2.toString()))

            person.sendInnMeldekort(
                2,
                korrigeringAv = meldekort2,
                aktiviteter = listOf(MeldekortAktivitet.Arbeid(timer = 7), MeldekortAktivitet.Arbeid(timer = 7)),
            )

            meldekortBatch(markerFerdig = false)
            saksbehandler.åpneAvklaringer().shouldNotBeEmpty()
            saksbehandler.åpneAvklaringer().map { it.kode } shouldContainExactly listOf("KorrigeringUtbetaltPeriode")
        }
    }
}
