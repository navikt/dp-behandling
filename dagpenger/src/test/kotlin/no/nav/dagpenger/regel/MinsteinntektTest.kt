package no.nav.dagpenger.regel

import io.kotest.matchers.shouldBe
import no.nav.dagpenger.opplysning.Faktum
import no.nav.dagpenger.opplysning.Opplysninger
import no.nav.dagpenger.regel.regelsett.vilkår.Alderskrav.kravTilAlder
import no.nav.dagpenger.regel.regelsett.vilkår.Minsteinntekt.minsteinntekt
import no.nav.dagpenger.regel.regelsett.vilkår.Minsteinntekt.regelsett
import no.nav.dagpenger.regel.regelsett.vilkår.Verneplikt.oppfyllerKravetTilVerneplikt
import no.nav.dagpenger.regel.regelsett.vilkår.Verneplikt.skalBrukeVerneplikt
import org.junit.jupiter.api.Test

class MinsteinntektTest {
    @Test
    fun `valider oppførsel til hvisRelevant`() {
        // Avslag på alder skal ikke prøve inntekt
        regelsett.påvirkerResultat(opplysninger(alder = false, inntekt = false, verneplikt = false)) shouldBe false

        // Oppfylt alder skal prøve inntekt
        regelsett.påvirkerResultat(opplysninger(alder = true, inntekt = false, verneplikt = false)) shouldBe true

        // Fortsatt med med inntekt
        regelsett.påvirkerResultat(opplysninger(alder = true, inntekt = true, verneplikt = false)) shouldBe true

        // Fortsatt med med verneplikt
        regelsett.påvirkerResultat(opplysninger(alder = true, inntekt = true, verneplikt = true)) shouldBe true

        // Bare verneplikt skal minsteinntekt ikke med
        regelsett.påvirkerResultat(opplysninger(alder = true, inntekt = false, verneplikt = true)) shouldBe false
    }

    private fun opplysninger(
        alder: Boolean,
        inntekt: Boolean,
        verneplikt: Boolean,
    ): Opplysninger =
        Opplysninger.med(
            Faktum(kravTilAlder, alder),
            Faktum(minsteinntekt, inntekt),
            Faktum(skalBrukeVerneplikt, verneplikt),
            Faktum(oppfyllerKravetTilVerneplikt, verneplikt),
        )
}
