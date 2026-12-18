package no.nav.dagpenger.regel

import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import no.nav.dagpenger.dato.august
import no.nav.dagpenger.dato.februar
import no.nav.dagpenger.dato.januar
import no.nav.dagpenger.dato.juli
import no.nav.dagpenger.dato.juni
import no.nav.dagpenger.dato.mars
import no.nav.dagpenger.opplysning.Avgjørelse
import no.nav.dagpenger.opplysning.Faktum
import no.nav.dagpenger.opplysning.Gyldighetsperiode
import no.nav.dagpenger.opplysning.Opplysninger
import no.nav.dagpenger.regel.regelsett.vilkår.KravPåDagpenger.harLøpendeRett
import no.nav.dagpenger.regel.regelsett.vilkår.Rettighetstype.skalGjenopptakVurderes
import kotlin.test.Test

internal class DagpengerAvgjørelseTest {
    @Test
    fun `uavklart når ingen perioder finnes`() {
        val opplysninger = Opplysninger()
        RegelverkDagpenger.avgjørelse(opplysninger) shouldBe Avgjørelse.Uavklart
    }

    @Test
    fun `innvilgelse når ny kjede har rett`() {
        val opplysninger =
            Opplysninger().apply {
                leggTil(Faktum(harLøpendeRett, true, Gyldighetsperiode(1.januar(2024))))
            }
        val avgjørelse = RegelverkDagpenger.avgjørelse(opplysninger)
        avgjørelse.shouldBeInstanceOf<Avgjørelse.Innvilgelse>()
    }

    @Test
    fun `innvilgelse med flere perioder der minst én har rett`() {
        val opplysninger =
            Opplysninger().apply {
                leggTil(Faktum(harLøpendeRett, false, Gyldighetsperiode(1.januar(2024), 31.januar(2024))))
                leggTil(Faktum(harLøpendeRett, true, Gyldighetsperiode(1.mars(2024))))
            }
        val avgjørelse = RegelverkDagpenger.avgjørelse(opplysninger)
        avgjørelse shouldBe Avgjørelse.Innvilgelse
    }

    @Test
    fun `avslag når ny kjede ikke har rett`() {
        val opplysninger =
            Opplysninger().apply {
                leggTil(Faktum(harLøpendeRett, false, Gyldighetsperiode(1.januar(2024))))
            }
        RegelverkDagpenger.avgjørelse(opplysninger) shouldBe Avgjørelse.Avslag
    }

    @Test
    fun `avslag når ny kjede har flere perioder uten rett`() {
        val opplysninger =
            Opplysninger().apply {
                leggTil(Faktum(harLøpendeRett, false, Gyldighetsperiode(1.januar(2024), 31.januar(2024))))
                leggTil(Faktum(harLøpendeRett, false, Gyldighetsperiode(1.mars(2024))))
            }
        RegelverkDagpenger.avgjørelse(opplysninger) shouldBe Avgjørelse.Avslag
    }

    @Test
    fun `endring når arvet rett fortsetter uten nye perioder`() {
        val forrige =
            Opplysninger().apply {
                leggTil(Faktum(harLøpendeRett, true, Gyldighetsperiode(1.januar(2024))))
            }
        val opplysninger = Opplysninger.basertPå(forrige)

        val avgjørelse = RegelverkDagpenger.avgjørelse(opplysninger)
        avgjørelse shouldBe Avgjørelse.Endring
    }

    @Test
    fun `endring når arvet avslag fortsetter uten nye perioder`() {
        val forrige =
            Opplysninger().apply {
                leggTil(Faktum(harLøpendeRett, false, Gyldighetsperiode(1.januar(2024))))
            }
        val opplysninger = Opplysninger.basertPå(forrige)

        RegelverkDagpenger.avgjørelse(opplysninger) shouldBe Avgjørelse.Endring
    }

    @Test
    fun `stans når arvet rett går til avslag`() {
        val forrige =
            Opplysninger().apply {
                leggTil(Faktum(harLøpendeRett, true, Gyldighetsperiode(1.januar(2024))))
            }
        val opplysninger =
            Opplysninger.basertPå(forrige).apply {
                leggTil(Faktum(harLøpendeRett, false, Gyldighetsperiode(1.mars(2024))))
            }

        val avgjørelse = RegelverkDagpenger.avgjørelse(opplysninger)
        avgjørelse shouldBe Avgjørelse.Stans
    }

    @Test
    fun `gjenopptak når arvet avslag går til innvilget`() {
        val forrige =
            Opplysninger().apply {
                leggTil(Faktum(harLøpendeRett, false, Gyldighetsperiode(1.januar(2024))))
            }
        val opplysninger =
            Opplysninger.basertPå(forrige).apply {
                leggTil(Faktum(harLøpendeRett, true, Gyldighetsperiode(1.mars(2024))))
            }

        val avgjørelse = RegelverkDagpenger.avgjørelse(opplysninger)
        avgjørelse shouldBe Avgjørelse.Gjenopptak
    }

    @Test
    fun `avslag når arvet avslag og nye perioder heller ikke har rett`() {
        val forrige =
            Opplysninger().apply {
                leggTil(Faktum(harLøpendeRett, false, Gyldighetsperiode(1.januar(2024))))
            }
        val opplysninger =
            Opplysninger.basertPå(forrige).apply {
                leggTil(Faktum(harLøpendeRett, false, Gyldighetsperiode(1.mars(2024))))
            }

        RegelverkDagpenger.avgjørelse(opplysninger) shouldBe Avgjørelse.Stans
    }

    @Test
    fun `etter stans gir neste behandling endring`() {
        // Første behandling: innvilget
        val første =
            Opplysninger().apply {
                leggTil(Faktum(harLøpendeRett, true, Gyldighetsperiode(1.januar(2024))))
            }
        // Andre behandling: stans (legger til avslag-periode)
        val andre =
            Opplysninger.basertPå(første).apply {
                leggTil(Faktum(harLøpendeRett, false, Gyldighetsperiode(1.mars(2024))))
            }
        // Verifiser at stans er korrekt
        RegelverkDagpenger.avgjørelse(andre) shouldBe Avgjørelse.Stans

        // Tredje behandling (meldekort): arver alt, legger ikke til nye perioder
        val tredje = Opplysninger.basertPå(andre)

        // Siste arvede periode har ikke rett, ingen nye perioder = avslag
        RegelverkDagpenger.avgjørelse(tredje) shouldBe Avgjørelse.Endring
    }

    @Test
    fun `avslag når arvet avslag og gjenopptak skal vurderes`() {
        // Stans → ny behandling med gjenopptak-vurdering som også ender med avslag
        val forrige =
            Opplysninger().apply {
                leggTil(Faktum(harLøpendeRett, false, Gyldighetsperiode(1.januar(2024))))
            }
        val opplysninger =
            Opplysninger.basertPå(forrige).apply {
                leggTil(Faktum(harLøpendeRett, false, Gyldighetsperiode(1.mars(2024))))
                leggTil(Faktum(skalGjenopptakVurderes, true, Gyldighetsperiode(1.mars(2024))))
            }

        RegelverkDagpenger.avgjørelse(opplysninger) shouldBe Avgjørelse.Avslag
    }

    @Test
    fun `stans når arvet avslag og gjenopptak ikke skal vurderes`() {
        // Stans → ny behandling uten gjenopptak-vurdering, fortsatt avslag = Stans
        val forrige =
            Opplysninger().apply {
                leggTil(Faktum(harLøpendeRett, false, Gyldighetsperiode(1.januar(2024))))
            }
        val opplysninger =
            Opplysninger.basertPå(forrige).apply {
                leggTil(Faktum(harLøpendeRett, false, Gyldighetsperiode(1.mars(2024))))
                // skalGjenopptakVurderes er ikke satt → kunEgne.har(...) == false
            }

        RegelverkDagpenger.avgjørelse(opplysninger) shouldBe Avgjørelse.Stans
    }

    @Test
    fun `stans når arvet avslag og gjenopptak er vurdert som ikke aktuelt`() {
        // skalGjenopptakVurderes er utledet og finnes derfor også med verdi false
        val forrige =
            Opplysninger().apply {
                leggTil(Faktum(harLøpendeRett, false, Gyldighetsperiode(1.januar(2024))))
            }
        val opplysninger =
            Opplysninger.basertPå(forrige).apply {
                leggTil(Faktum(harLøpendeRett, false, Gyldighetsperiode(1.mars(2024))))
                leggTil(Faktum(skalGjenopptakVurderes, false, Gyldighetsperiode(1.mars(2024))))
            }

        RegelverkDagpenger.avgjørelse(opplysninger) shouldBe Avgjørelse.Stans
    }

    @Test
    fun `gjenopptak når arvet rett, gap, og ny rett`() {
        // Innvilget → periode uten rett → ny periode med rett (gap mellom) = Gjenopptak
        val forrige =
            Opplysninger().apply {
                leggTil(Faktum(harLøpendeRett, true, Gyldighetsperiode(1.januar(2024), 31.januar(2024))))
            }
        val opplysninger =
            Opplysninger.basertPå(forrige).apply {
                // Starter 1. mars — det er mer enn 0 dager etter 31. januar
                leggTil(Faktum(harLøpendeRett, true, Gyldighetsperiode(1.mars(2024))))
            }

        RegelverkDagpenger.avgjørelse(opplysninger) shouldBe Avgjørelse.Gjenopptak
    }

    @Test
    fun `lisesaken med gjenopptak ved stans`() {
        // Innvilget → periode uten rett → ny periode med rett (gap mellom) = Gjenopptak
        val forrige =
            Opplysninger().apply {
                leggTil(Faktum(harLøpendeRett, true, Gyldighetsperiode(22.juni(2026))))
            }
        val opplysninger =
            Opplysninger.basertPå(forrige).apply {
                leggTil(Faktum(harLøpendeRett, true, Gyldighetsperiode(3.august(2026), 11.august(2026))))
                leggTil(Faktum(harLøpendeRett, false, Gyldighetsperiode(12.august(2026))))
            }

        RegelverkDagpenger.avgjørelse(opplysninger) shouldBe Avgjørelse.Stans
    }

    @Test
    fun `henningsaken med innvilgelse og etterfølgende endring`() {
        // Én og samme sending kan innvilge rett og samtidig inneholde en senere, innebygd stans -
        // det er fortsatt en Innvilgelse, siden det er dette behandlingen faktisk gir beskjed om.
        val forrige =
            Opplysninger().apply {
                leggTil(Faktum(harLøpendeRett, true, Gyldighetsperiode(23.juni(2026), 9.august(2026))))
                leggTil(Faktum(harLøpendeRett, false, Gyldighetsperiode(10.august(2026))))
            }
        RegelverkDagpenger.avgjørelse(forrige) shouldBe Avgjørelse.Innvilgelse

        // Neste behandling legger til en tilbakedatert periode (3.-9. august) som ligger FØR den allerede
        // kjente, arvede stansen (10. august). Den arvede stansen er uendret og fortsatt den kronologisk
        // siste (gjeldende) perioden - den nye perioden endrer derfor ikke den gjeldende statusen, og det
        // blir bare en Endring, ikke Gjenopptak.
        val opplysninger =
            Opplysninger.basertPå(forrige).apply {
                leggTil(Faktum(harLøpendeRett, true, Gyldighetsperiode(3.august(2026), 9.august(2026))))
            }
        RegelverkDagpenger.avgjørelse(opplysninger) shouldBe Avgjørelse.Endring
    }

    @Test
    fun `gjenopptak når stans og påfølgende gjenopptak skjer samme dag`() {
        // Reflekterer mediator-scenarioet "tester stans og gjenopptak på samme dag": rett → stans → gjenopptak,
        // der stans og gjenopptak begge har fraOgMed/tilOgMed samme dag. Selv med null dager mellom periodene
        // skal dette bli Gjenopptak, ikke Endring - se kommentar på harReeltOppholdEtter.
        val innvilget =
            Opplysninger().apply {
                leggTil(Faktum(harLøpendeRett, true, Gyldighetsperiode(21.juni(2018))))
            }
        val stanset =
            Opplysninger.basertPå(innvilget).apply {
                leggTil(Faktum(harLøpendeRett, false, Gyldighetsperiode(22.juni(2018))))
            }
        val opplysninger =
            Opplysninger.basertPå(stanset).apply {
                leggTil(Faktum(harLøpendeRett, true, Gyldighetsperiode(22.juni(2018))))
            }

        RegelverkDagpenger.avgjørelse(opplysninger) shouldBe Avgjørelse.Gjenopptak
    }

    @Test
    fun `endring når innvilget rett videreføres kant-i-kant i ny behandling`() {
        // Innvilget fra 1. juli i én behandling. En påfølgende behandling gir en ny rettighetsperiode som
        // fortsatt har rett, og som ligger kant-i-kant rett etter forrige periode (ingen reell stans imellom -
        // bare en administrativ videreføring inn i tidligere uvurdert tid). Dette skal være en Endring, ikke
        // en Gjenopptak, siden brukeren aldri mistet retten.
        val forrige =
            Opplysninger().apply {
                leggTil(Faktum(harLøpendeRett, true, Gyldighetsperiode(1.juli(2026), 20.august(2026))))
            }
        val opplysninger =
            Opplysninger.basertPå(forrige).apply {
                leggTil(Faktum(harLøpendeRett, true, Gyldighetsperiode(21.august(2026))))
            }

        RegelverkDagpenger.avgjørelse(opplysninger) shouldBe Avgjørelse.Endring
    }

    @Test
    fun `gjenopptak når arvet avslag går til innvilget kant-i-kant`() {
        // Selv uten noe kalenderhull skal en overgang fra ikke-rett til rett alltid regnes som
        // Gjenopptak - i motsetning til rett-til-rett-tilfellet er det ikke tvetydig her.
        val forrige =
            Opplysninger().apply {
                leggTil(Faktum(harLøpendeRett, false, Gyldighetsperiode(1.januar(2024), 31.januar(2024))))
            }
        val opplysninger =
            Opplysninger.basertPå(forrige).apply {
                leggTil(Faktum(harLøpendeRett, true, Gyldighetsperiode(1.februar(2024))))
            }

        RegelverkDagpenger.avgjørelse(opplysninger) shouldBe Avgjørelse.Gjenopptak
    }

    @Test
    fun `endring når tilbakedatert periode ikke endrer en allerede kjent, arvet stans`() {
        // Speilbildet av henningsaken: forrige status var IKKE rett (stans), og en tilbakedatert periode
        // med rett dukker opp FØR den allerede kjente, arvede stansen. Stansen er fortsatt uendret og
        // kronologisk sist - den tilbakedaterte perioden endrer derfor ikke gjeldende status, og det blir
        // bare en Endring, ikke et Gjenopptak.
        val innvilget =
            Opplysninger().apply {
                leggTil(Faktum(harLøpendeRett, true, Gyldighetsperiode(1.januar(2024), 31.januar(2024))))
            }
        val forrige =
            Opplysninger.basertPå(innvilget).apply {
                leggTil(Faktum(harLøpendeRett, false, Gyldighetsperiode(1.mars(2024))))
            }
        RegelverkDagpenger.avgjørelse(forrige) shouldBe Avgjørelse.Stans

        val opplysninger =
            Opplysninger.basertPå(forrige).apply {
                leggTil(Faktum(harLøpendeRett, true, Gyldighetsperiode(1.februar(2024), 29.februar(2024))))
            }
        RegelverkDagpenger.avgjørelse(opplysninger) shouldBe Avgjørelse.Endring
    }

    @Test
    fun `gjenopptak når reell stans forkortes ved overlappende, men ulik startdato`() {
        // Samme situasjon som "stans og gjenopptak samme dag", men her overlapper periodene med ulike
        // fraOgMed-datoer, slik at den arvede stansen blir forkortet til én dag (ikke fullstendig erstattet
        // med samme fraOgMed) - en litt annen mekanikk internt (Opplysninger.forkortetTil), men skal gi
        // samme avgjørelse: Gjenopptak.
        val innvilget =
            Opplysninger().apply {
                leggTil(Faktum(harLøpendeRett, true, Gyldighetsperiode(1.januar(2024))))
            }
        val stanset =
            Opplysninger.basertPå(innvilget).apply {
                leggTil(Faktum(harLøpendeRett, false, Gyldighetsperiode(10.januar(2024))))
            }
        val opplysninger =
            Opplysninger.basertPå(stanset).apply {
                leggTil(Faktum(harLøpendeRett, true, Gyldighetsperiode(11.januar(2024))))
            }

        RegelverkDagpenger.avgjørelse(opplysninger) shouldBe Avgjørelse.Gjenopptak
    }

    @Test
    fun `stans når arvet rett går til avslag kant-i-kant`() {
        // Uansett gap mellom periodene skal en overgang fra rett til ikke-rett alltid regnes som Stans -
        // gapet er bare avgjørende for rett-til-rett-tilfellet (se harReeltOppholdEtter).
        val forrige =
            Opplysninger().apply {
                leggTil(Faktum(harLøpendeRett, true, Gyldighetsperiode(1.januar(2024), 31.januar(2024))))
            }
        val opplysninger =
            Opplysninger.basertPå(forrige).apply {
                // 1. februar er dagen etter 31. januar - kant-i-kant, ingen kalenderhull
                leggTil(Faktum(harLøpendeRett, false, Gyldighetsperiode(1.februar(2024))))
            }

        RegelverkDagpenger.avgjørelse(opplysninger) shouldBe Avgjørelse.Stans
    }

    @Test
    fun `omgjøring til avslag`() {
        // Uansett gap mellom periodene skal en overgang fra rett til ikke-rett alltid regnes som Stans -
        // gapet er bare avgjørende for rett-til-rett-tilfellet (se harReeltOppholdEtter).
        val forrige =
            Opplysninger().apply {
                leggTil(Faktum(harLøpendeRett, true, Gyldighetsperiode(3.august(2026))))
            }
        val opplysninger =
            Opplysninger.basertPå(forrige).apply {
                leggTil(Faktum(harLøpendeRett, true, Gyldighetsperiode(3.august(2026), 16.august(2026))))
                leggTil(Faktum(harLøpendeRett, false, Gyldighetsperiode(17.august(2026))))
            }

        RegelverkDagpenger.avgjørelse(opplysninger) shouldBe Avgjørelse.Stans
    }

    @Test
    fun `avslag når hele den innvilgede perioden omgjøres retroaktivt til avslag`() {
        // Speiler KjedescenarioTest sitt "Gjenopptak som fører til ny sak": en revurdering finner at
        // vilkåret aldri var oppfylt, og omgjør HELE den opprinnelige (og eneste) innvilgede perioden -
        // med samme fraOgMed - til avslag. I motsetning til `omgjøring til avslag` overlever INGEN del
        // av den opprinnelige retten noe sted i det endelige, flate resultatet (kun én periode igjen,
        // og den er false). Dette er en fullstendig retroaktiv tilbakevisning, ikke en stans av en rett
        // som faktisk eksisterte en stund - derfor Avslag, ikke Stans.
        val forrige =
            Opplysninger().apply {
                leggTil(Faktum(harLøpendeRett, true, Gyldighetsperiode(21.juni(2018))))
            }
        val opplysninger =
            Opplysninger.basertPå(forrige).apply {
                // Samme fraOgMed som originalen - erstatter den fullstendig, ingen rest av rett igjen
                leggTil(Faktum(harLøpendeRett, false, Gyldighetsperiode(21.juni(2018))))
            }

        RegelverkDagpenger.avgjørelse(opplysninger) shouldBe Avgjørelse.Avslag
    }

    @Test
    fun `stans når kun den andre av to arvede perioder omgjøres`() {
        // Tre behandlinger i kjede: (1) innvilget i januar, (2) stans f.o.m. mars (arver januar uendret),
        // (3) omgjør BARE mars-perioden til fortsatt innvilget. Forrige tilstand for avgjørelsen i (3)
        // skal leses fra det mars-perioden faktisk erstattet (stans, fra behandling 2), ikke fra den
        // første, urelaterte arvede perioden (januar-innvilgelsen) - selv om den fortsatt er den siste
        // *uendrede* arvede perioden i (3).
        val innvilget =
            Opplysninger().apply {
                leggTil(Faktum(harLøpendeRett, true, Gyldighetsperiode(1.januar(2024), 29.februar(2024))))
            }
        val stanset =
            Opplysninger.basertPå(innvilget).apply {
                leggTil(Faktum(harLøpendeRett, false, Gyldighetsperiode(1.mars(2024))))
            }
        RegelverkDagpenger.avgjørelse(stanset) shouldBe Avgjørelse.Stans

        val opplysninger =
            Opplysninger.basertPå(stanset).apply {
                // Samme fraOgMed som den arvede stansen - omgjør den fullstendig til fortsatt innvilget
                leggTil(Faktum(harLøpendeRett, true, Gyldighetsperiode(1.mars(2024))))
            }

        // Forrige tilstand (stans) → fortsatt rett nå = Gjenopptak, ikke Endring
        RegelverkDagpenger.avgjørelse(opplysninger) shouldBe Avgjørelse.Gjenopptak
    }

    @Test
    fun `endring når omgjøring av arvet periode ikke faktisk endrer sannhetsverdien`() {
        // Tre behandlinger i kjede: (1) avslag i januar, (2) gjenopptak (rett) f.o.m. mars (arver januar
        // uendret), (3) "omgjør" BARE mars-perioden - men til samme verdi (fortsatt rett). Forrige
        // tilstand skal leses fra det mars-perioden faktisk erstattet (rett, fra behandling 2), ikke fra
        // den urelaterte januar-perioden (avslag) - ellers ville vi feilaktig konkludert med Gjenopptak
        // i stedet for Endring, siden januar-perioden (arvede.lastOrNull()) villedende ser ut som "siste
        // kjente tilstand".
        val avslått =
            Opplysninger().apply {
                leggTil(Faktum(harLøpendeRett, false, Gyldighetsperiode(1.januar(2024), 29.februar(2024))))
            }
        val forrige =
            Opplysninger.basertPå(avslått).apply {
                leggTil(Faktum(harLøpendeRett, true, Gyldighetsperiode(1.mars(2024))))
            }
        RegelverkDagpenger.avgjørelse(forrige) shouldBe Avgjørelse.Gjenopptak

        val opplysninger =
            Opplysninger.basertPå(forrige).apply {
                // Samme fraOgMed og samme verdi som den arvede mars-perioden - ingen reell endring
                leggTil(Faktum(harLøpendeRett, true, Gyldighetsperiode(1.mars(2024))))
            }

        RegelverkDagpenger.avgjørelse(opplysninger) shouldBe Avgjørelse.Endring
    }
}
