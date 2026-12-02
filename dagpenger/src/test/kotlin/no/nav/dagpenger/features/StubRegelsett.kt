package no.nav.dagpenger.features

import no.nav.dagpenger.opplysning.dsl.fastsettelse
import no.nav.dagpenger.opplysning.regel.somUtgangspunkt
import no.nav.dagpenger.opplysning.tomHjemmel
import no.nav.dagpenger.regel.regelsett.fastsetting.Dagpengegrunnlag.grunnlagForVernepliktErGunstigst

// Verneplikt-vilkåret avhenger av om verneplikt er gunstigst, som ellers fastsettes i Dagpengegrunnlag
val vernepliktErIkkeGunstigstStub =
    fastsettelse(tomHjemmel("stub")) {
        regel(grunnlagForVernepliktErGunstigst) { somUtgangspunkt(false) }
    }
