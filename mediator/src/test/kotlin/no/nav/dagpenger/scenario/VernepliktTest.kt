package no.nav.dagpenger.scenario

import io.kotest.matchers.shouldBe
import no.nav.dagpenger.inntekt.v1.Inntekt
import no.nav.dagpenger.mediator.juni
import no.nav.dagpenger.opplysning.Gyldighetsperiode
import no.nav.dagpenger.opplysning.verdier.Beløp
import no.nav.dagpenger.regel.regelsett.fastsetting.Dagpengegrunnlag.dagpengegrunnlag
import no.nav.dagpenger.regel.regelsett.fastsetting.Dagpengegrunnlag.grunnlag
import no.nav.dagpenger.regel.regelsett.fastsetting.Dagpengeperiode.ordinærPeriode
import no.nav.dagpenger.regel.regelsett.fastsetting.Dagpengeperiode.periodeFraMinsteinntekt
import no.nav.dagpenger.regel.regelsett.fastsetting.Vanligarbeidstid.fastsattVanligArbeidstid
import no.nav.dagpenger.regel.regelsett.fastsetting.VernepliktFastsetting.antallG
import no.nav.dagpenger.regel.regelsett.fastsetting.VernepliktFastsetting.vernepliktGrunnlag
import no.nav.dagpenger.regel.regelsett.vilkår.Minsteinntekt.inntektFraSkatt
import no.nav.dagpenger.regel.regelsett.vilkår.Minsteinntekt.minsteinntekt
import no.nav.dagpenger.regel.regelsett.vilkår.Verneplikt.oppfyllerKravetTilVerneplikt
import no.nav.dagpenger.regel.regelsett.vilkår.Verneplikt.skalBrukeVerneplikt
import no.nav.dagpenger.scenario.SimulertDagpengerSystem.Companion.nyttScenario
import org.junit.jupiter.api.Test
import java.time.LocalDate
import no.nav.dagpenger.opplysning.verdier.Inntekt as InntektOpplysning

class VernepliktTest {
    private val søknadsdato = 21.juni(2021)

    @Test
    fun `oppfyller kun verneplikt`() {
        nyttScenario {
            inntektSiste12Mnd = 50000
            verneplikt = true
        }.test {
            person.søkDagpenger(søknadsdato)
            behovsløsere.løsTilForslag()

            behandlingsresultatForslag {
                utfall shouldBe true
                opplysninger(minsteinntekt).last().verdi.verdi shouldBe false
                opplysninger(oppfyllerKravetTilVerneplikt).last().verdi.verdi shouldBe true
                opplysning(vernepliktGrunnlag) { fra(søknadsdato) verdi Beløp(319197) }
                opplysning(dagpengegrunnlag) { fra(søknadsdato) verdi Beløp(52490) }
            }
        }
    }

    @Test
    fun `oppfyller verneplikt og minsteinntekt via 12 mnd terskel, verneplikt gir best grunnlag`() {
        nyttScenario {
            inntektSiste12Mnd = 200000
            verneplikt = true
        }.test {
            person.søkDagpenger(søknadsdato)
            behovsløsere.løsTilForslag()

            behandlingsresultatForslag {
                utfall shouldBe true
                // Oppfyller begge vilkår
                opplysninger(minsteinntekt).last().verdi.verdi shouldBe true
                opplysninger(oppfyllerKravetTilVerneplikt).last().verdi.verdi shouldBe true

                // Bruker velger verneplikt
                opplysninger(skalBrukeVerneplikt).last().verdi.verdi shouldBe true

                // Stønadsuker for minsteinntekt
                opplysning(periodeFraMinsteinntekt) { fra(søknadsdato) verdi 52 }

                // Faktisk antall stønadsuker som gis
                opplysning(ordinærPeriode) { fra(søknadsdato) verdi 26 }

                // Faktisk grunnlag s m gis
                opplysning(grunnlag) { fra(søknadsdato) verdi Beløp(319197) }

                // Faktisk fastsatt vanlig arbeidstid
                opplysning(fastsattVanligArbeidstid) { fra(søknadsdato) verdi 37.5 }

                // Antall G som gis som grunnlag for verneplikt
                opplysning(antallG) { fra(søknadsdato) verdi 3.0 }

                // Grunnlag som gis ved verneplikt (3G)
                opplysning(vernepliktGrunnlag) { fra(søknadsdato) verdi Beløp(319197) }

                // Grunnlag som gis ved ordinært grunnlag (3G)
                opplysning(dagpengegrunnlag) { fra(søknadsdato) verdi Beløp(209961) }
            }
        }
    }

    @Test
    fun `oppfyller verneplikt og minsteinntekt via 12 mnd terskel, ordinært grunnlag er best`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
            verneplikt = true
        }.test {
            person.søkDagpenger(søknadsdato)
            behovsløsere.løsTilForslag()

            behandlingsresultatForslag {
                utfall shouldBe true
                // Oppfyller begge vilkår
                opplysninger(minsteinntekt).last().verdi.verdi shouldBe true
                opplysninger(oppfyllerKravetTilVerneplikt).last().verdi.verdi shouldBe true

                // Bruker velger verneplikt
                opplysninger(skalBrukeVerneplikt).last().verdi.verdi shouldBe false

                // Stønadsuker for minsteinntekt
                opplysning(periodeFraMinsteinntekt) { fra(søknadsdato) verdi 104 }

                // Faktisk antall stønadsuker som gis
                opplysning(ordinærPeriode) { fra(søknadsdato) verdi 104 }

                // Faktisk grunnlag sm gis
                opplysning(grunnlag) { fra(søknadsdato) verdi Beløp(524904) }

                // Faktisk fastsatt vanlig arbeidstid
                opplysning(fastsattVanligArbeidstid) { fra(søknadsdato) verdi 37.5 }

                // Antall G som gis som grunnlag for verneplikt
                opplysning(antallG) { fra(søknadsdato) verdi 3.0 }

                // Grunnlag som gis ved verneplikt (3G)
                opplysning(vernepliktGrunnlag) { fra(søknadsdato) verdi Beløp(319197) }

                // Grunnlag som gis ved ordinært grunnlag (3G)
                opplysning(dagpengegrunnlag) { fra(søknadsdato) verdi Beløp(524904) }
            }
        }
    }

    @Test
    fun `oppfyller verneplikt og minsteinntekt via 36 mnd terskel`() {
        nyttScenario {
            verneplikt = true
        }.test {
            person.søkDagpenger(søknadsdato)
            behovsløsere.løsTilForslag()

            // 110 000 per år: under 1,5 G for siste 12 mnd, men over 3 G for siste 36 mnd
            val inntektOverTreÅr = person.inntektPerÅr(110000, 110000, 110000)
            saksbehandler.leggTilOpplysning(
                inntektFraSkatt,
                InntektOpplysning(inntektOverTreÅr),
                "Inntekt fordelt på tre år",
                Gyldighetsperiode(søknadsdato),
            )

            behandlingsresultatForslag {
                utfall shouldBe true
                // Oppfyller begge vilkår
                opplysninger(minsteinntekt).last().verdi.verdi shouldBe true
                opplysninger(oppfyllerKravetTilVerneplikt).last().verdi.verdi shouldBe true

                // Bruker velger verneplikt
                opplysninger(skalBrukeVerneplikt).last().verdi.verdi shouldBe true

                // Stønadsuker for minsteinntekt
                opplysning(periodeFraMinsteinntekt) { fra(søknadsdato) verdi 52 }

                // Faktisk antall stønadsuker som gis
                opplysning(ordinærPeriode) { fra(søknadsdato) verdi 26 }

                // Faktisk grunnlag sm gis
                opplysning(grunnlag) { fra(søknadsdato) verdi Beløp(319197) }

                // Faktisk fastsatt vanlig arbeidstid
                opplysning(fastsattVanligArbeidstid) { fra(søknadsdato) verdi 37.5 }

                // Antall G som gis som grunnlag for verneplikt
                opplysning(antallG) { fra(søknadsdato) verdi 3.0 }

                // Grunnlag som gis ved verneplikt (3G)
                opplysning(vernepliktGrunnlag) { fra(søknadsdato) verdi Beløp(319197) }

                // Grunnlag som gis ved ordinært grunnlag (3G)
                opplysning(dagpengegrunnlag) { fra(søknadsdato) verdi Beløp(117829) }
            }
        }
    }

    @Test
    fun `søkt om verneplikt, men oppfyller hverken verneplikt eller minsteinntekt`() {
        nyttScenario {
            inntektSiste12Mnd = 50000
            verneplikt = true
        }.test {
            person.søkDagpenger(søknadsdato)
            behovsløsere.løsTilForslag()

            saksbehandler.leggTilOpplysning(oppfyllerKravetTilVerneplikt, false, "Oppfyller ikke verneplikt", Gyldighetsperiode())

            behandlingsresultatForslag {
                utfall shouldBe false
                opplysninger(minsteinntekt).last().verdi.verdi shouldBe false
                opplysninger(oppfyllerKravetTilVerneplikt).last().verdi.verdi shouldBe false
            }
        }
    }

    @Test
    fun `søkt om verneplikt, oppfyller ikke verneplikt, men oppfyller minsteinntekt`() {
        nyttScenario {
            inntektSiste12Mnd = 500000
            verneplikt = true
        }.test {
            person.søkDagpenger(søknadsdato)
            behovsløsere.løsTilForslag()

            saksbehandler.leggTilOpplysning(oppfyllerKravetTilVerneplikt, false, "Oppfyller ikke verneplikt", Gyldighetsperiode())

            behandlingsresultatForslag {
                utfall shouldBe true
                opplysninger(minsteinntekt).last().verdi.verdi shouldBe true
                opplysninger(oppfyllerKravetTilVerneplikt).last().verdi.verdi shouldBe false
                opplysninger(skalBrukeVerneplikt).last().verdi.verdi shouldBe false
                opplysning(vernepliktGrunnlag) { fra(søknadsdato) verdi Beløp(319197) }
                opplysning(dagpengegrunnlag) { fra(søknadsdato) verdi Beløp(524904) }
            }
        }
    }

    // Beløpene plasseres i siste måned i hver 12-månedersperiode før søknadstidspunktet
    private fun Mennesket.inntektPerÅr(
        førsteÅr: Int,
        andreÅr: Int,
        tredjeÅr: Int,
    ): Inntekt {
        val måneder: List<LocalDate> = listOf(2, 14, 26).map { søknadsdato.minusMonths(it.toLong()) }
        val inntekter = listOf(førsteÅr, andreÅr, tredjeÅr).zip(måneder) { beløp, dato -> inntekt(beløp, dato) }
        return Inntekt(
            inntektsId = inntekter.first().inntektsId,
            inntektsListe = inntekter.flatMap { it.inntektsListe },
            sisteAvsluttendeKalenderMåned = inntekter.first().sisteAvsluttendeKalenderMåned,
        )
    }
}
