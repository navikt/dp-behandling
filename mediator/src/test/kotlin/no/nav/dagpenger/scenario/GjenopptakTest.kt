package no.nav.dagpenger.scenario

import io.kotest.inspectors.shouldForNone
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.comparables.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import no.nav.dagpenger.api.behandling.models.OpprinnelseDTO
import no.nav.dagpenger.mediator.august
import no.nav.dagpenger.mediator.desember
import no.nav.dagpenger.mediator.januar
import no.nav.dagpenger.mediator.juli
import no.nav.dagpenger.mediator.juni
import no.nav.dagpenger.mediator.mai
import no.nav.dagpenger.mediator.mars
import no.nav.dagpenger.mediator.oktober
import no.nav.dagpenger.mediator.september
import no.nav.dagpenger.opplysning.Gyldighetsperiode
import no.nav.dagpenger.opplysning.verdier.Beløp
import no.nav.dagpenger.opplysning.verdier.Inntekt
import no.nav.dagpenger.regel.regelsett.beregning.Beregning
import no.nav.dagpenger.regel.regelsett.fastsetting.Dagpengegrunnlag.dagpengegrunnlag
import no.nav.dagpenger.regel.regelsett.fastsetting.Dagpengegrunnlag.grunnlag
import no.nav.dagpenger.regel.regelsett.fastsetting.DagpengenesStørrelse.dagsatsEtterSamordningMedBarnetillegg
import no.nav.dagpenger.regel.regelsett.fastsetting.Dagpengeperiode.antallStønadsdager
import no.nav.dagpenger.regel.regelsett.fastsetting.Dagpengeperiode.ordinærPeriode
import no.nav.dagpenger.regel.regelsett.vilkår.Alderskrav
import no.nav.dagpenger.regel.regelsett.vilkår.Gjenopptak
import no.nav.dagpenger.regel.regelsett.vilkår.Gjenopptak.avbruddSkyldesArbeid
import no.nav.dagpenger.regel.regelsett.vilkår.Gjenopptak.oppholdMedArbeidI12ukerEllerMer
import no.nav.dagpenger.regel.regelsett.vilkår.Minsteinntekt
import no.nav.dagpenger.regel.regelsett.vilkår.Minsteinntekt.inntektFraSkatt
import no.nav.dagpenger.regel.regelsett.vilkår.Opphold
import no.nav.dagpenger.regel.regelsett.vilkår.Opphold.oppholdINorge
import no.nav.dagpenger.regel.regelsett.vilkår.Opptjeningstid
import no.nav.dagpenger.regel.regelsett.vilkår.ReellArbeidssøker
import no.nav.dagpenger.regel.regelsett.vilkår.ReellArbeidssøker.kanJobbeHvorSomHelst
import no.nav.dagpenger.regel.regelsett.vilkår.ReellArbeidssøker.ønsketArbeidstid
import no.nav.dagpenger.regel.regelsett.vilkår.RegistrertArbeidssøker
import no.nav.dagpenger.regel.regelsett.vilkår.Rettighetstype
import no.nav.dagpenger.regel.regelsett.vilkår.Søknadstidspunkt
import no.nav.dagpenger.regel.regelsett.vilkår.TapAvArbeidsinntektOgArbeidstid
import no.nav.dagpenger.regel.regelsett.vilkår.TapAvArbeidsinntektOgArbeidstid.beregnetArbeidstid
import no.nav.dagpenger.regel.regelsett.vilkår.TreMeldePerioderUtentilstrekkeligTapAvArbeidstid
import no.nav.dagpenger.regel.regelsett.vilkår.Utestengning
import no.nav.dagpenger.scenario.SimulertDagpengerSystem.Companion.nyttScenario
import no.nav.dagpenger.scenario.assertions.Opplysningsperiode.Periodestatus
import org.junit.jupiter.api.Test

class GjenopptakTest {
    @Test
    fun `tester innvilgelse, stans, og gjenopptak`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
        }.test {
            person.søkDagpenger(21.juni(2018))

            behovsløsere.løsTilForslag()

            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            val innvilgelseBehandlingId = person.behandlingId
            behandlingsresultat {
                førteTil shouldBe "Innvilgelse"
                rettighetsperioder {
                    fra(21.juni(2018)) harRett true
                }

                opplysninger(oppholdINorge) shouldHaveSize 1
            }

            // Må ha startet forbruk for å kunne gjenoppta
            person.sendInnMeldekort(1)
            meldekortBatch(markerFerdig = true)

            // Opprett stans
            person.opprettBehandling(22.juli(2018))
            saksbehandler.leggTilOpplysning(oppholdINorge, false, "Er i utlandet", Gyldighetsperiode(22.juli(2018)))

            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat {
                førteTil shouldBe "Stans"
                rettighetsperioder {
                    fra(21.juni(2018)) til 21.juli(2018) harRett true
                    fra(22.juli(2018)) harRett false
                }

                opplysning(oppholdINorge) {
                    fra(21.juni(2018)) til 21.juli(2018) verdi true opprinnelse Periodestatus.Arvet
                    fra(22.juli(2018)) verdi false opprinnelse Periodestatus.Ny
                }
                opplysning(Opphold.oppfyllerKravetTilOpphold) {
                    fra(21.juni(2018)) til 21.juli(2018) verdi true
                    fra(22.juli(2018)) verdi false
                }
            }

            // Gjenoppta
            person.søkGjenopptak(23.august(2018))
            behovsløsere.løsTilForslag()

            saksbehandler.leggTilOpplysning(oppholdINorge, true, "Tilbake fra utlandet", Gyldighetsperiode(23.august(2018)))
            behovsløsere.løsTilForslag()

            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat {
                behandlingskjedeId shouldBe innvilgelseBehandlingId
                førteTil shouldBe "Gjenopptak"

                with(opplysninger(Opptjeningstid.sisteAvsluttendendeKalenderMåned)) {
                    // Vi skal ikke fastsette grunnlag på nytt
                    this shouldHaveSize 1
                }

                opplysning(Gjenopptak.skalGjenopptas) {
                    fra(23.august(2018)) verdi true opprinnelse Periodestatus.Ny
                }

                with(opplysninger(Minsteinntekt.minsteinntekt)) { this shouldHaveSize 1 }
                opplysning(grunnlag) {
                    fra(21.juni(2018)) verdi Beløp(517349) opprinnelse Periodestatus.Arvet
                }

                // Regresjonstest: dagpengeperioden (stønadsuker/-dager) skal arves fra
                // førstegangsbehandlingen og ikke utledes på nytt ved gjenopptak.
                opplysning(ordinærPeriode) {
                    fra(21.juni(2018)) verdi 104 opprinnelse Periodestatus.Arvet
                }
                opplysning(antallStønadsdager) {
                    fra(21.juni(2018)) verdi 520 opprinnelse Periodestatus.Arvet
                }

                opplysning(Opphold.oppfyllerKravetTilOpphold) {
                    fra(21.juni(2018)) til 21.juli(2018) verdi true
                    fra(22.juli(2018)) til 22.august(2018) verdi false
                    fra(23.august(2018)) verdi true
                }

                rettighetsperioder {
                    fra(21.juni(2018)) til 21.juli(2018) harRett true
                    fra(22.juli(2018)) til 22.august(2018) harRett false
                    fra(23.august(2018)) harRett true
                }

                opplysning(oppholdINorge) {
                    fra(21.juni(2018)) til 21.juli(2018) verdi true opprinnelse Periodestatus.Arvet
                    fra(22.juli(2018)) til 22.august(2018) verdi false opprinnelse Periodestatus.Arvet
                    fra(23.august(2018)) verdi true opprinnelse Periodestatus.Ny
                }
            }
        }
    }

    @Test
    fun `tester innvilgelse, stans, og gjenopptak, ny stans og nytt gjenopptak`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
        }.test {
            person.søkDagpenger(21.juni(2018))

            behovsløsere.løsTilForslag()

            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            val innvilgelseBehandlingId = person.behandlingId
            behandlingsresultat {
                førteTil shouldBe "Innvilgelse"
                rettighetsperioder {
                    fra(21.juni(2018)) harRett true
                }

                opplysninger(oppholdINorge) shouldHaveSize 1
            }

            // Må ha startet forbruk for å kunne gjenoppta
            person.sendInnMeldekort(1)
            meldekortBatch(markerFerdig = true)

            // Opprett stans
            person.opprettBehandling(22.juli(2018))
            saksbehandler.leggTilOpplysning(oppholdINorge, false, "Er i utlandet", Gyldighetsperiode(22.juli(2018)))

            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat {
                førteTil shouldBe "Stans"
                rettighetsperioder {
                    fra(21.juni(2018)) til 21.juli(2018) harRett true
                    fra(22.juli(2018)) harRett false
                }

                opplysning(oppholdINorge) {
                    fra(21.juni(2018)) til 21.juli(2018) verdi true opprinnelse Periodestatus.Arvet
                    fra(22.juli(2018)) verdi false opprinnelse Periodestatus.Ny
                }
                opplysning(Opphold.oppfyllerKravetTilOpphold) {
                    fra(21.juni(2018)) til 21.juli(2018) verdi true
                    fra(22.juli(2018)) verdi false
                }
            }

            // Gjenoppta
            person.søkGjenopptak(23.august(2018))
            behovsløsere.løsTilForslag()

            saksbehandler.leggTilOpplysning(oppholdINorge, true, "Tilbake fra utlandet", Gyldighetsperiode(23.august(2018)))
            behovsløsere.løsTilForslag()

            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat {
                behandlingskjedeId shouldBe innvilgelseBehandlingId
                førteTil shouldBe "Gjenopptak"

                with(opplysninger(Opptjeningstid.sisteAvsluttendendeKalenderMåned)) {
                    // Vi skal ikke fastsette grunnlag på nytt
                    this shouldHaveSize 1
                }

                opplysning(Gjenopptak.skalGjenopptas) {
                    fra(23.august(2018)) verdi true opprinnelse Periodestatus.Ny
                }

                with(opplysninger(Minsteinntekt.minsteinntekt)) { this shouldHaveSize 1 }
                opplysning(grunnlag) {
                    fra(21.juni(2018)) verdi Beløp(517349) opprinnelse Periodestatus.Arvet
                }

                // Regresjonstest: dagpengeperioden (stønadsuker/-dager) skal arves fra
                // førstegangsbehandlingen og ikke utledes på nytt ved gjenopptak.
                opplysning(ordinærPeriode) {
                    fra(21.juni(2018)) verdi 104 opprinnelse Periodestatus.Arvet
                }
                opplysning(antallStønadsdager) {
                    fra(21.juni(2018)) verdi 520 opprinnelse Periodestatus.Arvet
                }

                opplysning(Opphold.oppfyllerKravetTilOpphold) {
                    fra(21.juni(2018)) til 21.juli(2018) verdi true
                    fra(22.juli(2018)) til 22.august(2018) verdi false
                    fra(23.august(2018)) verdi true
                }

                rettighetsperioder {
                    fra(21.juni(2018)) til 21.juli(2018) harRett true
                    fra(22.juli(2018)) til 22.august(2018) harRett false
                    fra(23.august(2018)) harRett true
                }

                opplysning(oppholdINorge) {
                    fra(21.juni(2018)) til 21.juli(2018) verdi true opprinnelse Periodestatus.Arvet
                    fra(22.juli(2018)) til 22.august(2018) verdi false opprinnelse Periodestatus.Arvet
                    fra(23.august(2018)) verdi true opprinnelse Periodestatus.Ny
                }
            }

            // Opprett stans
            saksbehandler.omgjørBehandling(26.august(2018))
            saksbehandler.leggTilOpplysning(oppholdINorge, false, "Er i utlandet", Gyldighetsperiode(26.august(2018)))
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat {
                førteTil shouldBe "Stans"
                rettighetsperioder {
                    fra(21.juni(2018)) til 21.juli(2018) harRett true
                    fra(22.juli(2018)) til 22.august(2018) harRett false
                    fra(23.august(2018)) til 25.august(2018) harRett true
                    fra(26.august(2018)) harRett false
                }
            }

            // Gjenoppta
            person.søkGjenopptak(28.august(2018))
            behovsløsere.løsTilForslag()

            saksbehandler.leggTilOpplysning(oppholdINorge, true, "Tilbake fra utlandet", Gyldighetsperiode(28.august(2018)))
            behovsløsere.løsTilForslag()

            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat {
                førteTil shouldBe "Gjenopptak"
                rettighetsperioder {
                    fra(21.juni(2018)) til 21.juli(2018) harRett true
                    fra(22.juli(2018)) til 22.august(2018) harRett false
                    fra(23.august(2018)) til 25.august(2018) harRett true
                    fra(26.august(2018)) til 27.august(2018) harRett false
                    fra(28.august(2018)) harRett true
                }
            }
        }
    }

    @Test
    fun `bekrefter opphold i Norge på nytt med lik verdi etter meldekort`() {
        // Saksbehandler bekrefter (domenemessig meningsløst) at bruker fortsatt oppholder seg i
        // Norge, med samme verdi (true) som allerede gjelder, men fra en senere dato. Dette gir en
        // ny, kant-i-kant vilkårsopplysning med lik verdi på selve oppholdINorge.
        //
        // TidslinjeBygger slår (med slåSammenLike=true) sammen de to like periodene til ÉN
        // kandidatperiode som starter på den opprinnelige datoen (21.juni), FØR
        // RettighetsperiodePlugin i det hele tatt ser kandidaten. Kandidaten treffer da
        // dedup-regelen i RettighetsperiodeUtleder (lik fraOgMed + lik verdi som eksisterende) og
        // forkastes i sin helhet - rettighetsperioden forblir uendret og fortsatt "Arvet" fra
        // innvilgelsen. Plugin sin egen kant-i-kant-sammenslåing (erTilstøtendeMedLikVerdi)
        // kommer med andre ord aldri i spill her, siden TidslinjeBygger allerede har slått
        // periodene sammen internt før den når fram.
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

            person.sendInnMeldekort(1)
            meldekortBatch(markerFerdig = true)

            person.sendInnMeldekort(2)
            meldekortBatch(markerFerdig = true)

            // Meningsløst i praksis, men gyldig: bekreft opphold i Norge på nytt fra en senere dato
            person.opprettBehandling(19.juli(2018))
            saksbehandler.leggTilOpplysning(
                oppholdINorge,
                true,
                "Bekrefter fortsatt opphold i Norge",
                Gyldighetsperiode(19.juli(2018)),
            )
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat {
                // Selve vilkårsopplysningen splittes riktig i to kant-i-kant-perioder med lik verdi
                opplysning(oppholdINorge) {
                    fra(21.juni(2018)) til 18.juli(2018) verdi true
                    fra(19.juli(2018)) verdi true
                }

                // ...men rettighetsperioden er uendret: fortsatt én periode, fortsatt Arvet
                rettighetsperioder {
                    fra(21.juni(2018)) harRett true
                }
                rettighetsperioder[0].opprinnelse shouldBe OpprinnelseDTO.ARVET
            }
        }
    }

    @Test
    fun `tester å hente inn inntekt på nytt ved gjenopptak`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
        }.test {
            person.søkDagpenger(21.juni(2018))

            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            // Opprett stans
            person.opprettBehandling(22.juli(2018))
            saksbehandler.leggTilOpplysning(oppholdINorge, false, "Er i utlandet", Gyldighetsperiode(22.juli(2018)))
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            // Gjenoppta
            val gjenopptaksdato = 23.august(2018)
            person.søkGjenopptak(gjenopptaksdato)
            behovsløsere.løsTilForslag()
            saksbehandler.leggTilOpplysning(oppholdINorge, true, "Tilbake fra utlandet", Gyldighetsperiode(gjenopptaksdato))
            saksbehandler.leggTilOpplysning(
                oppholdMedArbeidI12ukerEllerMer,
                true,
                "Avbruddet har vart i 12 uker eller mer",
                Gyldighetsperiode(gjenopptaksdato),
            )
            saksbehandler.leggTilOpplysning(
                avbruddSkyldesArbeid,
                true,
                "Avbruddet skyldes arbeid",
                Gyldighetsperiode(gjenopptaksdato),
            )

            // Verifiser at vi spør om inntekt
            behovsløsere.aktiveBehov() shouldContain "Inntekt"
            behovsløsere.løsTilForslag()

            // Legg inn en inntekt som gir et lavere grunnlag
            val lavereInntekt = person.inntekt(300000, gjenopptaksdato.minusMonths(2))
            saksbehandler.leggTilOpplysning(inntektFraSkatt, Inntekt(lavereInntekt), "Har krav", Gyldighetsperiode(gjenopptaksdato))

            behandlingsresultatForslag {
                with(opplysninger(Minsteinntekt.minsteinntekt)) { this shouldHaveSize 1 }
                opplysning(grunnlag) {
                    fra(21.juni(2018)) til 22.august(2018) verdi Beløp(517349) opprinnelse Periodestatus.Arvet
                    // Den nye inntekten er ikke nok å bli valgt
                    fra(gjenopptaksdato) verdi Beløp(517349) opprinnelse Periodestatus.Ny
                }

                opplysning(dagsatsEtterSamordningMedBarnetillegg) {
                    fra(21.juni(2018)) til 22.august(2018) verdi Beløp(1242) opprinnelse Periodestatus.Arvet
                    // Sats endres heller ikke
                    fra(gjenopptaksdato) verdi Beløp(1242) opprinnelse Periodestatus.Ny
                }
            }

            // Legg inn en inntekt som gir et høyere grunnlag
            val høyereInntekt = person.inntekt(600000, gjenopptaksdato.minusMonths(2))
            saksbehandler.leggTilOpplysning(inntektFraSkatt, Inntekt(høyereInntekt), "Har krav", Gyldighetsperiode(gjenopptaksdato))

            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat {
                førteTil shouldBe "Gjenopptak"

                with(opplysninger(Minsteinntekt.minsteinntekt)) { this shouldHaveSize 1 }
                opplysning(Gjenopptak.harNyttGrunnlag) {
                    fra(gjenopptaksdato) verdi true opprinnelse Periodestatus.Ny
                }

                opplysning(dagpengegrunnlag) {
                    fra(21.juni(2018)) til 22.august(2018) verdi Beløp(517349) opprinnelse Periodestatus.Arvet
                    fra(gjenopptaksdato) verdi Beløp(581298) opprinnelse Periodestatus.Ny
                }

                opplysning(grunnlag) {
                    fra(21.juni(2018)) til 22.august(2018) verdi Beløp(517349) opprinnelse Periodestatus.Arvet
                    fra(gjenopptaksdato) verdi Beløp(581298) opprinnelse Periodestatus.Ny
                }

                with(opplysninger(dagsatsEtterSamordningMedBarnetillegg)) {
                    this shouldHaveSize 2
                    this[0].opprinnelse shouldBe Periodestatus.Arvet
                    this[1].opprinnelse shouldBe Periodestatus.Ny

                    (this[1].verdi.verdi as Int) shouldBeGreaterThan (this[0].verdi.verdi as Int)
                }
            }
        }
    }

    @Test
    fun `tester innvilgelse, stans, og avslag på gjenopptak skal føre til avslag`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
        }.test {
            person.søkDagpenger(21.juni(2018))

            behovsløsere.løsTilForslag()

            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            val innvilgelseBehandlingId = person.behandlingId
            behandlingsresultat {
                førteTil shouldBe "Innvilgelse"
                rettighetsperioder {
                    fra(21.juni(2018)) harRett true
                }

                opplysninger(oppholdINorge) shouldHaveSize 1
            }

            // Opprett stans
            person.opprettBehandling(22.juli(2018))
            saksbehandler.leggTilOpplysning(oppholdINorge, false, "Er i utlandet", Gyldighetsperiode(22.juli(2018)))

            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat {
                førteTil shouldBe "Stans"
                rettighetsperioder {
                    fra(21.juni(2018)) til 21.juli(2018) harRett true
                    fra(22.juli(2018)) harRett false
                }

                opplysning(oppholdINorge) {
                    fra(21.juni(2018)) til 21.juli(2018) verdi true opprinnelse Periodestatus.Arvet
                    fra(22.juli(2018)) verdi false opprinnelse Periodestatus.Ny
                }
                opplysning(Opphold.oppfyllerKravetTilOpphold) {
                    fra(21.juni(2018)) til 21.juli(2018) verdi true
                    fra(22.juli(2018)) verdi false
                }
            }

            // Gjenoppta
            person.søkGjenopptak(23.august(2018))
            behovsløsere.løsTilForslag()

            saksbehandler.leggTilOpplysning(
                oppholdINorge,
                false,
                "Sa han var tilbake fra utlandet, men det var han ikke",
                Gyldighetsperiode(23.august(2018)),
            )

            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat {
                behandlingskjedeId shouldBe innvilgelseBehandlingId
                førteTil shouldBe "Avslag"

                opplysning(Opphold.oppfyllerKravetTilOpphold) {
                    fra(21.juni(2018)) til 21.juli(2018) verdi true
                    fra(22.juli(2018)) til 22.august(2018) verdi false
                    fra(23.august(2018)) verdi false
                }

                rettighetsperioder {
                    fra(21.juni(2018)) til 21.juli(2018) harRett true
                    fra(22.juli(2018)) til 22.august(2018) harRett false
                    fra(23.august(2018)) harRett false
                }

                opplysning(oppholdINorge) {
                    fra(21.juni(2018)) til 21.juli(2018) verdi true opprinnelse Periodestatus.Arvet
                    fra(22.juli(2018)) til 22.august(2018) verdi false opprinnelse Periodestatus.Arvet
                    fra(23.august(2018)) verdi false opprinnelse Periodestatus.Ny
                }
            }
        }
    }

    @Test
    fun `tester gjenopptak etter innvilgelse med kjent sluttdato`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
        }.test {
            person.søkDagpenger(21.juni(2018))
            behovsløsere.løsTilForslag()

            saksbehandler.leggTilOpplysning(
                oppholdINorge,
                true,
                "Tok en tur til Afrika",
                Gyldighetsperiode(21.juni(2018), 25.juni(2018)),
            )

            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat {
                førteTil shouldBe "Innvilgelse"
                rettighetsperioder {
                    fra(21.juni(2018)) til 25.juni(2018) harRett true
                }

                opplysninger(oppholdINorge) shouldHaveSize 1
            }

            // Må ha startet forbruk for å kunne gjenoppta
            person.sendInnMeldekort(1)
            meldekortBatch(markerFerdig = true)

            behandlingsresultat(2) {
                val (ny, arvet) =
                    opplysninger
                        .flatMap { it["perioder"] }
                        .partition { it["opprinnelse"].asString() == Periodestatus.Ny.toString() }
                ny.size shouldBe 230
                arvet.size shouldBe 235
            }

            // Gjenoppta
            person.søkGjenopptak(23.august(2018))
            behovsløsere.løsTilForslag()

            behandlingsresultatForslag {
                with(opplysninger(Søknadstidspunkt.prøvingsdato)) {
                    this shouldHaveSize 2
                    this[1].verdi.verdi shouldBe 23.august(2018).toString()
                }
                opplysning(oppholdINorge) {
                    fra(21.juni(2018)) til 25.juni(2018) verdi true
                    fra(23.august(2018)) verdi true
                }
                opplysning(Rettighetstype.skalGjenopptakVurderes) {
                    fra(21.juni(2018)) til 22.august(2018) verdi false
                    fra(23.august(2018)) verdi true
                }
            }
        }
    }

    @Test
    fun `tester gjenopptak etter tidsbegrenset innvilgelse med tidsbegrenset FVA`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
        }.test {
            person.søkDagpenger(18.mai(2027), ønskerFraDato = 1.mars(2027))
            behovsløsere.løsTilForslag()

            saksbehandler.leggTilOpplysning(
                ReellArbeidssøker.erArbeidsfør,
                true,
                "Noe syk",
                Gyldighetsperiode(18.mai(2027), 31.mai(2027)),
            )
            saksbehandler.leggTilOpplysning(
                beregnetArbeidstid,
                26.5,
                "70% stilling",
                Gyldighetsperiode(18.mai(2027), 31.mai(2027)),
            )

            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat {
                førteTil shouldBe "Innvilgelse"
                opplysning(beregnetArbeidstid) {
                    fra(18.mai(2027)) til 31.mai(2027) verdi 26.5 opprinnelse Periodestatus.Ny
                    fra(1.juni(2027)) verdi 37.5 opprinnelse Periodestatus.Ny
                }
                rettighetsperioder {
                    fra(18.mai(2027)) til 31.mai(2027) harRett true
                }
            }

            // Må ha startet forbruk for å kunne gjenoppta
            person.sendInnMeldekort(1)
            meldekortBatch(markerFerdig = true)

            // Gjenoppta
            val gjenopptaksdato = 18.juni(2027)
            person.søkGjenopptak(gjenopptaksdato)
            behovsløsere.løsTilForslag()

            saksbehandler.leggTilOpplysning(ReellArbeidssøker.erArbeidsfør, false, "", Gyldighetsperiode(gjenopptaksdato))
            saksbehandler.leggTilOpplysning(ReellArbeidssøker.godkjentArbeidsufør, true, "", Gyldighetsperiode(gjenopptaksdato))
            saksbehandler.leggTilOpplysning(ReellArbeidssøker.godkjentLokalArbeidssøker, true, "", Gyldighetsperiode(gjenopptaksdato))
            saksbehandler.leggTilOpplysning(ReellArbeidssøker.godkjentDeltidssøker, true, "", Gyldighetsperiode(gjenopptaksdato))
            saksbehandler.leggTilOpplysning(ønsketArbeidstid, 19.0, "", Gyldighetsperiode(gjenopptaksdato))
            behovsløsere.løsTilForslag()

            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat(3) {
                førteTil shouldBe "Gjenopptak"

                opplysning(beregnetArbeidstid) {
                    fra(18.mai(2027)) til 31.mai(2027) verdi 26.5 opprinnelse Periodestatus.Arvet
                    fra(1.juni(2027)) til 17.juni(2027) verdi 37.5 opprinnelse Periodestatus.Arvet
                    fra(18.juni(2027)) verdi 37.5 opprinnelse Periodestatus.Ny
                }

                rettighetsperioder {
                    fra(18.mai(2027)) til 31.mai(2027) harRett true
                    fra(gjenopptaksdato) harRett true
                }
            }
        }
    }

    @Test
    fun `tester beregning av meldekort etter gjenopptak`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
        }.test {
            person.søkDagpenger(21.juni(2018))

            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            val innvilgelseBehandlingId = person.behandlingId
            behandlingsresultat {
                førteTil shouldBe "Innvilgelse"
            }

            // Må ha startet forbruk for å kunne gjenoppta
            person.sendInnMeldekort(1)
            meldekortBatch(markerFerdig = true)
            behandlingsresultat {
                utbetalinger.size() shouldBe 11
                førteTil shouldBe "Endring"
            }

            // Opprett stans
            person.opprettBehandling(22.juli(2018))
            saksbehandler.leggTilOpplysning(oppholdINorge, false, "Er i utlandet", Gyldighetsperiode(22.juli(2018)))

            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat {
                førteTil shouldBe "Stans"
                rettighetsperioder shouldHaveSize 2
            }

            // Gjenoppta
            person.søkGjenopptak(23.august(2018), ønskerFraDato = 28.august(2018))
            behovsløsere.løsTilForslag()

            saksbehandler.leggTilOpplysning(oppholdINorge, true, "Tilbake fra utlandet", Gyldighetsperiode(23.august(2018)))
            behovsløsere.løsTilForslag()

            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            behandlingsresultat(4) {
                behandlingskjedeId shouldBe innvilgelseBehandlingId
                førteTil shouldBe "Gjenopptak"
            }

            // Skal fortsette med meldekort
            person.sendInnMeldekort(6)
            meldekortBatch(markerFerdig = true)
            behandlingsresultat(5) {
                utbetalinger.size() shouldBe 24
                førteTil shouldBe "Endring"

                // Retten til gjenopptak skal ikke være revurdert i beregningen, men beholdt fra innvilgelsen
                opplysninger(Gjenopptak.skalGjenopptas).shouldForNone { it.opprinnelse shouldBe Periodestatus.Ny }
            }
        }
    }

    @Test
    fun `meldekort etter gjenopptak ser ny beregnet arbeidstid fra gjenopptaket`() {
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

            person.opprettBehandling(22.juli(2018))
            saksbehandler.leggTilOpplysning(oppholdINorge, false, "Er i utlandet", Gyldighetsperiode(22.juli(2018)))
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            person.søkGjenopptak(23.august(2018), ønskerFraDato = 28.august(2018))
            behovsløsere.løsTilForslag()
            saksbehandler.leggTilOpplysning(oppholdINorge, true, "Tilbake fra utlandet", Gyldighetsperiode(23.august(2018)))
            saksbehandler.leggTilOpplysning(beregnetArbeidstid, 20.0, "Redusert stilling", Gyldighetsperiode(28.august(2018)))
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            person.sendInnMeldekort(6)
            meldekortBatch(markerFerdig = true)

            behandlingsresultat(5) {
                førteTil shouldBe "Endring"
                opplysning(beregnetArbeidstid) {
                    fra(21.juni(2018)) til 22.august(2018) verdi 37.5 opprinnelse Periodestatus.Arvet
                    fra(23.august(2018)) til 27.august(2018) verdi 37.5 opprinnelse Periodestatus.Arvet
                    fra(28.august(2018)) verdi 20.0 opprinnelse Periodestatus.Arvet
                }
            }
        }
    }

    @Test
    fun `tre meldekort over terskel etter gjenopptak skal stanse`() {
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

            person.opprettBehandling(22.juli(2018))
            saksbehandler.leggTilOpplysning(oppholdINorge, false, "Er i utlandet", Gyldighetsperiode(22.juli(2018)))
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            person.søkGjenopptak(23.august(2018), ønskerFraDato = 28.august(2018))
            behovsløsere.løsTilForslag()
            saksbehandler.leggTilOpplysning(oppholdINorge, true, "Tilbake fra utlandet", Gyldighetsperiode(23.august(2018)))
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            person.sendInnMeldekort(6, timer = List(14) { 7 })
            meldekortBatch(markerFerdig = true)
            person.sendInnMeldekort(7, timer = List(14) { 7 })
            meldekortBatch(markerFerdig = true)
            val meldekortId = person.sendInnMeldekort(8, timer = List(14) { 7 })
            meldekortBatch(markerFerdig = false)

            behandlingsresultatForslag {
                rettighetsperioder.last().harRett shouldBe false
            }

            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn(meldekortId)

            // Ny søknad skal nullstille vilkåret, selv om skalVurderes ikke lenger er oppfylt
            person.søkGjenopptak(15.januar(2019))
            behovsløsere.løsTilForslag()

            behandlingsresultatForslag {
                opplysning(TreMeldePerioderUtentilstrekkeligTapAvArbeidstid.trePåfølgendePerioderUtenTilstrekkeligTap) {
                    fra(21.juni(2018)) til 22.august(2018) verdi true opprinnelse Periodestatus.Arvet
                    fra(23.august(2018)) til 26.august(2018) verdi true opprinnelse Periodestatus.Arvet
                    fra(27.august(2018)) til 14.januar(2019) verdi false opprinnelse Periodestatus.Arvet
                    fra(15.januar(2019)) verdi true opprinnelse Periodestatus.Ny
                }
            }
        }
    }

    @Test
    fun `gjenopptak få dager etter stans på tre meldekort krever tre nye meldekort over terskel for ny stans`() {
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

            person.opprettBehandling(22.juli(2018))
            saksbehandler.leggTilOpplysning(oppholdINorge, false, "Er i utlandet", Gyldighetsperiode(22.juli(2018)))
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            person.søkGjenopptak(23.august(2018), ønskerFraDato = 28.august(2018))
            behovsløsere.løsTilForslag()
            saksbehandler.leggTilOpplysning(oppholdINorge, true, "Tilbake fra utlandet", Gyldighetsperiode(23.august(2018)))
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            person.sendInnMeldekort(6, timer = List(14) { 7 })
            meldekortBatch(markerFerdig = true)
            person.sendInnMeldekort(7, timer = List(14) { 7 })
            meldekortBatch(markerFerdig = true)
            person.sendInnMeldekort(8, timer = List(14) { 7 })
            meldekortBatch(avklar = true)

            // Gjenopptak få dager etter stansen
            person.søkGjenopptak(8.oktober(2018))
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            // Tellingen starter på nytt: ett og to meldekort over terskel gir ikke stans
            person.sendInnMeldekort(9, timer = List(14) { 7 })
            meldekortBatch(markerFerdig = true)
            behandlingsresultat {
                rettighetsperioder.last().harRett shouldBe true
            }

            person.sendInnMeldekort(10, timer = List(14) { 7 })
            meldekortBatch(markerFerdig = true)
            behandlingsresultat {
                rettighetsperioder.last().harRett shouldBe true
            }

            person.sendInnMeldekort(11, timer = List(14) { 7 })
            meldekortBatch(markerFerdig = false)
            behandlingsresultatForslag {
                rettighetsperioder.last().harRett shouldBe false
            }
        }
    }

    @Test
    fun `flytting av søknadsdato bakover skal vurdere gjenopptak fra ny prøvingsdato`() {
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

            person.opprettBehandling(22.juli(2018))
            saksbehandler.leggTilOpplysning(oppholdINorge, false, "Er i utlandet", Gyldighetsperiode(22.juli(2018)))
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            person.søkGjenopptak(23.august(2018))
            behovsløsere.løsTilForslag()

            saksbehandler.leggTilOpplysning(Søknadstidspunkt.søknadsdato, 1.august(2018), "Flyttet bakover")
            saksbehandler.leggTilOpplysning(Søknadstidspunkt.tidligsteVurderingsdato, 1.august(2018), "Flyttet bakover")
            saksbehandler.leggTilOpplysning(Søknadstidspunkt.ønsketdato, 1.august(2018), "Flyttet bakover")
            saksbehandler.leggTilOpplysning(oppholdINorge, true, "Tilbake fra utlandet", Gyldighetsperiode(1.august(2018)))
            behovsløsere.løsTilForslag()

            behandlingsresultatForslag {
                rettighetsperioder.any { it.harRett && it.fraOgMed == 1.august(2018) } shouldBe true
                opplysninger(Gjenopptak.skalGjenopptas).any { it.gyldigFraOgMed == 1.august(2018) } shouldBe true
            }
        }
    }

    @Test
    fun `tester gjenopptak med kun én stønadsdag igjen`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
        }.test {
            person.søkDagpenger(21.juni(2018))

            behovsløsere.løsTilForslag()
            saksbehandler.leggTilOpplysning(antallStønadsdager, 8, "Kun 8 dager i perioden", Gyldighetsperiode(21.juni(2018)))
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            // Første meldekort bruker 7 dager, og 1 dag gjenstår
            person.sendInnMeldekort(1)
            meldekortBatch(markerFerdig = true)

            person.opprettBehandling(22.juli(2018))
            saksbehandler.leggTilOpplysning(oppholdINorge, false, "Er i utlandet", Gyldighetsperiode(22.juli(2018)))
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            person.søkGjenopptak(23.august(2018))
            behovsløsere.løsTilForslag()

            behandlingsresultatForslag {
                with(opplysninger(Beregning.sisteGjenståendeDager)) {
                    last().verdi.verdi shouldBe 1
                }
                opplysning(Gjenopptak.harGjenstående) {
                    fra(23.august(2018)) verdi true
                }
                opplysning(Gjenopptak.skalGjenopptas) {
                    fra(23.august(2018)) verdi true
                }
            }
        }
    }

    @Test
    fun `flytting av søknadId én dag bakover i gjenopptak etter stans på reell arbeidssøker beholder tidligere perioder`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
        }.test {
            person.søkDagpenger(8.september(2026))
            val førsteSøknadId = person.sisteSøknadId
            behovsløsere.løsTilForslag()
            saksbehandler.endreOpplysning(
                Søknadstidspunkt.søknadIdOpplysningstype,
                førsteSøknadId.toString(),
                "Flytter første søknad bakover",
                Gyldighetsperiode(7.september(2026)),
            )
            behovsløsere.løsTilForslag()
            saksbehandler.leggTilOpplysning(
                Søknadstidspunkt.ønsketdato,
                7.september(2026),
                "Flytter ønsket dato bakover",
                Gyldighetsperiode(7.september(2026)),
            )
            behovsløsere.løsTilForslag()
            saksbehandler.leggTilOpplysning(
                RegistrertArbeidssøker.oppyllerKravTilRegistrertArbeidssøker,
                true,
                "Registrert som arbeidssøker fra 07.09",
                Gyldighetsperiode(7.september(2026)),
            )
            behovsløsere.løsTilForslag()
            saksbehandler.leggTilOpplysning(
                Søknadstidspunkt.prøvingsdato,
                7.september(2026),
                "Flytter prøvingsdato bakover",
                Gyldighetsperiode(7.september(2026)),
            )
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            person.sendInnMeldekort(1)
            meldekortBatch(markerFerdig = true)

            saksbehandler.omgjørBehandling(23.september(2026))
            saksbehandler.leggTilOpplysning(
                kanJobbeHvorSomHelst,
                false,
                "Kan ikke jobbe i hele Norge",
                Gyldighetsperiode(23.september(2026)),
            )
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            val søknadId = person.søkGjenopptak(18.desember(2026))
            behovsløsere.løsTilForslag()
            saksbehandler.leggTilOpplysning(
                kanJobbeHvorSomHelst,
                true,
                "Kan jobbe i hele Norge igjen",
                Gyldighetsperiode(18.desember(2026)),
            )
            behovsløsere.løsTilForslag()

            behandlingsresultatForslag {
                with(opplysninger(Beregning.sisteGjenståendeDager)) { last().verdi.verdi shouldBe 510 }
                opplysning(Gjenopptak.harGjenstående) { fra(18.desember(2026)) verdi true }
                rettighetsperioder {
                    fra(7.september(2026)) til 22.september(2026) harRett true
                    fra(23.september(2026)) til 17.desember(2026) harRett false
                    fra(18.desember(2026)) harRett true
                }
                opplysning(Søknadstidspunkt.prøvingsdato) {
                    fra(7.september(2026)) til 17.desember(2026) verdi 7.september(2026)
                    fra(18.desember(2026)) verdi 18.desember(2026)
                }
                opplysning(Alderskrav.kravTilAlder) {
                    fra(7.september(2026)) til 17.desember(2026) verdi true
                    fra(18.desember(2026)) verdi true
                }
                opplysning(Utestengning.oppfyllerKravetTilIkkeUtestengt) {
                    fra(7.september(2026)) til 17.desember(2026) verdi true
                    fra(18.desember(2026)) verdi true
                }
                opplysning(TapAvArbeidsinntektOgArbeidstid.kravTilTapAvArbeidsinntektOgArbeidstid) {
                    fra(7.september(2026)) til 17.desember(2026) verdi true
                    fra(18.desember(2026)) verdi true
                }
                opplysning(Opphold.oppfyllerKravetTilOpphold) {
                    fra(7.september(2026)) til 17.desember(2026) verdi true
                    fra(18.desember(2026)) verdi true
                }
                opplysning(ReellArbeidssøker.kravTilArbeidssøker) {
                    fra(7.september(2026)) til 22.september(2026) verdi true
                    fra(23.september(2026)) til 17.desember(2026) verdi false
                    fra(18.desember(2026)) verdi true
                }
            }

            saksbehandler.endreOpplysning(
                Søknadstidspunkt.søknadIdOpplysningstype,
                søknadId.toString(),
                "Flytter én dag bakover",
                Gyldighetsperiode(17.desember(2026)),
            )
            behovsløsere.løsTilForslag()

            behandlingsresultatForslag {
                with(opplysninger(Beregning.sisteGjenståendeDager)) { last().verdi.verdi shouldBe 510 }
                opplysning(Gjenopptak.harGjenstående) { fra(18.desember(2026)) verdi true }
                rettighetsperioder {
                    fra(7.september(2026)) til 22.september(2026) harRett true
                    fra(23.september(2026)) til 17.desember(2026) harRett false
                    fra(18.desember(2026)) harRett true
                }
                opplysning(Søknadstidspunkt.prøvingsdato) {
                    fra(7.september(2026)) til 17.desember(2026) verdi 7.september(2026)
                    fra(18.desember(2026)) verdi 18.desember(2026)
                }
                opplysning(Alderskrav.kravTilAlder) {
                    fra(7.september(2026)) til 17.desember(2026) verdi true
                    fra(18.desember(2026)) verdi true
                }
                opplysning(Utestengning.oppfyllerKravetTilIkkeUtestengt) {
                    fra(7.september(2026)) til 17.desember(2026) verdi true
                    fra(18.desember(2026)) verdi true
                }
                opplysning(TapAvArbeidsinntektOgArbeidstid.kravTilTapAvArbeidsinntektOgArbeidstid) {
                    fra(7.september(2026)) til 17.desember(2026) verdi true
                    fra(18.desember(2026)) verdi true
                }
                opplysning(Opphold.oppfyllerKravetTilOpphold) {
                    fra(7.september(2026)) til 16.desember(2026) verdi true
                    fra(17.desember(2026)) verdi true
                }
                opplysning(ReellArbeidssøker.kravTilArbeidssøker) {
                    fra(7.september(2026)) til 22.september(2026) verdi true
                    fra(23.september(2026)) til 17.desember(2026) verdi false
                    fra(18.desember(2026)) verdi true
                }
            }
        }
    }

    @Test
    fun `gjenopptak etter flyttet ønsket dato henter ønsket dato for ny søknad`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
        }.test {
            person.søkDagpenger(8.september(2026))
            val førsteSøknadId = person.sisteSøknadId
            behovsløsere.løsTilForslag()
            saksbehandler.leggTilOpplysning(
                Søknadstidspunkt.søknadIdOpplysningstype,
                førsteSøknadId.toString(),
                "Flytter første søknad bakover",
                Gyldighetsperiode(7.september(2026)),
            )
            behovsløsere.løsTilForslag()
            saksbehandler.leggTilOpplysning(
                Søknadstidspunkt.ønsketdato,
                7.september(2026),
                "Flytter ønsket dato bakover",
                Gyldighetsperiode(7.september(2026)),
            )
            behovsløsere.løsTilForslag()
            saksbehandler.leggTilOpplysning(
                RegistrertArbeidssøker.oppyllerKravTilRegistrertArbeidssøker,
                true,
                "Registrert som arbeidssøker fra 07.09",
                Gyldighetsperiode(7.september(2026)),
            )
            behovsløsere.løsTilForslag()
            saksbehandler.leggTilOpplysning(
                Søknadstidspunkt.prøvingsdato,
                7.september(2026),
                "Flytter prøvingsdato bakover",
                Gyldighetsperiode(7.september(2026)),
            )
            behovsløsere.løsTilForslag()
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            saksbehandler.omgjørBehandling(23.september(2026))
            saksbehandler.leggTilOpplysning(
                kanJobbeHvorSomHelst,
                false,
                "Kan ikke jobbe i hele Norge",
                Gyldighetsperiode(23.september(2026)),
            )
            saksbehandler.lukkAlleAvklaringer()
            saksbehandler.godkjenn()
            saksbehandler.beslutt()

            person.søkGjenopptak(18.desember(2026))
            behovsløsere.løsTilForslag() shouldContain "ØnskerDagpengerFraDato"
        }
    }
}
