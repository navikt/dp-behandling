package no.nav.dagpenger.regel.regelsett.vilkår

import no.nav.dagpenger.avklaring.Kontrollpunkt
import no.nav.dagpenger.opplysning.Opplysningsformål.Bruker
import no.nav.dagpenger.opplysning.Opplysningstype
import no.nav.dagpenger.opplysning.Opplysningstype.Companion.aldriSynlig
import no.nav.dagpenger.opplysning.Opplysningstype.Companion.boolsk
import no.nav.dagpenger.opplysning.OverlappStrategi
import no.nav.dagpenger.opplysning.dsl.fastsettelse
import no.nav.dagpenger.opplysning.folketrygden
import no.nav.dagpenger.opplysning.regel.GyldighetsperiodeStrategi
import no.nav.dagpenger.opplysning.regel.enAv
import no.nav.dagpenger.opplysning.regel.erEtterArvetSannPeriode
import no.nav.dagpenger.opplysning.regel.erSann
import no.nav.dagpenger.opplysning.regel.ingenAv
import no.nav.dagpenger.opplysning.regel.innhentMed
import no.nav.dagpenger.opplysning.regel.somUtgangspunkt
import no.nav.dagpenger.regel.Avklaringspunkter
import no.nav.dagpenger.regel.Behov.Lønnsgaranti
import no.nav.dagpenger.regel.Behov.Ordinær
import no.nav.dagpenger.regel.Behov.Permittert
import no.nav.dagpenger.regel.Behov.PermittertFiskeforedling
import no.nav.dagpenger.regel.OpplysningsTyper.ErReellArbeidssøkerVurdertId
import no.nav.dagpenger.regel.OpplysningsTyper.HarRettTilOrdinærId
import no.nav.dagpenger.regel.OpplysningsTyper.IngenArbeidId
import no.nav.dagpenger.regel.OpplysningsTyper.LønnsgarantiId
import no.nav.dagpenger.regel.OpplysningsTyper.OrdinærId
import no.nav.dagpenger.regel.OpplysningsTyper.PermittertFiskeforedlingId
import no.nav.dagpenger.regel.OpplysningsTyper.PermittertId
import no.nav.dagpenger.regel.OpplysningsTyper.RettighetstypeId
import no.nav.dagpenger.regel.OpplysningsTyper.SkalVernepliktVurderesId
import no.nav.dagpenger.regel.OpplysningsTyper.skalEksportVurderesId
import no.nav.dagpenger.regel.OpplysningsTyper.skalEtableringVurderesId
import no.nav.dagpenger.regel.OpplysningsTyper.skalGjenopptakVurderesId
import no.nav.dagpenger.regel.kravPåDagpenger
import no.nav.dagpenger.regel.regelsett.vilkår.Søknadstidspunkt.søknadIdOpplysningstype
import no.nav.dagpenger.regel.regelsett.vilkår.Søknadstidspunkt.tidligsteVurderingsdato
import no.nav.dagpenger.regel.regelsett.vilkår.Verneplikt.avtjentVerneplikt

object Rettighetstype {
    val skalReellArbeidssøkerVurderes: Opplysningstype<Boolean> =
        boolsk(
            ErReellArbeidssøkerVurdertId,
            "Skal reell arbeidssøker vurderes",
            overlappStrategi = OverlappStrategi.KUN_SISTE,
            synlig = { !kravPåDagpenger(it) || !it.erSann(skalReellArbeidssøkerVurderes) },
        )

    val ordinærArbeid =
        boolsk(OrdinærId, beskrivelse = "Har rett til ordinære dagpenger gjennom arbeidsforhold", behovId = Ordinær, synlig = aldriSynlig)
    val lønnsgaranti =
        boolsk(LønnsgarantiId, beskrivelse = "Forskutterte lønnsgarantimidler i form av dagpenger", behovId = Lønnsgaranti)

    val skalPermitteringFiskeforedlingVurderes =
        boolsk(
            PermittertFiskeforedlingId,
            "Skal permittert fra fiskeindustrien vurderes",
            Bruker,
            behovId = PermittertFiskeforedling,
            overlappStrategi = OverlappStrategi.BEVAR_HØYRE,
        )
    val skalPermitteringVurderes =
        boolsk(
            PermittertId,
            "Skal permittering vurderes",
            Bruker,
            behovId = Permittert,
            overlappStrategi = OverlappStrategi.BEVAR_HØYRE,
        )
    val skalVernepliktVurderes = boolsk(SkalVernepliktVurderesId, "Skal verneplikt vurderes", overlappStrategi = OverlappStrategi.KUN_SISTE)
    val skalGjenopptakVurderes =
        boolsk(
            skalGjenopptakVurderesId,
            "Skal gjenopptak vurderes",
            overlappStrategi = OverlappStrategi.KUN_SISTE,
            // Alt fra tidligste vurderingsdato og utover skal prøves som gjenopptak, uavhengig av hvor prøvingsdato havner
            gyldighetsperiode = GyldighetsperiodeStrategi.basertPå(tidligsteVurderingsdato),
        )
    val skalEksportVurderes = boolsk(skalEksportVurderesId, "Skal eksport vurderes", overlappStrategi = OverlappStrategi.BEVAR_HØYRE)

    private val ordinær = boolsk(HarRettTilOrdinærId, "Ordinære dagpenger", synlig = aldriSynlig)
    private val ingenArbeid = boolsk(IngenArbeidId, "Har rett til ordinære dagpenger uten arbeidsforhold", synlig = aldriSynlig)
    val skalEtableringVurderes =
        boolsk(skalEtableringVurderesId, "Skal etablering vurderes", overlappStrategi = OverlappStrategi.BEVAR_HØYRE)
    private val rettighetstype = boolsk(RettighetstypeId, beskrivelse = "Rettighetstype", behovId = "Rettighetstype", synlig = aldriSynlig)

    val regelsett =
        fastsettelse(
            folketrygden.hjemmel(0, 0, "Rettighetstype", "Rettighetstype"),
        ) {
            forutsetter(Alderskrav.regelsett)

            // Brukes for avslag
            regel(skalReellArbeidssøkerVurderes) { somUtgangspunkt(true) }

            regel(skalGjenopptakVurderes) { erEtterArvetSannPeriode(tidligsteVurderingsdato, KravPåDagpenger.harLøpendeRett) }
            regel(skalPermitteringVurderes) { innhentMed(søknadIdOpplysningstype) }
            regel(skalPermitteringFiskeforedlingVurderes) { innhentMed(søknadIdOpplysningstype) }

            regel(skalVernepliktVurderes) { erSann(avtjentVerneplikt) }
            regel(skalEksportVurderes) { somUtgangspunkt(false) }
            regel(skalEtableringVurderes) { somUtgangspunkt(false) }

            regel(ordinærArbeid) { innhentMed(søknadIdOpplysningstype) }
            regel(lønnsgaranti) { innhentMed(søknadIdOpplysningstype) }

            regel(ingenArbeid) { ingenAv(ordinærArbeid, skalPermitteringVurderes, lønnsgaranti, skalPermitteringFiskeforedlingVurderes) }
            regel(ordinær) { enAv(ordinærArbeid, ingenArbeid) }

            regel(rettighetstype) { enAv(ordinær, skalPermitteringVurderes, lønnsgaranti, skalPermitteringFiskeforedlingVurderes) }

            ønsketResultat(
                rettighetstype,
                skalPermitteringVurderes,
                skalReellArbeidssøkerVurderes,
                skalVernepliktVurderes,
                skalGjenopptakVurderes,
                skalEksportVurderes,
                skalEtableringVurderes,
            )
        }

    val ManglerReellArbeidssøkerKontroll =
        Kontrollpunkt(avklaringkode = Avklaringspunkter.ManglerReellArbeidssøker) { opplysninger ->
            kravPåDagpenger(opplysninger) && !opplysninger.erSann(skalReellArbeidssøkerVurderes)
        }
}
