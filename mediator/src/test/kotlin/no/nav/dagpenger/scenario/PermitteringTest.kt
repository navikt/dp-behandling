package no.nav.dagpenger.scenario

import io.kotest.inspectors.forAll
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import no.nav.dagpenger.mediator.august
import no.nav.dagpenger.mediator.juli
import no.nav.dagpenger.mediator.juni
import no.nav.dagpenger.mediator.november
import no.nav.dagpenger.mediator.oktober
import no.nav.dagpenger.mediator.september
import no.nav.dagpenger.opplysning.Avgjørelse.Endring
import no.nav.dagpenger.opplysning.Avgjørelse.Gjenopptak
import no.nav.dagpenger.opplysning.Avgjørelse.Stans
import no.nav.dagpenger.opplysning.Gyldighetsperiode
import no.nav.dagpenger.opplysning.verdier.Periode
import no.nav.dagpenger.regel.Avklaringspunkter.JobbetOverTerskel
import no.nav.dagpenger.regel.regelsett.beregning.Beregning
import no.nav.dagpenger.regel.regelsett.fastsetting.PermitteringFastsetting
import no.nav.dagpenger.regel.regelsett.fastsetting.PermitteringFastsetting.forbruktPermittering
import no.nav.dagpenger.regel.regelsett.fastsetting.PermitteringFastsetting.gjenståendePermittering
import no.nav.dagpenger.regel.regelsett.fastsetting.PermitteringFastsetting.innenforFritaksperioden
import no.nav.dagpenger.regel.regelsett.prosessvilkår.OmgjøringUtenKlage
import no.nav.dagpenger.regel.regelsett.prosessvilkår.OmgjøringUtenKlageValg.skalOmgjøringUtenKlageVurderes
import no.nav.dagpenger.regel.regelsett.vilkår.Permittering.oppfyllerKravetTilPermittering
import no.nav.dagpenger.regel.regelsett.vilkår.RegistrertArbeidssøker
import no.nav.dagpenger.regel.regelsett.vilkår.RegistrertArbeidssøker.oppyllerKravTilRegistrertArbeidssøker
import no.nav.dagpenger.regel.regelsett.vilkår.Rettighetstype.skalPermitteringVurderes
import no.nav.dagpenger.regel.regelsett.vilkår.Søknadstidspunkt.prøvingsdato
import no.nav.dagpenger.regel.regelsett.vilkår.Søknadstidspunkt.søknadIdOpplysningstype
import no.nav.dagpenger.regel.regelsett.vilkår.Søknadstidspunkt.ønsketdato
import no.nav.dagpenger.regel.regelsett.vilkår.TapAvArbeidsinntektOgArbeidstid.kravTilTapAvArbeidsinntekt
import no.nav.dagpenger.scenario.SimulertDagpengerSystem.Companion.nyttScenario
import no.nav.dagpenger.scenario.assertions.Opplysningsperiode
import org.junit.jupiter.api.Test
import java.time.LocalDate

class PermitteringTest {
    @Test
    fun `tester innvilgelse ved permittering og beregning av forbruk`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
            permittering = true
        }.test {
            person.søkDagpenger(21.juni(2018))

            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat(1) {
                utfall shouldBe true

                opplysning(PermitteringFastsetting.permitteringsperiode) {
                    fra(21.juni(2018)) verdi 26
                }
            }

            person.sendInnMeldekort(1)
            meldekortBatch()

            behandlingsresultat(2) {
                utfall shouldBe true

                opplysning(PermitteringFastsetting.permitteringsperiode) {
                    fra(21.juni(2018)) verdi 26
                }
                with(opplysninger(PermitteringFastsetting.forbruktPermittering)) {
                    this.last().verdi.verdi shouldBe 7
                }
                with(opplysninger(gjenståendePermittering)) {
                    this.last().verdi.verdi shouldBe 123
                }
            }

            person.sendInnMeldekort(2)
            meldekortBatch()

            behandlingsresultat(3) {
                with(opplysninger(PermitteringFastsetting.forbruktPermittering)) {
                    this.last().verdi.verdi shouldBe 17
                }
                with(opplysninger(gjenståendePermittering)) {
                    this.last().verdi.verdi shouldBe 113
                }
            }
        }
    }

    @Test
    fun `rett fra før omgjøring beholdes når permittering slår inn senere`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
        }.test {
            person.søkDagpenger(21.juni(2018))

            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            person.sendInnMeldekort(1)
            meldekortBatch(markerFerdig = true)

            saksbehandler.omgjørBehandling(3.juli(2018))
            saksbehandler.leggTilOpplysning(
                skalPermitteringVurderes,
                false,
                "Permittering vurderes",
                Gyldighetsperiode(21.juni(2018), 2.juli(2018)),
            )
            saksbehandler.leggTilOpplysning(
                skalPermitteringVurderes,
                true,
                "Permittering vurderes",
                Gyldighetsperiode(3.juli(2018)),
            )
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat(3) {
                rettighetsperioder shouldHaveSize 1
                rettighetsperioder.forAll { it.harRett shouldBe true }
            }
        }
    }

    @Test
    fun `tester innvilgelse av permittering på løpende sak`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
        }.test {
            person.søkDagpenger(21.juni(2018))

            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat(1) { utfall shouldBe true }

            person.sendInnMeldekort(1)
            meldekortBatch()

            behandlingsresultat(2) { utfall shouldBe true }

            // meldesyklus = 18.06 -> 01.07
            saksbehandler.omgjørBehandling(3.juli(2018))
            saksbehandler.leggTilOpplysning(
                skalPermitteringVurderes,
                true,
                "Permittering vurderes",
                Gyldighetsperiode(3.juli(2018)),
            )
            behovsløsere.løsTilForslag() shouldHaveSize 0
            saksbehandler.leggTilOpplysning(
                skalPermitteringVurderes,
                false,
                "Permittering vurderes",
                Gyldighetsperiode(6.juli(2018)),
            )
            behovsløsere.løsTilForslag() shouldHaveSize 0

            saksbehandler.lukkAlleAvklaringer() shouldHaveSize 1
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat(3) {
                opplysninger(skalPermitteringVurderes) {
                    this[0].verdi.verdi shouldBe false
                    this[1].verdi.verdi shouldBe true
                    this[2].verdi.verdi shouldBe false
                }
                opplysninger(oppfyllerKravetTilPermittering) {
                    this.single().verdi.verdi shouldBe true
                }
            }

            person.sendInnMeldekort(2)
            meldekortBatch()

            behandlingsresultat(4) {
                with(opplysninger(forbruktPermittering)) {
                    this.last().verdi.verdi shouldBe 3
                }
                with(opplysninger(gjenståendePermittering)) {
                    this.last().verdi.verdi shouldBe 127
                }
            }
        }
    }

    @Test
    fun `tester dev-sak som prøver å innvilge permittering på løpende sak`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
        }.test {
            person.søkDagpenger(21.juni(2018))

            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat(1) { utfall shouldBe true }

            person.sendInnMeldekort(1)
            meldekortBatch()

            behandlingsresultat(2) { utfall shouldBe true }

            // meldesyklus = 18.06 -> 01.07
            saksbehandler.omgjørBehandling(3.juli(2018))
            saksbehandler.leggTilOpplysning(
                skalPermitteringVurderes,
                true,
                "Permittering vurderes",
                Gyldighetsperiode(3.juli(2018), 6.juli(2018)),
            )
            saksbehandler.leggTilOpplysning(
                skalPermitteringVurderes,
                false,
                "Permittering vurderes",
                Gyldighetsperiode(11.juli(2018)),
            )
            // Saksbehandler har allerede svart for hele perioden, så vi spør ikke bruker om permittering på nytt
            behovsløsere.løsTilForslag() shouldHaveSize 0

            saksbehandler.lukkAlleAvklaringer() shouldHaveSize 1
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat(3) {
                opplysninger(skalPermitteringVurderes) {
                    this.map { it.verdi.verdi to it.gyldigFraOgMed } shouldBe
                        listOf(
                            false to 21.juni(2018),
                            true to 3.juli(2018),
                            false to 7.juli(2018),
                            false to 11.juli(2018),
                        )
                }
                opplysninger(oppfyllerKravetTilPermittering) {
                    this.last().verdi.verdi shouldBe true
                }
            }

            person.sendInnMeldekort(2)
            meldekortBatch()

            behandlingsresultat(4) {
                with(opplysninger(forbruktPermittering)) {
                    this.last().verdi.verdi shouldBe 4
                }
                with(opplysninger(gjenståendePermittering)) {
                    this.last().verdi.verdi shouldBe 126
                }
            }
        }
    }

    @Test
    fun `tester pause av permittering og beregning av forbruk`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
            permittering = true
        }.test {
            person.søkDagpenger(21.juni(2018))

            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat(1) {
                utfall shouldBe true

                opplysning(PermitteringFastsetting.permitteringsperiode) {
                    fra(21.juni(2018)) verdi 26
                }
            }

            person.sendInnMeldekort(1)
            meldekortBatch()

            behandlingsresultat(2) {
                utfall shouldBe true

                with(opplysninger(PermitteringFastsetting.forbruktPermittering)) {
                    this.last().verdi.verdi shouldBe 7
                }
                with(opplysninger(gjenståendePermittering)) {
                    this.last().verdi.verdi shouldBe 123
                }
            }

            // Stanser permittering og forbruker bare ordinær
            saksbehandler.lagBehandling(2.juli(2018))
            saksbehandler.leggTilOpplysning(
                skalPermitteringVurderes,
                false,
                "Permitteringen er satt på pause",
                Gyldighetsperiode(2.juli(2018)),
            )
            saksbehandler.leggTilOpplysning(
                oppfyllerKravetTilPermittering,
                false,
                "Permitteringen er satt på pause",
                Gyldighetsperiode(2.juli(2018)),
            )
            // Når permitteringen er pauset må kravet til lønn vurderes, så behovet sendes først nå
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat(3) {
                // Ja fra søknaden består frem til saksbehandler legger inn nei fra pausen
                opplysninger(skalPermitteringVurderes) {
                    this.map { it.verdi.verdi to it.gyldigFraOgMed } shouldBe
                        listOf(true to 21.juni(2018), false to 2.juli(2018))
                }

                // Opplysningen skjules fra pausen starter, og beholdes i perioden hvor permittering ble vurdert
                with(opplysninger(oppfyllerKravetTilPermittering)) {
                    this.last().verdi.verdi shouldBe true
                    this.last().gyldigTilOgMed shouldBe 1.juli(2018)
                }
            }

            // Sender meldekort som ikke-permittert
            person.sendInnMeldekort(2)
            meldekortBatch()

            behandlingsresultat(4) {
                // Opplysningen skjules fra pausen starter, og beholdes i perioden hvor permittering ble vurdert
                with(opplysninger(oppfyllerKravetTilPermittering)) {
                    this.last().verdi.verdi shouldBe true
                    this.last().gyldigTilOgMed shouldBe 1.juli(2018)
                }
                with(opplysninger(PermitteringFastsetting.forbruktPermittering)) {
                    this.last().verdi.verdi shouldBe 7
                }
                with(opplysninger(gjenståendePermittering)) {
                    this.last().verdi.verdi shouldBe 123
                }
            }

            // Blir permittert igjen
            saksbehandler.lagBehandling(16.juli(2018))
            saksbehandler.leggTilOpplysning(
                skalPermitteringVurderes,
                true,
                "Permitteringen er startet igjen",
                Gyldighetsperiode(16.juli(2018)),
            )
            saksbehandler.leggTilOpplysning(
                oppfyllerKravetTilPermittering,
                true,
                "Permitteringen er startet igjen",
                Gyldighetsperiode(16.juli(2018)),
            )
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat(5) {}

            person.sendInnMeldekort(3)
            meldekortBatch()

            behandlingsresultat(6) {
                with(opplysninger(PermitteringFastsetting.forbruktPermittering)) {
                    this.last().verdi.verdi shouldBe 17
                }
                with(opplysninger(gjenståendePermittering)) {
                    this.last().verdi.verdi shouldBe 113
                }
            }
        }
    }

    @Test
    fun `nedjustering av tildelingsgrunnlag med senere virkningsdato skal ikke telles om igjen for allerede prosesserte meldeperioder`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
            permittering = true
        }.test {
            person.søkDagpenger(21.juni(2018))

            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat(1) {
                utfall shouldBe true

                opplysning(PermitteringFastsetting.permitteringsperiode) {
                    fra(21.juni(2018)) verdi 26
                }
            }

            // Meldeperiode 1: forbruker 7 av 130 dager (26 uker) med kapasitet 26 uker.
            person.sendInnMeldekort(1)
            meldekortBatch()

            behandlingsresultat(2) {
                with(opplysninger(PermitteringFastsetting.forbruktPermittering)) {
                    this.last().verdi.verdi shouldBe 7
                }
                with(opplysninger(gjenståendePermittering)) {
                    this.last().verdi.verdi shouldBe 123
                }
            }

            // Meldeperiode 2: forbruker totalt 17 av 130 dager, fortsatt med kapasitet 26 uker.
            person.sendInnMeldekort(2)
            meldekortBatch()

            behandlingsresultat(3) {
                with(opplysninger(PermitteringFastsetting.forbruktPermittering)) {
                    this.last().verdi.verdi shouldBe 17
                }
                with(opplysninger(gjenståendePermittering)) {
                    this.last().verdi.verdi shouldBe 113
                }
            }

            // Saksbehandler omgjør behandlingen og nedjusterer tildelingsgrunnlaget fra 26 til 20 uker,
            // men KUN med virkning fra 16. juli - altså *etter* at meldeperiode 1 og 2 allerede er
            // ferdig behandlet med kapasitet 26 uker (130 dager).
            saksbehandler.omgjørBehandling(21.juni(2018))
            saksbehandler.leggTilOpplysning(
                PermitteringFastsetting.permitteringsperiode,
                20,
                "Nedjustering av permitteringsperiode, gjelder fra 16. juli",
                Gyldighetsperiode(16.juli(2018)),
            )
            saksbehandler.leggTilOpplysning(
                skalOmgjøringUtenKlageVurderes,
                true,
                "Test",
                Gyldighetsperiode(21.juni(2018)),
            )
            behovsløsere.løsTilForslag()
            saksbehandler.leggTilOpplysning(
                OmgjøringUtenKlage.ansesUgyldigVedtak,
                true,
            )
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat(4) {
                // Meldeperiode 1 og 2 blir beregnet på nytt av OmgjøringBeregningPlugin, selv om
                // nedjusteringen først skal gjelde fra 16. juli.
                //
                // Siden 16. juli ligger *etter* meldeperiode 1 og 2, skal disse periodenes
                // forbrukt/gjenstående forbli uendret (kapasitet 26 uker/130 dager var fortsatt
                // gjeldende da disse dagene faktisk ble forbrukt). Dette sikres av at
                // KvoteDefinisjon.tildeltKapasitet(...) nå slår opp kapasiteten på den datoen som
                // faktisk beregnes, i stedet for alltid å hente den nyeste/gjeldende verdien.
                val forbruktPerioder = opplysninger(PermitteringFastsetting.forbruktPermittering)
                val gjenståendePerioder = opplysninger(gjenståendePermittering)

                fun List<Opplysningsperiode>.gjeldendeFor(dato: LocalDate) =
                    single { it.gyldigFraOgMed!! <= dato && (it.gyldigTilOgMed == null || it.gyldigTilOgMed >= dato) }.verdi.verdi as Int

                forbruktPerioder.gjeldendeFor(1.juli(2018)) shouldBe 7
                forbruktPerioder.gjeldendeFor(15.juli(2018)) shouldBe 17

                // Gjenstående for meldeperiode 1 og 2 skal fortsatt være 123 og 113 (basert på
                // kapasitet 130 dager, som fortsatt gjaldt på det tidspunktet), IKKE 93/83 (basert
                // på ny kapasitet 100 dager som først skal gjelde fra 16. juli).
                gjenståendePerioder.gjeldendeFor(1.juli(2018)) shouldBe 123
                gjenståendePerioder.gjeldendeFor(15.juli(2018)) shouldBe 113
            }

            // Sender et nytt meldekort etter virkningsdatoen for nedjusteringen, og sjekker at
            // den nye (lavere) kapasiteten på 100 dager brukes for dette meldekortet. Siden
            // nedjusteringen er en NY tildeling (ikke bare et nytt kapasitetstak), starter
            // tellingen på nytt fra 0 fra og med virkningsdatoen - forbruk fra FØR 16. juli
            // (17 dager) telles altså ikke med mot den nye kapasiteten.
            person.sendInnMeldekort(3)
            meldekortBatch()

            behandlingsresultat(5) {
                with(opplysninger(PermitteringFastsetting.forbruktPermittering)) {
                    this.last().verdi.verdi shouldBe 10
                }
                with(opplysninger(gjenståendePermittering)) {
                    this.last().verdi.verdi shouldBe 90
                }
            }
        }
    }

    @Test
    fun `nedjustering av tildelingsgrunnlag i vanlig revurdering skal telle riktig for nye meldeperioder`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
            permittering = true
        }.test {
            person.søkDagpenger(21.juni(2018))

            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat(1) {
                opplysning(PermitteringFastsetting.permitteringsperiode) {
                    fra(21.juni(2018)) verdi 26
                }
            }

            // Meldeperiode 1: forbruker 7 av 130 dager (26 uker).
            person.sendInnMeldekort(1)
            meldekortBatch()

            behandlingsresultat(2) {
                with(opplysninger(PermitteringFastsetting.forbruktPermittering)) {
                    this.last().verdi.verdi shouldBe 7
                }
                with(opplysninger(gjenståendePermittering)) {
                    this.last().verdi.verdi shouldBe 123
                }
            }

            // Vanlig revurdering (ikke omgjøring): saksbehandler nedjusterer tildelingsgrunnlaget
            // fra 26 til 20 uker, med virkning fra 16. juli - altså *etter* meldeperiode 1.
            saksbehandler.lagBehandling(16.juli(2018))
            saksbehandler.leggTilOpplysning(
                PermitteringFastsetting.permitteringsperiode,
                20,
                "Nedjustering av permitteringsperiode, gjelder fra 16. juli",
                Gyldighetsperiode(16.juli(2018)),
            )
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat(3) {
                with(opplysninger(PermitteringFastsetting.permitteringsperiode)) {
                    this.last().verdi.verdi shouldBe 20
                }
                // Meldeperiode 1 (allerede prosessert) skal fortsatt vise 123 gjenstående -
                // en vanlig revurdering skal ikke regne om gamle meldeperioder.
                with(opplysninger(gjenståendePermittering)) {
                    this.last().verdi.verdi shouldBe 123
                }
            }

            // Meldeperiode 2 (2.-15. juli) starter fortsatt *før* virkningsdatoen (16. juli), og
            // skal derfor telle videre på gammel kapasitet (130 dager): 7 + 10 = 17 forbrukt,
            // 130 - 17 = 113 gjenstående.
            person.sendInnMeldekort(2)
            meldekortBatch()

            behandlingsresultat(4) {
                with(opplysninger(PermitteringFastsetting.forbruktPermittering)) {
                    this.last().verdi.verdi shouldBe 17
                }
                with(opplysninger(gjenståendePermittering)) {
                    this.last().verdi.verdi shouldBe 113
                }
            }

            // Meldeperiode 3 (16.-29. juli) starter *på* virkningsdatoen for nedjusteringen. En
            // nedjustering er en NY tildeling, ikke bare et nytt kapasitetstak - forbruket telles
            // derfor på nytt fra 0 fra og med 16. juli: 10 nye dager forbrukt mot 100 dager (20
            // uker) ny kapasitet, altså 100 - 10 = 90 gjenstående. Forbruket fra periode 1 og 2
            // (17 dager, talt mot den gamle kapasiteten på 130 dager) telles ikke med.
            person.sendInnMeldekort(3)
            meldekortBatch()

            behandlingsresultat(5) {
                with(opplysninger(PermitteringFastsetting.forbruktPermittering)) {
                    this.last().verdi.verdi shouldBe 10
                }
                with(opplysninger(gjenståendePermittering)) {
                    this.last().verdi.verdi shouldBe 90
                }
            }
        }
    }

    @Test
    fun `nedjustering av tildelingsgrunnlag midt i en løpende meldeperiode skal telle riktig fra virkningsdato`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
            permittering = true
        }.test {
            person.søkDagpenger(21.juni(2018))

            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat(1) {
                opplysning(PermitteringFastsetting.permitteringsperiode) {
                    fra(21.juni(2018)) verdi 26
                }
            }

            // Meldeperiode 1 (21. juni - 4. juli): forbruker 7 av 130 dager (26 uker).
            person.sendInnMeldekort(1)
            meldekortBatch()

            behandlingsresultat(2) {
                with(opplysninger(gjenståendePermittering)) {
                    this.last().verdi.verdi shouldBe 123
                }
            }

            // Vanlig revurdering: saksbehandler nedjusterer tildelingsgrunnlaget fra 26 til 20
            // uker, med virkning fra 9. juli - altså *midt i* meldeperiode 2 (2.-15. juli).
            saksbehandler.lagBehandling(9.juli(2018))
            saksbehandler.leggTilOpplysning(
                PermitteringFastsetting.permitteringsperiode,
                20,
                "Nedjustering av permitteringsperiode, gjelder fra 9. juli",
                Gyldighetsperiode(9.juli(2018)),
            )
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            // Meldeperiode 2 (2.-15. juli) starter *før* virkningsdatoen (9. juli). Siden
            // nedjusteringen er en NY tildeling, ikke bare et nytt kapasitetstak, nullstilles
            // telleren fra og med 9. juli - kun permitteringsdagene fra 9. til 15. juli telles
            // mot den nye kapasiteten på 100 dager (20 uker). Forbruket fra FØR 9. juli (både
            // periode 1 og starten av periode 2) telles ikke med mot den nye tildelingen.
            person.sendInnMeldekort(2)
            meldekortBatch()

            behandlingsresultat(4) {
                with(opplysninger(PermitteringFastsetting.forbruktPermittering)) {
                    this.last().verdi.verdi shouldBe 5
                }
                with(opplysninger(gjenståendePermittering)) {
                    this.last().verdi.verdi shouldBe 95
                }
            }
        }
    }

    @Test
    fun `teller riktige dager ved permittering`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
            permittering = true
        }.test {
            person.søkDagpenger(18.juni(2018))

            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat(1) { }

            person.sendInnMeldekort(
                1,
                aktiviteter =
                    listOf(
                        MeldekortAktivitet.Arbeid(7),
                        MeldekortAktivitet.Arbeid(7),
                        MeldekortAktivitet.Fravær,
                        MeldekortAktivitet.Syk,
                        MeldekortAktivitet.Arbeid(7),
                        MeldekortAktivitet.Arbeid(7),
                        MeldekortAktivitet.Arbeid(7),
                        MeldekortAktivitet.Arbeid(7),
                        MeldekortAktivitet.Arbeid(7),
                        MeldekortAktivitet.Arbeid(7),
                        MeldekortAktivitet.Arbeid(7),
                        MeldekortAktivitet.Arbeid(7),
                        MeldekortAktivitet.Arbeid(7),
                        MeldekortAktivitet.Arbeid(7),
                    ),
            )
            meldekortBatch()

            behandlingsresultat(2) {
                with(opplysninger(PermitteringFastsetting.forbruktPermittering)) {
                    this.last().verdi.verdi shouldBe 8
                }
                with(opplysninger(gjenståendePermittering)) {
                    this.last().verdi.verdi shouldBe 122
                }
            }
        }
    }

    @Test
    fun `stanser rett til dagpenger når fritaksperioden er oppbrukt`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
            permittering = true
        }.test {
            person.søkDagpenger(19.juni(2018))
            behovsløsere.løsTilForslag()
            saksbehandler.leggTilOpplysning(PermitteringFastsetting.permitteringsperiode, 3, "Redusert permitteringsperiode")
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat(1) { }

            person.sendInnMeldekort(1)
            meldekortBatch()
            behandlingsresultat(2) {
                førteTil shouldBe Endring.toString()
                opplysninger(gjenståendePermittering).last().verdi.verdi shouldBe 6
            }

            person.sendInnMeldekort(2)
            meldekortBatch()
            behandlingsresultat(3) {
                førteTil shouldBe Stans.toString()
                opplysninger(gjenståendePermittering).last().verdi.verdi shouldBe 0

                opplysning(oppfyllerKravetTilPermittering) {
                    fra(19.juni(2018)) til 9.juli(2018) verdi true
                    fra(10.juli(2018)) verdi false
                }

                opplysning(innenforFritaksperioden) {
                    fra(19.juni(2018)) til 9.juli(2018) verdi true
                    fra(10.juli(2018)) verdi false
                }

                opplysninger(kravTilTapAvArbeidsinntekt).last().verdi.verdi shouldBe false

                rettighetsperioder {
                    fra(19.juni(2018)) til 9.juli(2018) harRett true
                    fra(10.juli(2018)) harRett false
                }

                utbetalinger.sumOf { it["utbetaling"].asInt() } shouldBe 14904
            }
        }
    }

    @Test
    fun `teller fritaksperiode selvom en er over terskel på et meldekort`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
            permittering = true
        }.test {
            person.søkDagpenger(1.juni(2026))
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat(1) { }

            var utbetalingFørSisteMeldekort = 0
            var ordinæreForbruksdagerFørSisteMeldekort = 0

            person.sendInnMeldekort(1)
            meldekortBatch()
            behandlingsresultat(2) {
                utbetalingFørSisteMeldekort = utbetalinger.sumOf { it["utbetaling"].asInt() }
                ordinæreForbruksdagerFørSisteMeldekort =
                    opplysninger(Beregning.forbruk).count { it.verdi.verdi == true }

                opplysninger(Beregning.forbrukt) {
                    this.last().verdi.verdi shouldBe 10
                }
                opplysninger(forbruktPermittering) {
                    this.last().verdi.verdi shouldBe 10
                }
            }

            person.sendInnMeldekort(2, aktiviteter = List(14) { MeldekortAktivitet.Arbeid(7) })
            meldekortBatch()

            behandlingsresultat(3) {
                utbetalinger.sumOf { it["utbetaling"].asInt() } shouldBe utbetalingFørSisteMeldekort
                opplysninger(Beregning.forbruk).count { it.verdi.verdi == true } shouldBe
                    ordinæreForbruksdagerFørSisteMeldekort
                opplysninger(Beregning.oppfyllerKravTilTaptArbeidstidIPerioden).last().verdi.verdi shouldBe false

                opplysninger(Beregning.forbrukt) {
                    this.last().verdi.verdi shouldBe 10
                }
                opplysninger(forbruktPermittering) {
                    this.last().verdi.verdi shouldBe 20
                }
            }
        }
    }

    @Test
    fun `arbeid over terskel 3 meldekort på rad skal fortsatt telle permitteringsdager`() {
        nyttScenario {
            inntektSiste12Mnd = 300000
            permittering = true
        }.test {
            person.søkDagpenger(21.juni(2018))
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            // Send inn meldekort
            person.sendInnMeldekort(1)
            meldekortBatch(markerFerdig = true)

            // Send inn meldekort hvor en har jobbet for mye
            person.sendInnMeldekort(2, timer = List(14) { 7 })
            meldekortBatch(markerFerdig = true)

            // Send inn meldekort hvor en har jobbet for mye
            person.sendInnMeldekort(3, timer = List(14) { 7 })
            meldekortBatch(markerFerdig = true)

            // Send inn meldekort hvor en har jobbet for mye
            person.sendInnMeldekort(4, timer = List(14) { 7 })
            meldekortBatch(markerFerdig = false)

            saksbehandler.åpneAvklaringer().first().kode shouldBe JobbetOverTerskel.kode

            behandlingsresultatForslag {
                opplysninger(PermitteringFastsetting.forbruktPermittering) {
                    this shouldHaveSize 56
                    // Teller 10 dager * 3 hele meldekort + 7 dager fra første meldekort
                    last().verdi.verdi shouldBe 37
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
    fun `tilbakevirkende overstyring av permittering fjerner fritaksperioden før historisk meldekort beregnes`() {
        val søknadsdato = 3.november(2026)
        val virkningsdato = 5.oktober(2026)
        val meldeperiode = Periode(28.september(2026), 11.oktober(2026))

        nyttScenario {
            inntektSiste12Mnd = 500000
            permittering = true
        }.test {
            person.søkDagpenger(søknadsdato)
            behovsløsere.løsTilForslag()

            behandlingsresultatForslag {
                opplysning(innenforFritaksperioden) {
                    fra(søknadsdato) verdi true
                }
            }

            saksbehandler.leggTilOpplysning(
                søknadIdOpplysningstype,
                requireNotNull(person.sisteSøknadId).toString(),
                "Flytter søknaden tilbake i tid",
                Gyldighetsperiode(virkningsdato),
            )
            behovsløsere.løsTilForslag()

            saksbehandler.leggTilOpplysning(
                skalPermitteringVurderes,
                false,
                "Søknaden gjelder ordinære dagpenger, ikke permittering",
                Gyldighetsperiode(virkningsdato),
            )
            behovsløsere.løsTilForslag()

            saksbehandler.leggTilOpplysning(ønsketdato, virkningsdato, "Tilbake i tid", Gyldighetsperiode(virkningsdato))
            behovsløsere.løsTilForslag()
            saksbehandler.leggTilOpplysning(
                oppyllerKravTilRegistrertArbeidssøker,
                true,
                "Registrert fra virkningsdato",
                Gyldighetsperiode(virkningsdato),
            )
            behovsløsere.løsTilForslag()
            saksbehandler.leggTilOpplysning(prøvingsdato, virkningsdato, "Tilbake i tid", Gyldighetsperiode(virkningsdato))
            behovsløsere.løsTilForslag()

            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat(1) {
                opplysning(skalPermitteringVurderes) {
                    fra(virkningsdato) verdi false
                }
            }

            person.sendInnMeldekort(meldeperiode)
            meldekortBatch()

            behandlingsresultat(2) {
                utfall shouldBe true
                opplysninger(PermitteringFastsetting.forbruktPermittering).forAll { it.verdi.verdi shouldBe 0 }
            }
        }
    }

    // @Disabled("Vi burde rydde opp opplysningene i regelsettene for permittering som skrus av")
    @Test
    fun `arvet fritaksperiode fjernes ikke når permittering overstyres til false i ny behandling`() {
        val søknadsdato = 3.november(2026)

        nyttScenario {
            inntektSiste12Mnd = 500000
            permittering = true
        }.test {
            person.søkDagpenger(søknadsdato)
            behovsløsere.løsTilForslag()

            behandlingsresultatForslag {
                opplysning(innenforFritaksperioden) {
                    fra(søknadsdato) verdi true
                }
            }
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            saksbehandler.omgjørBehandling(søknadsdato)
            saksbehandler.leggTilOpplysning(
                oppfyllerKravetTilPermittering,
                false,
                "Ikke permittering likevel",
                Gyldighetsperiode(søknadsdato),
            )
            saksbehandler.leggTilOpplysning(
                skalPermitteringVurderes,
                false,
                "Ikke permittering likevel",
                Gyldighetsperiode(søknadsdato),
            )
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat(2) {
                opplysning(skalPermitteringVurderes) {
                    fra(søknadsdato) verdi false
                }
                opplysninger(oppfyllerKravetTilPermittering).shouldBeEmpty()
                opplysninger(innenforFritaksperioden).shouldBeEmpty()
            }
        }
    }

    @Test
    fun `tilbakevirkende endring av pause ryddes riktig i senere perioder uten behovsløkke`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
            permittering = true
        }.test {
            person.søkDagpenger(21.juni(2018))
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            person.sendInnMeldekort(1)
            meldekortBatch()

            saksbehandler.omgjørBehandling(2.juli(2018))
            saksbehandler.leggTilOpplysning(skalPermitteringVurderes, false, "Pause", Gyldighetsperiode(2.juli(2018)))
            saksbehandler.leggTilOpplysning(oppfyllerKravetTilPermittering, false, "Pause", Gyldighetsperiode(2.juli(2018)))
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            person.sendInnMeldekort(2)
            meldekortBatch()

            // Saksbehandler fjerner pausen tilbake i tid, etter at senere perioder er behandlet
            saksbehandler.omgjørBehandling(2.juli(2018))
            saksbehandler.leggTilOpplysning(skalPermitteringVurderes, true, "Ingen pause likevel", Gyldighetsperiode(2.juli(2018)))
            saksbehandler.leggTilOpplysning(oppfyllerKravetTilPermittering, true, "Ingen pause likevel", Gyldighetsperiode(2.juli(2018)))
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat(5) {
                with(opplysninger(skalPermitteringVurderes)) {
                    this.last().verdi.verdi shouldBe true
                }
                with(opplysninger(oppfyllerKravetTilPermittering)) {
                    this.last().verdi.verdi shouldBe true
                }
            }
        }
    }
}
