package no.nav.dagpenger.regel.regelsett.vilkår

import no.nav.dagpenger.opplysning.Opplysningstype.Companion.boolsk
import no.nav.dagpenger.opplysning.Opplysningstype.Companion.dato
import no.nav.dagpenger.opplysning.dsl.vilkår
import no.nav.dagpenger.opplysning.forskriftTilFolketrygden
import no.nav.dagpenger.opplysning.regel.GyldighetsperiodeStrategi
import no.nav.dagpenger.opplysning.regel.alleMedGyldighetsperiodeFra
import no.nav.dagpenger.opplysning.regel.somUtgangspunkt
import no.nav.dagpenger.regel.OpplysningsTyper.etableringGodkjentId
import no.nav.dagpenger.regel.OpplysningsTyper.godkjentNæringsfagligId
import no.nav.dagpenger.regel.OpplysningsTyper.ikkeSelvforskyldtArbeidsledigId
import no.nav.dagpenger.regel.OpplysningsTyper.nyVirksomhetId
import no.nav.dagpenger.regel.OpplysningsTyper.overFemtiProsentEierandelId
import no.nav.dagpenger.regel.OpplysningsTyper.selvforsørgetId
import no.nav.dagpenger.regel.OpplysningsTyper.sluttDatoId
import no.nav.dagpenger.regel.regelsett.vilkår.Rettighetstype.skalEtableringVurderes
import java.time.LocalDate

object Etablering {
    val nyVirksomhet = boolsk(nyVirksomhetId, "Ny virksomhet")
    val sluttDato = dato(sluttDatoId, "Siste dato for dagpenger under etablering")
    val selvforsørget = boolsk(selvforsørgetId, "Antas å føre til selvforsørgelse")
    val godkjentNæringsfaglig = boolsk(godkjentNæringsfagligId, "Godkjent næringsfaglig vurdering")
    val ikkeSelvforskyldtArbeidsledig = boolsk(ikkeSelvforskyldtArbeidsledigId, "Ikke selvforskyldt arbeidsledig")

    // En person som mottar dagpenger og etablerer virksomhet sammen med andre som ikke mottar dagpenger eller arbeidsavklaringspenger fra Nav, må ha en eierandel i virksomheten på over 50 prosent.
    val overFemtiProsentEierandel = boolsk(overFemtiProsentEierandelId, "Over 50 prosent eierandel i virksomheten")
    val etableringGodkjent =
        boolsk(
            etableringGodkjentId,
            "Oppfyller vilkårene til etablering av egen virksomhet",
            gyldighetsperiode = GyldighetsperiodeStrategi.basertPåTilOgMed(sluttDato),
        )

    val regelsett =
        vilkår(
            forskriftTilFolketrygden.hjemmel(
                kapittel = 4,
                paragraf = 6,
                tittel = "Etablering",
                kortnavn = "Etablering",
            ),
        ) {
            aktivNår(skalEtableringVurderes)

            regel(nyVirksomhet) { somUtgangspunkt(false, skalEtableringVurderes) }
            regel(selvforsørget) { somUtgangspunkt(false, skalEtableringVurderes) }
            regel(godkjentNæringsfaglig) { somUtgangspunkt(false, skalEtableringVurderes) }
            regel(ikkeSelvforskyldtArbeidsledig) { somUtgangspunkt(false, skalEtableringVurderes) }
            regel(overFemtiProsentEierandel) { somUtgangspunkt(false, skalEtableringVurderes) }
            regel(sluttDato) { somUtgangspunkt(LocalDate.now().plusMonths(12).minusDays(1), skalEtableringVurderes) }

            utfall(etableringGodkjent) {
                alleMedGyldighetsperiodeFra(
                    nyVirksomhet,
                    selvforsørget,
                    godkjentNæringsfaglig,
                    ikkeSelvforskyldtArbeidsledig,
                    overFemtiProsentEierandel,
                    periodeFra = sluttDato,
                )
            }

            // Etablering har bare effekt når det er oppfylt; ikke oppfylt betyr at meldekortreglene gjelder som vanlig
            påvirkerResultat { it.erSann(skalEtableringVurderes) && it.erSann(etableringGodkjent) }
        }
}
