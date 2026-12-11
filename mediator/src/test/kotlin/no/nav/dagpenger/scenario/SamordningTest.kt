package no.nav.dagpenger.scenario

import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import no.nav.dagpenger.dato.desember
import no.nav.dagpenger.dato.januar
import no.nav.dagpenger.dato.november
import no.nav.dagpenger.opplysning.Gyldighetsperiode
import no.nav.dagpenger.opplysning.verdier.Beløp
import no.nav.dagpenger.regel.regelsett.fastsetting.DagpengenesStørrelse.dagsatsEtterSamordningMedBarnetillegg
import no.nav.dagpenger.regel.regelsett.fastsetting.Samordning.sykepenger
import no.nav.dagpenger.regel.regelsett.fastsetting.Samordning.sykepengerDagsats
import no.nav.dagpenger.regel.regelsett.fastsetting.Samordning.utfallEtterSamordning
import no.nav.dagpenger.regel.regelsett.vilkår.Rettighetstype
import no.nav.dagpenger.regel.regelsett.vilkår.Søknadstidspunkt.prøvingsdato
import no.nav.dagpenger.scenario.SimulertDagpengerSystem.Companion.nyttScenario
import org.junit.jupiter.api.Test

class SamordningTest {
    @Test
    fun `samordning som gir sats over 0 skal innvilges`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
            sykepenger = true
        }.test {
            person.søkDagpenger(2.november(2026))
            behovsløsere.løsTilForslag()

            behandlingsresultatForslag(1) {
                opplysninger(dagsatsEtterSamordningMedBarnetillegg).single().verdi.verdi shouldBe 1200
            }

            saksbehandler.leggTilOpplysning(
                sykepengerDagsats,
                Beløp(100),
                "Saksbehandler har lagt til opplysning om dagsats for sykepenger",
            )

            behandlingsresultatForslag(2) {
                rettighetsperioder shouldHaveSize 1
                rettighetsperioder.single().fraOgMed shouldBe 2.november(2026)
                rettighetsperioder.single().harRett shouldBe true

                opplysninger(dagsatsEtterSamordningMedBarnetillegg).single().verdi.verdi shouldBe 1100

                opplysninger(sykepenger) {
                    this shouldHaveSize 1
                    single().verdi.verdi shouldBe true
                }
                opplysninger(utfallEtterSamordning) {
                    this shouldHaveSize 1
                    single().verdi.verdi shouldBe true
                }
            }
        }
    }

    @Test
    fun `gir ikke rett om det samordnes til null`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
            sykepenger = true
        }.test {
            person.søkDagpenger(2.november(2026))
            behovsløsere.løsTilForslag()

            behandlingsresultatForslag(1) {
                opplysninger(dagsatsEtterSamordningMedBarnetillegg).single().verdi.verdi shouldBe 1200
            }

            saksbehandler.leggTilOpplysning(
                sykepengerDagsats,
                Beløp(1300),
                "Saksbehandler har lagt til opplysning om dagsats for sykepenger",
            )

            behandlingsresultatForslag(2) {
                rettighetsperioder shouldHaveSize 1
                rettighetsperioder.single().fraOgMed shouldBe 2.november(2026)
                rettighetsperioder.single().harRett shouldBe false

                opplysninger(dagsatsEtterSamordningMedBarnetillegg) shouldHaveSize 0

                opplysninger(sykepenger) {
                    this shouldHaveSize 1
                    single().verdi.verdi shouldBe true
                }
                opplysninger(utfallEtterSamordning) {
                    this shouldHaveSize 1
                    single().verdi.verdi shouldBe false
                }
            }
        }
    }

    @Test
    fun `Samordning i en periode skal redusere satsen`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
            sykepenger = true
        }.test {
            person.søkDagpenger(2.november(2026))
            behovsløsere.løsTilForslag()

            behandlingsresultatForslag(1) {
                opplysninger(dagsatsEtterSamordningMedBarnetillegg).single().verdi.verdi shouldBe 1200
            }

            saksbehandler.leggTilOpplysning(
                sykepengerDagsats,
                Beløp(600),
                "Saksbehandler har lagt til opplysning om dagsats for sykepenger",
                gyldighetsperiode = Gyldighetsperiode(12.november(2026), 31.desember(2026)),
            )

            behovsløsere.løsTilForslag()

            behandlingsresultatForslag(2) {
                rettighetsperioder {
                    fra(2.november(2026)) harRett true
                }

                opplysning(dagsatsEtterSamordningMedBarnetillegg) {
                    fra(2.november(2026)) til 11.november(2026) verdi Beløp(1200)
                    fra(12.november(2026)) til 31.desember(2026) verdi Beløp(600)
                    fra(1.januar(2027)) verdi Beløp(1200)
                }
            }
        }
    }

    @Test
    fun `Har foreldrepenger i en periode`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
        }.test {
            person.søkDagpenger(16.november(2026), ønskerFraDato = 21.november(2026))
            behovsløsere.løsTilForslag()

            saksbehandler.leggTilOpplysning(
                prøvingsdato,
                16.november(2026),
                "Saksbehandler har lagt til opplysning om dagsats for sykepenger",
                Gyldighetsperiode(16.november(2026)),
            )
            behovsløsere.løsTilForslag()
            saksbehandler.leggTilOpplysning(
                Rettighetstype.skalReellArbeidssøkerVurderes,
                false,
                "avslag",
                Gyldighetsperiode(16.november(2026)),
            )

            behovsløsere.løsTilForslag()
            saksbehandler.leggTilOpplysning(
                sykepenger,
                true,
                "Saksbehandler har lagt til opplysning om dagsats for sykepenger",
                Gyldighetsperiode(16.november(2026), 2.desember(2026)),
            )
            saksbehandler.leggTilOpplysning(
                sykepenger,
                false,
                "Saksbehandler har lagt til opplysning om dagsats for sykepenger",
                Gyldighetsperiode(3.desember(2026)),
            )
            saksbehandler.leggTilOpplysning(
                sykepengerDagsats,
                Beløp(1590),
                "Saksbehandler har lagt til opplysning om dagsats for sykepenger",
                Gyldighetsperiode(16.november(2026), 2.desember(2026)),
            )
            saksbehandler.leggTilOpplysning(
                sykepengerDagsats,
                Beløp(0),
                "Saksbehandler har lagt til opplysning om dagsats for sykepenger",
                Gyldighetsperiode(3.desember(2026)),
            )
            behovsløsere.løsTilForslag()

            behandlingsresultatForslag(7) {
                rettighetsperioder {
                    fra(16.november(2026)) harRett false
                }

                opplysninger(sykepenger) {
                    this shouldHaveSize 2
                    last().verdi.verdi shouldBe false
                }
                opplysning(utfallEtterSamordning) {
                    fra(16.november(2026)) verdi false
                }
            }
        }
    }
}
