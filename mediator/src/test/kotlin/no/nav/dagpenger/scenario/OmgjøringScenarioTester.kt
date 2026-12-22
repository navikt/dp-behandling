package no.nav.dagpenger.scenario

import io.kotest.assertions.throwables.shouldNotThrow
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.comparables.shouldBeGreaterThan
import io.kotest.matchers.comparables.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import no.nav.dagpenger.api.behandling.models.OpprinnelseDTO
import no.nav.dagpenger.api.behandling.models.RettighetsperiodeDTO
import no.nav.dagpenger.dato.februar
import no.nav.dagpenger.dato.januar
import no.nav.dagpenger.mediator.april
import no.nav.dagpenger.mediator.august
import no.nav.dagpenger.mediator.desember
import no.nav.dagpenger.mediator.juli
import no.nav.dagpenger.mediator.juni
import no.nav.dagpenger.mediator.mai
import no.nav.dagpenger.mediator.november
import no.nav.dagpenger.opplysning.Gyldighetsperiode
import no.nav.dagpenger.opplysning.verdier.Beløp
import no.nav.dagpenger.regel.regelsett.beregning.Beregning
import no.nav.dagpenger.regel.regelsett.fastsetting.DagpengenesStørrelse
import no.nav.dagpenger.regel.regelsett.fastsetting.DagpengenesStørrelse.dagsatsEtterSamordningMedBarnetillegg
import no.nav.dagpenger.regel.regelsett.fastsetting.Egenandel
import no.nav.dagpenger.regel.regelsett.prosessvilkår.OmgjøringUtenKlage
import no.nav.dagpenger.regel.regelsett.prosessvilkår.OmgjøringUtenKlageValg.skalOmgjøringUtenKlageVurderes
import no.nav.dagpenger.regel.regelsett.vilkår.Gjenopptak
import no.nav.dagpenger.regel.regelsett.vilkår.Minsteinntekt.inntektFraSkatt
import no.nav.dagpenger.regel.regelsett.vilkår.Opphold
import no.nav.dagpenger.regel.regelsett.vilkår.Opptjeningstid
import no.nav.dagpenger.regel.regelsett.vilkår.RegistrertArbeidssøker
import no.nav.dagpenger.regel.regelsett.vilkår.Rettighetstype.skalGjenopptakVurderes
import no.nav.dagpenger.regel.regelsett.vilkår.Søknadstidspunkt
import no.nav.dagpenger.regel.regelsett.vilkår.Søknadstidspunkt.søknadIdOpplysningstype
import no.nav.dagpenger.regel.regelsett.vilkår.Utdanning
import no.nav.dagpenger.regel.regelsett.vilkår.Utdanning.kravTilUtdanning
import no.nav.dagpenger.scenario.MeldekortAktivitet.Arbeid
import no.nav.dagpenger.scenario.SimulertDagpengerSystem.Companion.nyttScenario
import no.nav.dagpenger.scenario.assertions.entydigVerdiPå
import org.junit.jupiter.api.Disabled
import org.junit.jupiter.api.Test

class OmgjøringScenarioTester {
    @Test
    fun `omgjøring hvor søknadId flyttes bak i tid og deretter frem igjen`() {
        nyttScenario {
            inntektSiste12Mnd = 5000
        }.test {
            person.søkDagpenger(18.november(2026), 6.desember(2026))
            behovsløsere.løsTilForslag()
            saksbehandler.rekjørBehandling(listOf(inntektFraSkatt))
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()

            behandlingsresultat {
                rettighetsperioder.single().harRett shouldBe false
                rettighetsperioder.single().fraOgMed shouldBe 6.desember(2026)
            }
            val søknadId = person.sisteSøknadId!!

            saksbehandler.omgjørBehandling(18.november(2026))
            behovsløsere.løsTilForslag()

            saksbehandler.endreOpplysning(
                søknadIdOpplysningstype,
                søknadId.toString(),
                "Flytter bak i tid",
                Gyldighetsperiode(6.november(2026)),
            )
            behovsløsere.løsTilForslag()
            behandlingsresultatForslag(5) {
                opplysninger(søknadIdOpplysningstype).last().gyldigFraOgMed shouldBe 6.november(2026)
            }

            saksbehandler.endreOpplysning(
                søknadIdOpplysningstype,
                søknadId.toString(),
                "Flytter frem igjen",
                Gyldighetsperiode(6.desember(2026)),
            )
            behovsløsere.løsTilForslag()
            behandlingsresultatForslag(6) {
                opplysninger(søknadIdOpplysningstype).last().gyldigFraOgMed shouldBe 6.desember(2026)
            }
        }
    }

    @Test
    fun `omgjøring av førstegangs innvilgelse tilbake i tid`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
        }.test {
            // Søk og innvilg dagpenger
            person.søkDagpenger(19.mai(2026))
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat {
                rettighetsperioder.single().harRett shouldBe true
                rettighetsperioder.single().fraOgMed shouldBe 19.mai(2026)

                opplysninger(Opptjeningstid.sisteAvsluttendendeKalenderMåned).single().verdi.verdi shouldBe 30.april(2026).toString()

                opplysninger(Egenandel.egenandel) {
                    this shouldHaveSize 1
                    this.single().gyldigFraOgMed shouldBe 19.mai(2026)
                }
            }
            val opprinneligSøknadId = person.sisteSøknadId!!

            person.sendInnMeldekort(1)
            meldekortBatch(markerFerdig = true)
            person.sendInnMeldekort(2)
            meldekortBatch(markerFerdig = true)

            // Utfør omgjøring
            saksbehandler.omgjørBehandling(29.juli(2026))
            // 1. Flytt søknadsId/søknadsdato bak i tid
            saksbehandler.leggTilOpplysning(
                søknadIdOpplysningstype,
                opprinneligSøknadId.toString(),
                "Bak i tid",
                Gyldighetsperiode(12.mai(2026)),
            )
            behovsløsere.løsTilForslag()

            // 2. Flytt ønsker fra dato bak i tid
            saksbehandler.leggTilOpplysning(
                Søknadstidspunkt.ønsketdato,
                12.mai(2026),
                "Bak i tid",
                Gyldighetsperiode(12.mai(2026)),
            )
            behovsløsere.løsTilForslag()

            // 3. Overstyr vilkåret om å være registrert
            saksbehandler.leggTilOpplysning(
                RegistrertArbeidssøker.oppyllerKravTilRegistrertArbeidssøker,
                true,
                "Bak i tid",
                Gyldighetsperiode(12.mai(2026)),
            )
            behovsløsere.løsTilForslag()

            // Verifiser at behandlingen har beregnet utbetaling for perioden
            behandlingsresultatForslag(6) {
                rettighetsperioder.single().fraOgMed shouldBe 12.mai(2026)
                opplysninger(Opptjeningstid.sisteAvsluttendendeKalenderMåned).single().verdi.verdi shouldBe 30.april(2026).toString()
            }

            saksbehandler.leggTilOpplysning(OmgjøringUtenKlage.ansesUgyldigVedtak, true)
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            // Send meldekortet FØR det første
            person.sendInnMeldekort(0)
            meldekortBatch(avklar = true, markerFerdig = true)
            saksbehandler.beslutt()

            behandlingsresultat(5) {
                opplysninger(Beregning.forbruktEgenandel) {
                    this shouldHaveSize 3

                    this.sumOf { it.verdi.verdi as Int } shouldBe 3777

                    this.map { it.gyldigFraOgMed } shouldContainExactly
                        listOf(
                            4.mai(2026), // Meldekortet som opprettes som konsekvens av flyttet innvigelse
                            18.mai(2026),
                            1.juni(2026),
                        )
                }

                opplysninger(Egenandel.egenandel) {
                    this shouldHaveSize 1
                    this.single().gyldigFraOgMed shouldBe 12.mai(2026)
                }
            }

            person.rettighetstatus.contents().size shouldBe 1
        }
    }

    @Test
    fun `omgjøring av behandling beregner alle meldeperioder på nytt med nytt grunnlag`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
        }.test {
            // Søk og innvilg dagpenger
            person.søkDagpenger(21.juni(2018))
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat { rettighetsperioder.single().harRett shouldBe true }

            // Send inn og behandle meldekort
            person.sendInnMeldekort(1)
            meldekortBatch(markerFerdig = true)

            // Verifiser opprinnelig utbetaling
            behandlingsresultat {
                with(opplysninger(Beregning.utbetalingForPeriode)) {
                    first().verdi.verdi shouldBe 4968
                }
                with(opplysninger(dagsatsEtterSamordningMedBarnetillegg)) {
                    this[0].verdi.verdi shouldBe 1242
                }
            }

            // Utfør omgjøring
            saksbehandler.omgjørBehandling(21.juni(2018))
            saksbehandler.leggTilOpplysning(
                DagpengenesStørrelse.dagsatsUtenBarnetillegg,
                Beløp(1000000000.0),
                "Mere Penger!",
                Gyldighetsperiode(21.juni(2018)),
            )
            saksbehandler.leggTilOpplysning(
                skalOmgjøringUtenKlageVurderes,
                true,
                "Test",
                Gyldighetsperiode(21.juni(2018)),
            )
            behovsløsere.løsTilForslag()

            // Verifiser at omgjøringsbehandlingen har avklaring
            with(saksbehandler.åpneAvklaringer().map { it.kode }) {
                this.shouldContain("SkalOmgjøringUtenKlageVurderes")
                this.shouldContain("HarSvartPåOmgjøringUtenKlage")
            }

            saksbehandler.leggTilOpplysning(
                OmgjøringUtenKlage.ansesUgyldigVedtak,
                true,
            )

            // Verifiser at behandlingen har beregnet utbetaling for perioden
            behandlingsresultatForslag {
                with(opplysninger(dagsatsEtterSamordningMedBarnetillegg)) {
                    this shouldHaveSize 1
                    this[0].verdi.verdi shouldBe 1791
                }
                with(opplysninger(Beregning.utbetalingForPeriode)) {
                    // Utbetalingen skal fortsatt være beregnet (med samme verdi siden grunnlaget er likt)
                    single().verdi.verdi shouldNotBe 4968
                    single().verdi.verdi shouldBe 8811
                }
            }
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            // Utfør omgjøring nummer 2
            saksbehandler.omgjørBehandling(24.juni(2018))
            behovsløsere.løsTilForslag()
            with(saksbehandler.åpneAvklaringer().map { it.kode }) {
                this.shouldContain("SkalOmgjøringUtenKlageVurderes")
            }
        }
    }

    @Test
    @Disabled
    fun `omgjøring med endring av rettighetsperide, men fortsatt dekket av meldekort`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
        }.test {
            // Søk og innvilg dagpenger
            person.søkDagpenger(21.juni(2018))
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            // Send inn og behandle meldekort for flere perioder
            person.sendInnMeldekort(1)
            meldekortBatch(markerFerdig = true)
            person.sendInnMeldekort(2)
            meldekortBatch(markerFerdig = true)

            // Stans
            saksbehandler.lagBehandling(11.juli(2018))
            saksbehandler.leggTilOpplysning(Opphold.oppholdINorge, false, "Oppholder seg ikke i Norge", Gyldighetsperiode(15.juli(2018)))
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat {
                rettighetsperioder shouldHaveSize 2
                rettighetsperioder[0].harRett shouldBe true
                rettighetsperioder[1].harRett shouldBe false
            }

            // Gjenopptak
            person.søkGjenopptak(8.august(2018))
            saksbehandler.leggTilOpplysning(Opphold.oppholdINorge, true, "Oppholder seg i Norge", Gyldighetsperiode(8.august(2018)))
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat {
                with(opplysninger(Gjenopptak.skalGjenopptas)) {
                    this shouldHaveSize 1
                    this.single().gyldigFraOgMed shouldBe 8.august(2018)
                }
            }

            person.sendInnMeldekort(3)
            meldekortBatch(markerFerdig = true)
            person.sendInnMeldekort(4)
            meldekortBatch(markerFerdig = true)

            behandlingsresultat {
                utbetalinger.sumOf { it["utbetaling"].asInt() } shouldBe 21114
            }

            // Omgjøring
            saksbehandler.omgjørBehandling(1.august(2018))

            saksbehandler.leggTilOpplysning(
                skalGjenopptakVurderes,
                true,
                "Endrer kravet om gjenopptak til 1. august, som er første mulige dato for gjenopptak",
                Gyldighetsperiode(1.august(2018)),
            )
            saksbehandler.leggTilOpplysning(Opphold.oppholdINorge, true, "Oppholder seg i Norge", Gyldighetsperiode(1.august(2018)))
            saksbehandler.leggTilOpplysning(
                OmgjøringUtenKlage.ansesUgyldigVedtak,
                true,
            )
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat {
                opplysninger(skalGjenopptakVurderes) {
                    this shouldHaveSize 1
                    this[0].verdi.verdi shouldBe true
                }
                utbetalinger.sumOf { it["utbetaling"].asInt() } shouldBe 27324
                rettighetsperioder shouldHaveSize 3
                rettighetsperioder[0].harRett shouldBe true
                rettighetsperioder[1].harRett shouldBe false
                rettighetsperioder[2].harRett shouldBe true
            }

            person.sendInnMeldekort(5)
            meldekortBatch(markerFerdig = true)

            behandlingsresultat {
                utbetalinger.sumOf { it["utbetaling"].asInt() } shouldBeGreaterThan 27324
                utbetalinger.sumOf { it["utbetaling"].asInt() } shouldBe 39744
                behandletHendelse["type"].asString() shouldBe "Meldekort"
                rettighetsperioder shouldHaveSize 3
                rettighetsperioder[0].harRett shouldBe true
                rettighetsperioder[1].harRett shouldBe false
                rettighetsperioder[2].harRett shouldBe true
            }

            person.rettighetstatus.contents().size shouldBe 3
        }
    }

    @Test
    fun `omgjøring med endring av rettighetsperide, og dager uten rett forsvinner som forbruksdager`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
        }.test {
            // Søk og innvilg dagpenger
            person.søkDagpenger(1.januar(2018))
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            // Send inn og behandle meldekort for flere perioder
            person.sendInnMeldekort(1)
            meldekortBatch(markerFerdig = true)
            person.sendInnMeldekort(2)

            // Stans
            saksbehandler.lagBehandling(25.januar(2018))
            saksbehandler.leggTilOpplysning(Opphold.oppholdINorge, false, "Oppholder seg ikke i Norge", Gyldighetsperiode(25.januar(2018)))
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            // Beregn meldekort etter stans
            meldekortBatch(markerFerdig = true)

            behandlingsresultat {
                rettighetsperioder shouldHaveSize 2
                rettighetsperioder[0].harRett shouldBe true
                rettighetsperioder[0].tilOgMed shouldBe 24.januar(2018)
                rettighetsperioder[1].harRett shouldBe false
                rettighetsperioder[1].fraOgMed shouldBe 25.januar(2018)

                with(opplysninger(Beregning.forbruk)) {
                    this shouldHaveSize 28
                    this.count { it.verdi.verdi == true } shouldBe 18
                }
            }

            // Gjenopptak
            person.søkGjenopptak(14.februar(2018))
            saksbehandler.leggTilOpplysning(Opphold.oppholdINorge, true, "Oppholder seg i Norge", Gyldighetsperiode(14.februar(2018)))
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            person.sendInnMeldekort(3)
            meldekortBatch(markerFerdig = true)
            person.sendInnMeldekort(4)
            meldekortBatch(markerFerdig = true)

            behandlingsresultat {
                utbetalinger.sumOf { it["utbetaling"].asInt() } shouldBe 27600

                rettighetsperioder shouldHaveSize 3
                rettighetsperioder[0].harRett shouldBe true
                rettighetsperioder[0].tilOgMed shouldBe 24.januar(2018)
                rettighetsperioder[1].harRett shouldBe false
                rettighetsperioder[1].fraOgMed shouldBe 25.januar(2018)
                rettighetsperioder[2].harRett shouldBe true
                rettighetsperioder[2].fraOgMed shouldBe 14.februar(2018)

                with(opplysninger(Beregning.forbruk)) {
                    this shouldHaveSize 42 // Meldekort 1, 2, og 4 blir beregnet.
                    this.count { it.verdi.verdi == true } shouldBe 26
                }
            }

            // Omgjøring
            saksbehandler.omgjørBehandling(19.februar(2018))
            saksbehandler.leggTilOpplysning(Opphold.oppholdINorge, true, "Oppholder seg i Norge", Gyldighetsperiode(19.februar(2018)))
            saksbehandler.leggTilOpplysning(
                Opphold.oppholdINorge,
                false,
                "Oppholder seg ikke i Norge",
                Gyldighetsperiode(14.februar(2018), 18.februar(2018)),
            )
            saksbehandler.leggTilOpplysning(
                OmgjøringUtenKlage.ansesUgyldigVedtak,
                true,
            )
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat {
                rettighetsperioder shouldHaveSize 4
                rettighetsperioder shouldContainExactly
                    listOf(
                        RettighetsperiodeDTO(1.januar(2018), 24.januar(2018), true, opprinnelse = OpprinnelseDTO.ARVET),
                        RettighetsperiodeDTO(25.januar(2018), 13.februar(2018), false, opprinnelse = OpprinnelseDTO.ARVET),
                        RettighetsperiodeDTO(14.februar(2018), 18.februar(2018), false, opprinnelse = OpprinnelseDTO.NY),
                        RettighetsperiodeDTO(19.februar(2018), null, true, opprinnelse = OpprinnelseDTO.NY),
                    )

                with(opplysninger(Beregning.forbruk)) {
                    this shouldHaveSize 42
                    // Onsdag, torsdag og fredag i uke 7 skal falle ut og ikke være forbruksdager
                    this.count { it.verdi.verdi == true } shouldBe 23
                }

                utbetalinger.sumOf { it["utbetaling"].asInt() } shouldBeLessThan 27991
            }

            person.rettighetstatus.contents().size shouldBe 4
        }
    }

    @Test
    fun `behandling av meldekort når de korrigerer en periode for langt bak i tid`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
        }.test {
            person.søkDagpenger(21.juni(2018))

            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat { rettighetsperioder.last().harRett shouldBe true }

            // Send inn meldekort
            person.sendInnMeldekort(1)
            val meldekortId = person.sendInnMeldekort(2)
            person.sendInnMeldekort(3)

            // Systemet kjører beregningsbatchen
            meldekortBatch(markerFerdig = true)
            meldekortBatch(markerFerdig = true)
            meldekortBatch(markerFerdig = true)

            // Send inn korrigering av forrige meldekort
            person.sendInnMeldekort(2, korrigeringAv = meldekortId, timer = List(14) { 7 })

            // Systemet kjører beregningsbatchen
            meldekortBatch(markerFerdig = false)

            person.avklaringer.first().kode shouldBe "KorrigeringUtbetaltPeriode"

            shouldNotThrow<IllegalArgumentException> {
                saksbehandler.lukkAlleAvklaringer()
            }
            behandlingsresultat { rettighetsperioder.last().harRett shouldBe true }
        }
    }

    @Test
    fun `Omgjør en behandling før vi har rett på den første`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
        }.test {
            person.søkDagpenger(13.mai(2026))
            behovsløsere.løsTilForslag()
            saksbehandler.avbryt()

            person.søkDagpenger(15.mai(2026), 28.mai(2026))
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat {
                rettighetsperioder.last().harRett shouldBe true
                rettighetsperioder.last().fraOgMed shouldBe 28.mai(2026)
            }

            // Omgjøring
            saksbehandler.omgjørBehandling(27.mai(2018))
        }
    }

    @Test
    fun `revurdering av avslag vurderer minsteinntekt på nytt`() {
        val søknadsdato = 21.juni(2018)
        nyttScenario {
            inntektSiste12Mnd = 50000
        }.test {
            person.søkDagpenger(søknadsdato)
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            behandlingsresultat { rettighetsperioder { fra(søknadsdato) harRett false } }

            person.inntektSiste12Mnd = 500000
            saksbehandler.omgjørBehandling(søknadsdato)
            behovsløsere.løsTilForslag()

            behandlingsresultatForslag { rettighetsperioder.last().harRett shouldBe true }
        }
    }

    @Test
    fun `ny inntekt etter at avslaget er vurdert på nytt gir ny vurdering av minsteinntekt`() {
        val søknadsdato = 21.juni(2018)
        nyttScenario {
            inntektSiste12Mnd = 50000
        }.test {
            person.søkDagpenger(søknadsdato)
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()

            saksbehandler.omgjørBehandling(søknadsdato)
            behovsløsere.løsTilForslag()
            behandlingsresultatForslag { rettighetsperioder.last().harRett shouldBe false }

            person.inntektSiste12Mnd = 500000
            saksbehandler.rekjørBehandling(listOf(inntektFraSkatt))
            behovsløsere.løsTilForslag()

            behandlingsresultatForslag { rettighetsperioder.last().harRett shouldBe true }
        }
    }

    @Test
    fun `revurdering av innvilgelse med ny inntekt som er for lav gir avslag`() {
        val søknadsdato = 21.juni(2018)
        nyttScenario {
            inntektSiste12Mnd = 500000
        }.test {
            person.søkDagpenger(søknadsdato)
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            person.inntektSiste12Mnd = 50000
            saksbehandler.omgjørBehandling(søknadsdato)
            saksbehandler.rekjørBehandling(listOf(inntektFraSkatt))
            behovsløsere.løsTilForslag()

            behandlingsresultatForslag { rettighetsperioder.last().harRett shouldBe false }
        }
    }

    @Test
    fun `omgjøring av stans etter utdanning på meldekort`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
        }.test {
            person.søkDagpenger(21.november(2025))
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat(1) {
                rettighetsperioder.last().harRett shouldBe true
                rettighetsperioder.last().fraOgMed shouldBe 21.november(2025)
            }

            (1..14).forEach {
                person.sendInnMeldekort(it)
                meldekortBatch(markerFerdig = true)
            }

            person.sendInnMeldekort(
                15,
                aktiviteter =
                    listOf(
                        Arbeid(0),
                        Arbeid(0),
                        Arbeid(0),
                        Arbeid(0),
                        Arbeid(0),
                        Arbeid(0),
                        Arbeid(0),
                        MeldekortAktivitet.Utdanning(0),
                    ),
            )
            meldekortBatch(markerFerdig = false)

            behandlingsresultatForslag(3) {
                rettighetsperioder shouldHaveSize 3
                rettighetsperioder[1].harRett shouldBe false
                rettighetsperioder[1].fraOgMed shouldBe 8.juni(2026)
                rettighetsperioder[1].tilOgMed shouldBe 8.juni(2026)
                rettighetsperioder.last().harRett shouldBe true
                rettighetsperioder.last().fraOgMed shouldBe 9.juni(2026)
            }
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()
            behandlingsresultat(16) {
                opplysninger(Utdanning.tarUtdanning) {
                    // Meldekortet skriver tarUtdanning per dag: false frem til utdanningsdagen, true den dagen
                    Gyldighetsperiode(first().gyldigFraOgMed!!, 7.juni(2026)).datoer().forEach { entydigVerdiPå(it) shouldBe false }
                    entydigVerdiPå(8.juni(2026)) shouldBe true
                }
            }

            // Omgjøring
            saksbehandler.omgjørBehandling(22.juni(2026))
            saksbehandler.leggTilOpplysning(
                Utdanning.deltakelseIArbeidsmarkedstiltak,
                true,
                "Har litt tiltak",
                Gyldighetsperiode(8.juni(2026), 3.juli(2026)),
            )
            saksbehandler.leggTilOpplysning(
                Utdanning.tarUtdanning,
                false,
                "Tiltak er ferdig",
                Gyldighetsperiode(4.juli(2026)),
            )
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            var perioder: List<RettighetsperiodeDTO>? = null
            behandlingsresultat(17) {
                perioder = rettighetsperioder
                rettighetsperioder shouldHaveSize 1
                rettighetsperioder[0].harRett shouldBe true

                // kravTilUtdanning avledes av tarUtdanning, som nå skrives per meldekortdag
                opplysninger(kravTilUtdanning) {
                    Gyldighetsperiode(21.november(2025), 3.juli(2026)).datoer().forEach { entydigVerdiPå(it) shouldBe true }
                    entydigVerdiPå(4.juli(2026)) shouldBe true
                    entydigVerdiPå(1.januar(2030)) shouldBe true
                }
            }

            person.rettighetstatus.contents().map { it.key } shouldContainExactly perioder!!.map { it.fraOgMed }
        }
    }
}
