# Dokumentasjon av opplysninger

Dette er opplysninger som blir brukt av regelverket. 

 UUID og datatype er en unik identifikator for opplysningstypen. Den skal _ALDRI_ endres. Beskrivelse og behovId kan endres. 
 
 For nye opplysningtyper, generer en ny UUID og legg til.
 
 Generering av UUID kan gjøres med UUIDv7.ny() i Kotlin
## Regelsett
### § 0-0. Meldekortberegning
*Type:* Fastsettelse
#### Avhenger på data fra
- [§ 4-15. Antall stønadsuker (stønadsperiode)](#-4-15-antall-stønadsuker-(stønadsperiode))
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|e8e28792-0ad4-4419-9cda-b166036e0fd9|Antall dager med sanksjon som er forbrukt|Heltall|int|| Dager|Resultat
|fba5f0fb-4510-4c0b-8a78-4ead6111840e|Siste dag med forbruk av sanksjon|Dato|LocalDate|||Utgangspunkt
|01948ea0-36e8-72cc-aa4f-16bc446ed3bd|Arbeidsdag|Boolsk|boolean|||Resultat
|01948ea0-e25c-7c47-8429-a05045d80eca|Arbeidstimer på en arbeidsdag|Desimaltall|double|| Timer|Resultat
|01948ea0-ffdc-7964-ab55-52a7e35e1020|Dag som fører til forbruk av dagpengeperiode|Boolsk|boolean|||Resultat
|01948ea2-22f3-7da8-9547-90d0c64e74e0|Terskel for hvor mye arbeid som kan utføres samtidig med dagpenger|Desimaltall|double|| Prosent|Resultat
|01956ab8-126c-7636-803e-a5d87eda2015|Har meldt seg via meldekort|Boolsk|boolean|||Resultat
|01956abd-2871-7517-a332-b462c0c31292|Meldeperiode|PeriodeDataType|Periode|||Resultat
|01957069-d7d5-7f7c-b359-c00686fbf1f7|Penger som skal utbetales|Penger|Beløp|||Resultat
|01973a27-d8b3-7ffd-a81a-a3826963b079|Forbrukt egenandel|Penger|Beløp|||Resultat
|01992934-66e4-7606-bdd3-c6c9dd420ffd|Antall dager som er forbrukt|Heltall|int|| Dager|Resultat
|01992956-e349-76b1-8f68-c9d481df3a32|Antall dager som gjenstår|Heltall|int|| Dager|Resultat
|01994cfd-9a27-762e-81fa-61f550467c95|Penger som skal utbetales for perioden|Penger|Beløp|||Resultat
|01997b70-6e6e-702a-a296-18ae5fb9621d|Oppfyller kravet til tapt arbeidstid i perioden|Boolsk|boolean|||Resultat
|01997b70-a12c-7622-bff8-82a20687e640|Gjenstående egenandel|Penger|Beløp|||Resultat
|019a81bf-50e1-7f1d-b23b-f30265b16042|Har meldt seg i tide|Boolsk|boolean|||Resultat
|019a9b47-2442-7533-bc71-a71a4600c49a|Meldedato|Dato|LocalDate|||Resultat
|019ae986-43bb-7529-af23-9b3d309501eb|Sum av fastsatt vanlig arbeidstid|Desimaltall|double|| Timer|Resultat
|019ae986-81bf-7b29-9458-446e6dbaedae|Sum av arbeidede timer|Desimaltall|double|| Timer|Resultat
|019ae986-a128-72f0-9868-032bc8a57b21|Prosentfaktor|Desimaltall|double|||Resultat
|019cf5f9-b3ef-7464-8be7-a0f8c3d8f7b2|Siste forbruksdato|Dato|LocalDate|||Utgangspunkt
|019d007f-8696-7409-bd51-f4fbfc4babb4|Siste antall dager som gjenstår|Heltall|int|| Dager|Intern
|019d7244-fa9a-71e6-89b3-a2acef856ef5|Maks antall perioder en kan ha påfølgende tap av arbeidstid|Heltall|int|||Resultat
|019df7d6-5157-7e29-b582-d3d1dfcc30c5|Antall bortfallsdager som er forbrukt|Heltall|int|| Dager|Resultat
|019df7d6-5159-7290-b8a1-9fc9edc58579|Antall bortfallsdager som gjenstår|Heltall|int|| Dager|Resultat
|019df7d6-515a-7458-bdc1-8fa2ef530152|Siste dag med forbruk av bortfall|Dato|LocalDate|||Utgangspunkt
|019df7d6-515b-79c5-9c80-6ee2bc4b951b|Siste antall bortfallsdager som gjenstår|Heltall|int|| Dager|Utgangspunkt
|019df7e6-33bc-7daa-ad4e-46ba84c3cb49|Dag med sanksjon av dagpenger|Boolsk|boolean|||Resultat
|17ca728c-1994-438d-acbf-4098bc1c0dcd|Siste antall dager med sanksjon som gjenstår|Heltall|int|| Dager|Utgangspunkt
|76d9c243-228b-4359-9550-1ebbb7ba5cb5|Antall dager med sanksjon som gjenstår|Heltall|int|| Dager|Resultat
### § 64-0. Eksport av dagpenger til EØS-land
*Type:* Vilkår
#### Avhenger på data fra
- [§ 0-0. Rettighetstype](#-0-0-rettighetstype)
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|019f608e-807e-758c-80ff-58e95f429f5a|Bruker skal ha eksport av dagpenger til EØS-land|Boolsk|boolean|||Intern
|019f6091-6e9a-782e-8d21-0a20ff720910|Bruker er registrert i vertsland|Boolsk|boolean|||Utgangspunkt
|019f6094-681b-7233-9558-da8bf7527cd3|Oppfyller vilkåret om eksport av dagpenger til EØS-land|Boolsk|boolean|||Resultat
|019f60b9-befd-7945-a7c6-72f35cc59a4d|Bruker er registrert innen fristen i vertsland|Boolsk|boolean|||Intern
|019f60c7-bcf0-7938-a425-76fe3aabb4aa|Antall dagers frist for å registrere seg i vertsland|Heltall|int|| Dager|Utgangspunkt
|019f60c8-d6db-71f3-b03c-b1102533007c|Fristdato for å registrere seg i vertsland|Dato|LocalDate|||Intern
|019f60cb-737b-70c2-8d9f-779dea0b6e3f|Dato eksport skal gjelde fra|Dato|LocalDate|||Intern
|019f60cc-dea0-7028-878c-2845f58a6133|Dato bruker registrerte seg i vertsland|Dato|LocalDate|||Intern
|019f64cd-e720-7d88-994b-7be5acee6191|Bruker er registrert etter fristen i vertsland|Boolsk|boolean|||Intern
|019f64d8-258b-791a-a7ae-c8b1d4cf9d44|Dato for gjenopptak av dagpenger|Dato|LocalDate|||Intern
### § 0-0. Krav på dagpenger
*Type:* Vilkår
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|01990a09-0eab-7957-b88f-14484a50e194|Har løpende rett til dagpenger|Boolsk|boolean|||Resultat
### § 0-0. Rettighetstype
*Type:* Fastsettelse
#### Avhenger på data fra
- [§ 3-1. Søknadstidspunkt](#-3-1-søknadstidspunkt)
- [§ 4-19. Dagpenger etter avtjent verneplikt](#-4-19-dagpenger-etter-avtjent-verneplikt)
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|0194881f-9444-7a73-a458-0af81c034d85|Har rett til ordinære dagpenger gjennom arbeidsforhold|Boolsk|boolean|Ordinær||Ekstern
|0194881f-9444-7a73-a458-0af81c034d86|Skal permittering vurderes|Boolsk|boolean|Permittert||Resultat
|0194881f-9444-7a73-a458-0af81c034d87|Forskutterte lønnsgarantimidler i form av dagpenger|Boolsk|boolean|Lønnsgaranti||Ekstern
|0194881f-9444-7a73-a458-0af81c034d88|Skal permittert fra fiskeindustrien vurderes|Boolsk|boolean|PermittertFiskeforedling||Ekstern
|0194881f-9444-7a73-a458-0af81c034d89|Har rett til ordinære dagpenger uten arbeidsforhold|Boolsk|boolean|||Intern
|0194881f-9444-7a73-a458-0af81c034d8a|Ordinære dagpenger|Boolsk|boolean|||Intern
|0194881f-9444-7a73-a458-0af81c034d8b|Rettighetstype|Boolsk|boolean|||Resultat
|0194ff86-a035-7eb0-9c60-21899f7cc0c1|Skal reell arbeidssøker vurderes|Boolsk|boolean|||Resultat
|01980cf4-9010-7bcf-b578-ca5a825d64ef|Skal verneplikt vurderes|Boolsk|boolean|||Resultat
|019d0068-8037-7d91-bfff-de88f9e87fd3|Skal gjenopptak vurderes|Boolsk|boolean|||Resultat
|019f608d-f9c5-7ccc-a6f3-c53531d1f00c|Skal eksport vurderes|Boolsk|boolean|||Resultat
|01a0c316-a2e9-7088-acb1-da5596bd0055|Skal etablering vurderes|Boolsk|boolean|||Resultat
### § 3-1. Søknadstidspunkt
*Type:* Fastsettelse
#### Avklaringer
- VirkningstidspunktForLangtFramItid - [Prøvingsdato ligger for langt fram i tid](./avklaringer.approved.md#prøvingsdato-ligger-for-langt-fram-i-tid)
- SjekkPrøvingsdato - [Prøvingsdato](./avklaringer.approved.md#prøvingsdato)
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|0194881f-91d1-7df2-ba1d-4533f37fcc73|Søknadsdato|Dato|LocalDate|||Intern
|0194881f-91d1-7df2-ba1d-4533f37fcc74|Ønsker dagpenger fra dato|Dato|LocalDate|ØnskerDagpengerFraDato||Ekstern
|0194881f-91d1-7df2-ba1d-4533f37fcc75|Søknadstidspunkt|Dato|LocalDate|||Intern
|0194881f-91d1-7df2-ba1d-4533f37fcc76|Prøvingsdato|Dato|LocalDate|||Resultat
|0194881f-91d1-7df2-ba1d-4533f37fcc77|søknadId|Tekst|String|||Utgangspunkt
|019db9de-afaf-7e46-98b4-2fd20655b80f|Vurder rett fra og med|Dato|LocalDate|||Intern
### § 4-2. Opphold i Norge
*Type:* Vilkår
#### Avklaringer
- Bostedsland - [Bostedsland er ikke Norge](./avklaringer.approved.md#bostedsland-er-ikke-norge)
#### Avhenger på data fra
- [§ 3-1. Søknadstidspunkt](#-3-1-søknadstidspunkt)
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|0194881f-9443-72b4-8b30-5f6cdb24d549|Bruker oppholder seg i Norge|Boolsk|boolean|||Intern
|0194881f-9443-72b4-8b30-5f6cdb24d54a|Oppfyller unntak for opphold i Norge|Boolsk|boolean|||Utgangspunkt
|0194881f-9443-72b4-8b30-5f6cdb24d54b|Oppfyller kravet til opphold i Norge eller unntak|Boolsk|boolean|||Resultat
|0194881f-9443-72b4-8b30-5f6cdb24d54c|Bruker er medlem av folketrygden|Boolsk|boolean|||Utgangspunkt
|0194881f-9443-72b4-8b30-5f6cdb24d54d|Oppfyller kravet til medlemskap|Boolsk|boolean|||Resultat
|0194881f-9443-72b4-8b30-5f6cdb24d54e|Kravet til opphold i Norge er oppfylt|Boolsk|boolean|||Resultat
|0196ab10-0cff-7301-99d6-65be50a50201|Bostedsland er Norge|Boolsk|boolean|BostedslandErNorge||Ekstern
### § 1-2. Frist for levering av opplysninger
*Type:* Fastsettelse
#### Avhenger på data fra
- [§ 3-1. Søknadstidspunkt](#-3-1-søknadstidspunkt)
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|0194881f-9413-77ce-92ec-d29700f04244|Inntektsopplysninger|InntektDataType|Inntekt|Inntekt||Resultat
|0194881f-9413-77ce-92ec-d29700f04246|Maks lengde på opptjeningsperiode|Heltall|int|| Måneder|Intern
|0194881f-9413-77ce-92ec-d29700f04247|Første måned av opptjeningsperiode|Dato|LocalDate|||Resultat
|0194881f-9414-7823-8d29-0e25b7feb7ce|Lovpålagt rapporteringsfrist for A-ordningen|Dato|LocalDate|||Intern
|0194881f-9414-7823-8d29-0e25b7feb7cf|Arbeidsgivers rapporteringsfrist|Dato|LocalDate|||Intern
|0194881f-9414-7823-8d29-0e25b7feb7d0|Siste avsluttende kalendermåned|Dato|LocalDate|||Resultat
### § 21-3. Medlemmets opplysningsplikt
*Type:* Vilkår
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|01a01e21-17ce-70c4-aac1-d25c30ecfac9|Har gitt alle nødvendige opplysninger?|Boolsk|boolean|||Resultat
### § 4-3. Tap av arbeidsinntekt og arbeidstid
*Type:* Vilkår
#### Avklaringer
- TapAvArbeidsinntektOgArbeidstid - [Du må velge kun én beregningsregel for tap av arbeidsinntekt og arbeidstid](./avklaringer.approved.md#du-må-velge-kun-én-beregningsregel-for-tap-av-arbeidsinntekt-og-arbeidstid)
- BeregnetArbeidstid - [Arbeidstid](./avklaringer.approved.md#arbeidstid)
#### Avhenger på data fra
- [§ 0-0. Rettighetstype](#-0-0-rettighetstype)
- [§ 3-1. Søknadstidspunkt](#-3-1-søknadstidspunkt)
- [§ 4-3. Fastsettelse av arbeidstid](#-4-3-fastsettelse-av-arbeidstid)
- [§ 4-7. Dagpenger til permitterte](#-4-7-dagpenger-til-permitterte)
- [§ 6-7. Permittering i fiskeforedlingsindustrien, sjømatindustrien og fiskeoljeindustrien](#-6-7-permittering-i-fiskeforedlingsindustrien,-sjømatindustrien-og-fiskeoljeindustrien)
- [§ 4-19. Dagpenger etter avtjent verneplikt](#-4-19-dagpenger-etter-avtjent-verneplikt)
- [§ 4-19. Verneplikt (fastsetting)](#-4-19-verneplikt-(fastsetting))
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|0194881f-9435-72a8-b1ce-9575cbc2a75e|Har krav på lønn fra arbeidsgiver|Boolsk|boolean|AndreØkonomiskeYtelser||Ekstern
|0194881f-9435-72a8-b1ce-9575cbc2a761|Oppfyller vilkåret til tap av arbeidsinntekt|Boolsk|boolean|||Resultat
|0194881f-9435-72a8-b1ce-9575cbc2a762|Krav til prosentvis tap av arbeidstid|Desimaltall|double|| Prosent|Intern
|0194881f-9435-72a8-b1ce-9575cbc2a763|Beregningsregel: Tapt arbeidstid|Boolsk|boolean|||Intern
|0194881f-9435-72a8-b1ce-9575cbc2a764|Beregningsregel: Arbeidstid siste 6 måneder|Boolsk|boolean|||Utgangspunkt
|0194881f-9435-72a8-b1ce-9575cbc2a765|Beregningsregel: Arbeidstid siste 12 måneder|Boolsk|boolean|||Utgangspunkt
|0194881f-9435-72a8-b1ce-9575cbc2a766|Beregningsregel: Arbeidstid siste 36 måneder|Boolsk|boolean|||Utgangspunkt
|0194881f-9435-72a8-b1ce-9575cbc2a767|Beregnet vanlig arbeidstid per uke før tap|Desimaltall|double|| Timer|Utgangspunkt
|0194881f-9435-72a8-b1ce-9575cbc2a768|Maksimal vanlig arbeidstid|Desimaltall|double|| Timer|Intern
|0194881f-9435-72a8-b1ce-9575cbc2a76b|Ny arbeidstid per uke|Desimaltall|double|| Timer|Utgangspunkt
|0194881f-9435-72a8-b1ce-9575cbc2a76c|Fastsatt vanlig arbeidstid etter ordinær eller verneplikt|Desimaltall|double|| Timer|Intern
|0194881f-9435-72a8-b1ce-9575cbc2a76e|Oppfyller vilkåret om tap av arbeidstid|Boolsk|boolean|||Resultat
|0194881f-9435-72a8-b1ce-9575cbc2a76f|Oppfyller vilkåret om tap av arbeidsinntekt og arbeidstid|Boolsk|boolean|||Resultat
|019522d6-846d-7173-a892-67f10016d8d2|Ordinært krav til prosentvis tap av arbeidstid|Desimaltall|double|| Prosent|Intern
|0196b4a7-23b5-7b2c-aa95-e4167d900de8|Arbeidstidsreduksjonen er ikke brukt tidligere i en full stønadsperiode|Boolsk|boolean|||Utgangspunkt
|01a03e0b-1dfa-755c-9139-297e3db68a6d|Har ikke krav på lønn fra arbeidsgiver|Boolsk|boolean|||Intern
### § 4-3. Fastsettelse av arbeidstid
*Type:* Fastsettelse
#### Avhenger på data fra
- [§ 4-3. Tap av arbeidsinntekt og arbeidstid](#-4-3-tap-av-arbeidsinntekt-og-arbeidstid)
- [§ 4-5. Reelle arbeidssøkere](#-4-5-reelle-arbeidssøkere)
- [§ 4-25. Samordning med reduserte ytelser fra folketrygden, eller redusert avtalefestet pensjon](#-4-25-samordning-med-reduserte-ytelser-fra-folketrygden,-eller-redusert-avtalefestet-pensjon)
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|0194881f-9435-72a8-b1ce-9575cbc2a76a|Fastsatt arbeidstid per uke før tap|Desimaltall|double|| Timer|Intern
### § 4-4. Krav til minsteinntekt
*Type:* Vilkår
#### Avklaringer
- SvangerskapsrelaterteSykepenger - [Svangerskapsrelaterte sykepenger](./avklaringer.approved.md#svangerskapsrelaterte-sykepenger)
- InntektNesteKalendermåned - [Inntekt neste måned](./avklaringer.approved.md#inntekt-neste-måned)
#### Avhenger på data fra
- [§ 3-1. Søknadstidspunkt](#-3-1-søknadstidspunkt)
- [§ 1-2. Frist for levering av opplysninger](#-1-2-frist-for-levering-av-opplysninger)
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|0194881f-9413-77ce-92ec-d29700f0423f|Antall G for krav til 12 mnd arbeidsinntekt|Desimaltall|double|| G|Intern
|0194881f-9413-77ce-92ec-d29700f04240|Antall G for krav til 36 mnd arbeidsinntekt|Desimaltall|double|| G|Intern
|0194881f-9413-77ce-92ec-d29700f04241|Arbeidsinntekt siste 12 måneder|Penger|Beløp|||Intern
|0194881f-9413-77ce-92ec-d29700f04242|Arbeidsinntekt siste 36 måneder|Penger|Beløp|||Intern
|0194881f-9413-77ce-92ec-d29700f04243|Grunnbeløp|Penger|Beløp|||Intern
|0194881f-9413-77ce-92ec-d29700f04245|Brutto arbeidsinntekt|InntektDataType|Inntekt|||Intern
|0194881f-9413-77ce-92ec-d29700f04248|Inntektskrav for siste 12 måneder|Penger|Beløp|||Intern
|0194881f-9413-77ce-92ec-d29700f04249|Inntektskrav for siste 36 måneder|Penger|Beløp|||Intern
|0194881f-9413-77ce-92ec-d29700f0424a|Arbeidsinntekt er over kravet for siste 12 måneder|Boolsk|boolean|||Intern
|0194881f-9413-77ce-92ec-d29700f0424b|Arbeidsinntekt er over kravet for siste 36 måneder|Boolsk|boolean|||Intern
|0194881f-9413-77ce-92ec-d29700f0424c|Oppfyller kravet til minsteinntekt|Boolsk|boolean|||Resultat
### § 10-4. Tre påfølgende meldeperioder uten tilstrekkelig tap av arbeidstid
*Type:* Vilkår
#### Avklaringer
- JobbetOverTerskel - [Stans av dagpenger på grunn av arbeid](./avklaringer.approved.md#stans-av-dagpenger-på-grunn-av-arbeid)
#### Avhenger på data fra
- [§ 3-1. Søknadstidspunkt](#-3-1-søknadstidspunkt)
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|019f45da-6f59-7155-bda1-e219a5f3dd89|Oppfyller kravene til tre meldeperioder uten tilstrekkelig tap av arbeidstid|Boolsk|boolean|||Resultat
### § 4-5. Reelle arbeidssøkere
*Type:* Vilkår
#### Avklaringer
- ReellArbeidssøkerUnntak - [Unntak til å være reell arbeidssøker](./avklaringer.approved.md#unntak-til-å-være-reell-arbeidssøker)
- IkkeRegistrertSomArbeidsøker - [Ikke registrert som arbeidssøker](./avklaringer.approved.md#ikke-registrert-som-arbeidssøker)
#### Avhenger på data fra
- [§ 3-1. Søknadstidspunkt](#-3-1-søknadstidspunkt)
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|0194881f-9435-72a8-b1ce-9575cbc2a75f|Ønsket arbeidstid|Desimaltall|double|ØnsketArbeidstid||Ekstern
|0194881f-9435-72a8-b1ce-9575cbc2a769|Minimum vanlig arbeidstid|Desimaltall|double|| Timer|Utgangspunkt
|0194881f-9435-72a8-b1ce-9575cbc2a76d|Villig til å jobbe minimum arbeidstid|Boolsk|boolean|| Timer|Intern
|0194881f-9441-7d1b-a06a-6727543a141e|Kan jobbe heltid og deltid|Boolsk|boolean|KanJobbeDeltid||Ekstern
|0194881f-9441-7d1b-a06a-6727543a141f|Det er godkjent at bruker kun søker deltidsarbeid|Boolsk|boolean|||Utgangspunkt
|0194881f-9442-707b-a6ee-e96c06877bd8|Oppfyller kravet til heltid- og deltidsarbeid|Boolsk|boolean|||Resultat
|0194881f-9442-707b-a6ee-e96c06877bd9|Kan jobbe i hele Norge|Boolsk|boolean|KanJobbeHvorSomHelst||Ekstern
|0194881f-9442-707b-a6ee-e96c06877bda|Det er godkjent at bruker kun søker arbeid lokalt|Boolsk|boolean|||Utgangspunkt
|0194881f-9442-707b-a6ee-e96c06877bdb|Oppfyller kravet til mobilitet|Boolsk|boolean|||Resultat
|0194881f-9442-707b-a6ee-e96c06877bdc|Kan ta alle typer arbeid|Boolsk|boolean|HelseTilAlleTyperJobb||Ekstern
|0194881f-9442-707b-a6ee-e96c06877bdd|Oppfyller kravet til å være arbeidsfør|Boolsk|boolean|||Resultat
|0194881f-9442-707b-a6ee-e96c06877bde|Villig til å bytte yrke|Boolsk|boolean|VilligTilÅBytteYrke||Ekstern
|0194881f-9442-707b-a6ee-e96c06877bdf|Oppfyller kravet til å ta ethvert arbeid|Boolsk|boolean|||Resultat
|0194881f-9442-707b-a6ee-e96c06877be2|Reell arbeidssøker|Boolsk|boolean|||Resultat
|0194929e-2036-7ac1-ada3-5cbe05a83f08|Har helsemessige begrensninger og kan ikke ta alle typer arbeid|Boolsk|boolean|||Utgangspunkt
### § 4-5. Reelle arbeidssøkere - registrert som arbeidssøker
*Type:* Vilkår
#### Avhenger på data fra
- [§ 3-1. Søknadstidspunkt](#-3-1-søknadstidspunkt)
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|0194881f-9442-707b-a6ee-e96c06877be0|Registrert som arbeidssøker|Boolsk|boolean|RegistrertSomArbeidssøker||Ekstern
|0194881f-9442-707b-a6ee-e96c06877be1|Oppfyller kravet til å være registrert som arbeidssøker|Boolsk|boolean|||Resultat
|019ffffa-05bf-7428-ba34-ef848dab0f39|Ønsker å være registrert som arbeidssøker|Boolsk|boolean|||Utgangspunkt
### § 4-6. Etablering
*Type:* Vilkår
#### Avhenger på data fra
- [§ 0-0. Rettighetstype](#-0-0-rettighetstype)
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|01a0c30c-4859-703a-9c5a-830136f9aa24|Ny virksomhet|Boolsk|boolean|||Utgangspunkt
|01a0c30f-60d5-778a-a749-ff5f5f55f98d|Antas å føre til selvforsørgelse|Boolsk|boolean|||Utgangspunkt
|01a0c30f-87de-7359-b642-e009a91bbda8|Godkjent næringsfaglig vurdering|Boolsk|boolean|||Utgangspunkt
|01a0c30f-af05-736e-8d44-bd525b24bf4a|Ikke selvforskyldt arbeidsledig|Boolsk|boolean|||Utgangspunkt
|01a0c310-b597-75be-acb6-e91c77024a33|Siste dato for dagpenger under etablering|Dato|LocalDate|||Utgangspunkt
|01a0d282-3d10-772b-83fa-7ce6660e7d8b|Oppfyller vilkårene til etablering av egen virksomhet|Boolsk|boolean|||Resultat
|01a0fb7e-5dd3-746d-a9eb-1c81f98cf545|Over 50 prosent eierandel i virksomheten|Boolsk|boolean|||Utgangspunkt
### § 4-6. Dagpenger under utdanning, opplæring, etablering av egen virksomhet m.v
*Type:* Vilkår
#### Avklaringer
- MeldekortMedUtdanning - [Meldekort med utdanning eller tiltak](./avklaringer.approved.md#meldekort-med-utdanning-eller-tiltak)
#### Avhenger på data fra
- [§ 3-1. Søknadstidspunkt](#-3-1-søknadstidspunkt)
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|0194881f-9445-734c-a7ee-045edf29b522|Brukeren er under utdanning eller opplæring|Boolsk|boolean|TarUtdanningEllerOpplæring||Ekstern
|0194881f-9445-734c-a7ee-045edf29b523|Godkjent unntak for utdanning eller opplæring?|Boolsk|boolean|||Intern
|0194881f-9445-734c-a7ee-045edf29b524|Har svart ja på spørsmål om utdanning eller opplæring|Boolsk|boolean|||Intern
|0194881f-9445-734c-a7ee-045edf29b525|Har svart nei på spørsmål om utdanning eller opplæring|Boolsk|boolean|||Intern
|0194881f-9445-734c-a7ee-045edf29b526|Oppfyller kravet på unntak for utdanning eller opplæring|Boolsk|boolean|||Intern
|0194881f-9445-734c-a7ee-045edf29b527|Deltar i arbeidsmarkedstiltak|Boolsk|boolean|||Utgangspunkt
|0194881f-9445-734c-a7ee-045edf29b528|Deltar i opplæring for innvandrere|Boolsk|boolean|||Utgangspunkt
|0194881f-9445-734c-a7ee-045edf29b529|Deltar i grunnskoleopplæring, videregående opplæring og opplæring i grunnleggende ferdigheter|Boolsk|boolean|||Utgangspunkt
|0194881f-9445-734c-a7ee-045edf29b52a|Deltar i høyere yrkesfaglig utdanning|Boolsk|boolean|||Utgangspunkt
|0194881f-9445-734c-a7ee-045edf29b52b|Deltar i høyere utdanning|Boolsk|boolean|||Utgangspunkt
|0194881f-9445-734c-a7ee-045edf29b52c|Deltar på kurs mv|Boolsk|boolean|||Utgangspunkt
|0194881f-9445-734c-a7ee-045edf29b52d|Oppfyller krav til utdanning eller opplæring|Boolsk|boolean|||Resultat
### § 4-7. Dagpenger til permitterte
*Type:* Vilkår
#### Avklaringer
- HarOppgittPermittering - [Permittering](./avklaringer.approved.md#permittering)
#### Avhenger på data fra
- [§ 0-0. Rettighetstype](#-0-0-rettighetstype)
- [§ 4-7. Dagpenger til permitterte](#-4-7-dagpenger-til-permitterte)
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|0194d105-bd54-7b2b-9dc6-6e6664951894|Årsaken til permitteringen er godkjent|Boolsk|boolean|||Utgangspunkt
|0194d111-db2f-7395-bcfb-959f245fd2a6|Oppfyller kravet til permittering|Boolsk|boolean|||Resultat
|0194d119-90b7-7416-a8b0-9e9cf3587d48|Permitteringen er midlertidig driftsinnskrenkning eller driftsstans|Boolsk|boolean|||Utgangspunkt
|01a02331-3f5b-7751-82f0-0fc520cc8983|Dato permitteringen løper fra|Dato|LocalDate|||Resultat
### § 4-7. Dagpenger til permitterte
*Type:* Fastsettelse
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|0195042d-918e-7fae-8fb7-7f38eed42710|Lovfestet fritaksperiode under permittering|Heltall|int|| Uker|Resultat
|01a01e28-0ad3-77e4-aaf5-e23392821cfb|Dager med fritaksperiode under permittering|Heltall|int|| Dager|Resultat
|01a01e28-4bc6-7132-a846-a5666f92427c|Antall fritaksperiodedager som er forbrukt|Heltall|int|| Dager|Utgangspunkt
|01a01e28-a90b-7109-beae-b69d61cea3c0|Antall fritaksperiodedager som gjenstår|Heltall|int|| Dager|Utgangspunkt
|01a01e28-e230-7661-98cd-8ece26fa6224|Siste forbruksdato av fritaksperiode|Dato|LocalDate|||Utgangspunkt
|01a01e29-0db9-76a0-8621-5df3a7fb06ef|Siste antall fritaksperiodedager som gjenstår|Heltall|int|| Dager|Utgangspunkt
|01a01e47-4bf4-739e-950c-5ac51d4fb6e3|Arbeidsdag hvor bruker har vært permittert|Boolsk|boolean|||Resultat
|01a02334-b6e7-7565-878c-2b1e1e99e286|Antall dager som skal regnes som en uke ved permittering|Heltall|int|| Dager|Resultat
|01a03e0b-1dfa-7832-8ec7-a82c549895b4|Innenfor fritaksperioden for tap av arbeidsinntekt|Boolsk|boolean|||Resultat
|01a25505-b989-7591-9fe2-785cf13b8c07|Beregningsperiode for dagpenger under permittering hos samme arbeidsgiver|Heltall|int|| Måneder|Resultat
|01a25505-b989-759e-9edb-831c742f7133|Arbeidsgiverperiode I: arbeidsdager med lønnsplikt etter permitteringslønnsloven § 3|Heltall|int|| Dager|Resultat
### § 6-7. Permittering i fiskeforedlingsindustrien, sjømatindustrien og fiskeoljeindustrien
*Type:* Vilkår
#### Avklaringer
- HarOppgittPermitteringFiskeindustri - [Permittering fiskeindustri](./avklaringer.approved.md#permittering-fiskeindustri)
#### Avhenger på data fra
- [§ 0-0. Rettighetstype](#-0-0-rettighetstype)
- [§ 3-1. Søknadstidspunkt](#-3-1-søknadstidspunkt)
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|019522b0-c722-76d4-8d7f-78f556c51f72|Oppfyller kravet til permittering i fiskeindustrien|Boolsk|boolean|||Resultat
|019522b8-0f1b-7536-8691-fd824bca86de|Årsaken til permitteringen fra fiskeindustrien er godkjent|Boolsk|boolean|||Utgangspunkt
|019522b8-494f-7012-898c-d202e3b90061|Permitteringen fra fiskeindustrien er midlertidig driftsinnskrenkning eller driftsstans|Boolsk|boolean|||Utgangspunkt
|019522d2-9bb1-7960-b1e2-a959566e2428|Krav til prosentvis tap av arbeidstid ved permittering fra fiskeindustrien|Desimaltall|double|| Prosent|Intern
### § 6-7. Permittering i fiskeforedlingsindustrien, sjømatindustrien og fiskeoljeindustrien
*Type:* Fastsettelse
#### Avhenger på data fra
- [§ 3-1. Søknadstidspunkt](#-3-1-søknadstidspunkt)
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|0195235a-599b-7b27-97a8-bc6142066a87|Periode som gis ved permittering fra fiskeindustrien|Heltall|int|| Uker|Resultat
### § 21-7. Uriktige opplysninger m.m. - følger for ytelser fra trygden
*Type:* Vilkår
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|019bc5f8-5c56-7f36-bff1-b10c8165764d|Mot bedre vitende har gitt uriktige opplysninger|Boolsk|boolean|||Utgangspunkt
|019bc5f8-8af4-73c7-8b15-6feecd7810d2|Holder tilbake opplysninger som er viktige for rettigheter eller plikter etter denne loven|Boolsk|boolean|||Utgangspunkt
|019bc5f8-c377-740f-9df6-3c743b5144b1|Uten rimelig grunn unnlater å etterkomme pålegg som er gitt med hjemmel i denne loven|Boolsk|boolean|||Utgangspunkt
|019bc5f8-fdf3-7240-afaf-52c0486eddc5|Har gitt fullstendige og riktige opplysninger|Boolsk|boolean|||Resultat
### § 4-8. Meldeplikt og møteplikt
*Type:* Vilkår
#### Avhenger på data fra
- [§ 3-1. Søknadstidspunkt](#-3-1-søknadstidspunkt)
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|019d870c-6847-71fa-89d2-81a53d19cfcf|Oppfyller meldeplikt|Boolsk|boolean|||Resultat
### § 4-9. Egenandel
*Type:* Fastsettelse
#### Avhenger på data fra
- [§ 0-0. Rettighetstype](#-0-0-rettighetstype)
- [§ 3-1. Søknadstidspunkt](#-3-1-søknadstidspunkt)
- [§ 4-12. Dagpengenes størrelse](#-4-12-dagpengenes-størrelse)
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|0194881f-943f-78d9-b874-00a4944c54ef|Egenandel|Penger|Beløp|||Resultat
|0194881f-943f-78d9-b874-00a4944c54f0|Antall dagsats for egenandel|Desimaltall|double|| Dager|Intern
|019523aa-7941-7dd2-8c43-0644d7b43f57|Tre ganger dagsats|Penger|Beløp|||Intern
|019523aa-980d-7805-b6ed-d701e7827998|Ingen egenandel|Penger|Beløp|||Utgangspunkt
### § 4-10. Sanksjonsperiode ved selvforskyldt arbeidsløshet
*Type:* Fastsettelse
#### Avklaringer
- OppgirSelvforskyldtArbeidsløshet - [Bruker oppgir selvforskyldt arbeidsløshet](./avklaringer.approved.md#bruker-oppgir-selvforskyldt-arbeidsløshet)
#### Avhenger på data fra
- [§ 3-1. Søknadstidspunkt](#-3-1-søknadstidspunkt)
- [§ 4-15. Antall stønadsuker (stønadsperiode)](#-4-15-antall-stønadsuker-(stønadsperiode))
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|f13a07fe-0e18-4a3c-bd93-1e4d03d4fee9|Ingen dager med sanksjon|Heltall|int|| Dager|Utgangspunkt
|019e82fc-04e7-7f8d-bd52-6a7041ebb15f|Er ilagt sanksjonsperiode ved selvforskyldt arbeidsløshet|Boolsk|boolean|||Utgangspunkt
|019e82fc-bdd6-77d8-a2bc-4bd7f1d46b25|Antall dager med sanksjon|Heltall|int|| Dager|Resultat
|019e82fd-f97c-7395-be5c-7de504871871|Antall uker med sanksjon|Heltall|int|| Uker|Utgangspunkt
|019f26ec-f7e4-791a-af42-6cb632466cfa|Bruker oppgir selvforskyldt arbeidsløshet|Boolsk|boolean|Sanksjon||Ekstern
|136aeb82-2081-4dde-b443-77bd253f9c0e|Beregnet antall dager med sanksjon|Heltall|int|| Dager|Intern
### § 4-11. Dagpengegrunnlag
*Type:* Fastsettelse
#### Avklaringer
- NyttGrunnbeløpForGrunnlag - [Grunnbeløpet for dagpengegrunnlag](./avklaringer.approved.md#grunnbeløpet-for-dagpengegrunnlag)
#### Avhenger på data fra
- [§ 0-0. Rettighetstype](#-0-0-rettighetstype)
- [§ 3-1. Søknadstidspunkt](#-3-1-søknadstidspunkt)
- [§ 1-2. Frist for levering av opplysninger](#-1-2-frist-for-levering-av-opplysninger)
- [§ 4-19. Dagpenger etter avtjent verneplikt](#-4-19-dagpenger-etter-avtjent-verneplikt)
- [§ 4-19. Verneplikt (fastsetting)](#-4-19-verneplikt-(fastsetting))
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|0194881f-940f-7af9-9387-052e028b29ec|Oppjustert inntekt|InntektDataType|Inntekt|||Intern
|0194881f-940f-7af9-9387-052e028b29ed|Tellende inntekt|InntektDataType|Inntekt|||Intern
|0194881f-940f-7af9-9387-052e028b29ee|Grunnbeløp for grunnlag|Penger|Beløp|||Resultat
|0194881f-9410-7481-b263-4606fdd10ca7|Faktor for maksimalt mulig grunnlag|Desimaltall|double|||Intern
|0194881f-9410-7481-b263-4606fdd10ca8|6 ganger grunnbeløp|Penger|Beløp|| G|Intern
|0194881f-9410-7481-b263-4606fdd10ca9|Antall år i 36 måneder|Desimaltall|double|| År|Utgangspunkt
|0194881f-9410-7481-b263-4606fdd10caa|Inntekt etter avkortning og oppjustering siste 12 måneder|Penger|Beløp|||Intern
|0194881f-9410-7481-b263-4606fdd10cab|Inntekt siste 36 måneder|Penger|Beløp|||Intern
|0194881f-9410-7481-b263-4606fdd10cac|Gjennomsnittlig inntekt etter avkortning og oppjustering siste 36 måneder|Penger|Beløp|||Intern
|0194881f-9410-7481-b263-4606fdd10cad|Utbetalt inntekt periode 1|Penger|Beløp|||Resultat
|0194881f-9410-7481-b263-4606fdd10cae|Utbetalt inntekt periode 2|Penger|Beløp|||Resultat
|0194881f-9410-7481-b263-4606fdd10caf|Utbetalt inntekt periode 3|Penger|Beløp|||Resultat
|0194881f-9410-7481-b263-4606fdd10cb0|Inntektperiode 1|Penger|Beløp|||Intern
|0194881f-9410-7481-b263-4606fdd10cb1|Inntektperiode 2|Penger|Beløp|||Intern
|0194881f-9410-7481-b263-4606fdd10cb2|Inntektperiode 3|Penger|Beløp|||Intern
|0194881f-9410-7481-b263-4606fdd10cb3|Avkortet inntektperiode 1|Penger|Beløp|||Intern
|0194881f-9410-7481-b263-4606fdd10cb4|Avkortet inntektperiode 2|Penger|Beløp|||Intern
|0194881f-9410-7481-b263-4606fdd10cb5|Avkortet inntektperiode 3|Penger|Beløp|||Intern
|0194881f-9410-7481-b263-4606fdd10cb6|Har avkortet grunnlaget i periode 1|Boolsk|boolean|||Intern
|0194881f-9410-7481-b263-4606fdd10cb7|Har avkortet grunnlaget i periode 2|Boolsk|boolean|||Intern
|0194881f-9410-7481-b263-4606fdd10cb8|Har avkortet grunnlaget i periode 3|Boolsk|boolean|||Intern
|0194881f-9410-7481-b263-4606fdd10cb9|Har avkortet grunnlag|Boolsk|boolean|||Resultat
|0194881f-9410-7481-b263-4606fdd10cba|Brukt beregningsregel|Tekst|String|||Resultat
|0194881f-9410-7481-b263-4606fdd10cbb|Uavrundet grunnlag|Penger|Beløp|||Intern
|0194881f-9410-7481-b263-4606fdd10cbc|Grunnlag ved ordinære dagpenger|Penger|Beløp|||Intern
|0194881f-9410-7481-b263-4606fdd10cbd|Dagpengegrunnlag|Penger|Beløp|||Resultat
|0194881f-9410-7481-b263-4606fdd10cbe|Uavkortet grunnlag siste 12 mnd|Penger|Beløp|||Intern
|0194881f-9410-7481-b263-4606fdd10cbf|Uavkortet grunnlag siste 36 mnd|Penger|Beløp|||Intern
|0194881f-9421-766c-9dc6-41fe6c9a1e03|Grunnlag for verneplikt hvis kravet er oppfylt|Penger|Beløp|||Intern
|0194881f-9421-766c-9dc6-41fe6c9a1e05|Grunnlaget for verneplikt er høyere enn dagpengegrunnlaget|Boolsk|boolean|||Resultat
|01a23611-2b5e-7c40-9d1e-6a3f8b0c47e2|Grunnlag fra valgt kilde|Penger|Beløp|||Intern
### § 4-12. Dagpengenes størrelse
*Type:* Fastsettelse
#### Avklaringer
- BarnMåGodkjennes - [Barnetillegg](./avklaringer.approved.md#barnetillegg)
#### Avhenger på data fra
- [§ 3-1. Søknadstidspunkt](#-3-1-søknadstidspunkt)
- [§ 4-11. Dagpengegrunnlag](#-4-11-dagpengegrunnlag)
- [§ 4-26. Samordning med ytelser utenfor folketrygden](#-4-26-samordning-med-ytelser-utenfor-folketrygden)
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|0194881f-9428-74d5-b160-f63a4c61a23b|Barn fra register/søknad/saksbehandler|BarnDatatype|BarnListe|BarnetilleggV2||Ekstern
|0194881f-9428-74d5-b160-f63a4c61a23c|Antall barn som gir rett til barnetillegg|Heltall|int|||Intern
|0194881f-9428-74d5-b160-f63a4c61a23d|Barnetilleggets størrelse i kroner per dag for hvert barn|Penger|Beløp|||Intern
|0194881f-9428-74d5-b160-f63a4c61a23e|Faktor for utregning av dagsats etter dagpengegrunnlaget|Desimaltall|double|| G|Intern
|0194881f-9428-74d5-b160-f63a4c61a23f|Dagsats uten barnetillegg før samordning|Penger|Beløp|||Intern
|0194881f-9428-74d5-b160-f63a4c61a240|Avrundet ukessats med barnetillegg før samordning|Penger|Beløp|||Resultat
|0194881f-9428-74d5-b160-f63a4c61a241|Avrundet dagsats uten barnetillegg før samordning|Penger|Beløp|||Intern
|0194881f-9428-74d5-b160-f63a4c61a242|Andel av dagsats med barnetillegg som overstiger maks andel av dagpengegrunnlaget|Penger|Beløp|||Intern
|0194881f-9428-74d5-b160-f63a4c61a243|Andel av dagsats uten barnetillegg avkortet til maks andel av dagpengegrunnlaget|Penger|Beløp|||Intern
|0194881f-9428-74d5-b160-f63a4c61a244|Sum av barnetillegg|Penger|Beløp|||Intern
|0194881f-9428-74d5-b160-f63a4c61a245|Dagsats med barnetillegg før samordning|Penger|Beløp|||Intern
|0194881f-9428-74d5-b160-f63a4c61a246|90% av grunnlag for dagpenger|Desimaltall|double|||Intern
|0194881f-9428-74d5-b160-f63a4c61a247|Antall arbeidsdager per år|Heltall|int|| Dager|Intern
|0194881f-9428-74d5-b160-f63a4c61a248|Maksimalt mulig grunnlag avgrenset til 90% av dagpengegrunnlaget|Penger|Beløp|||Intern
|0194881f-9428-74d5-b160-f63a4c61a249|Antall arbeidsdager per uke|Heltall|int|| Dager|Intern
|0194881f-9428-74d5-b160-f63a4c61a24a|Maksimal mulig dagsats avgrenset til 90% av dagpengegrunnlaget|Penger|Beløp|||Intern
|0194881f-9428-74d5-b160-f63a4c61a24b|Avrundet maksimal mulig dagsats avgrenset til 90% av dagpengegrunnlaget|Penger|Beløp|||Intern
|0194881f-9428-74d5-b160-f63a4c61a24c|Har barnetillegg|Boolsk|boolean|||Intern
|0194881f-9428-74d5-b160-f63a4c61a24d|Samordnet dagsats med barnetillegg|Penger|Beløp|||Intern
|0194881f-9428-74d5-b160-f63a4c61a24e|Ukessats med barnetillegg etter samordning|Penger|Beløp|||Resultat
|0194881f-9428-74d5-b160-f63a4c61a24f|Dagsats med barnetillegg etter samordning og 90 % regel|Penger|Beløp|||Intern
|0194881f-9428-74d5-b160-f63a4c61a250|Har samordnet|Boolsk|boolean|||Resultat
|019e2085-a97a-776b-ba2c-4bca8e01a166|Barn som gir tillegg|BarnDatatype|BarnListe|||Resultat
### § 22-13. Frister for framsetting av krav, virkningstidspunkt og etterbetaling
*Type:* Vilkår
#### Avhenger på data fra
- [§ 3-1. Søknadstidspunkt](#-3-1-søknadstidspunkt)
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|019c091e-e7aa-7e15-b339-b6276276ebf2|Har satt frem skriftlig søknad|Boolsk|boolean|||Utgangspunkt
|019c0920-8b11-729a-866d-9f271f03ef2e|Ønsker dagpenger ved framsatt søknad|Boolsk|boolean|||Utgangspunkt
|019c092a-7759-700a-9f7d-f4415b91e8db|Oppfyller kravet til framsatt søknad|Boolsk|boolean|||Resultat
### § 4-15. Antall stønadsuker (stønadsperiode)
*Type:* Fastsettelse
#### Avhenger på data fra
- [§ 3-1. Søknadstidspunkt](#-3-1-søknadstidspunkt)
- [§ 4-4. Krav til minsteinntekt](#-4-4-krav-til-minsteinntekt)
- [§ 4-11. Dagpengegrunnlag](#-4-11-dagpengegrunnlag)
- [§ 4-19. Dagpenger etter avtjent verneplikt](#-4-19-dagpenger-etter-avtjent-verneplikt)
- [§ 4-19. Verneplikt (fastsetting)](#-4-19-verneplikt-(fastsetting))
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|0194881f-943d-77a7-969c-147999f15449|Antall dager som skal regnes med i hver uke|Heltall|int|| Dager|Intern
|0194881f-943d-77a7-969c-147999f1544a|Kort dagpengeperiode|Heltall|int|| Uker|Intern
|0194881f-943d-77a7-969c-147999f1544b|Lang dagpengeperiode|Heltall|int|| Uker|Intern
|0194881f-943d-77a7-969c-147999f1544c|Terskel for 12 måneder|Penger|Beløp|||Intern
|0194881f-943d-77a7-969c-147999f1544d|Terskel for 36 måneder|Penger|Beløp|||Intern
|0194881f-943d-77a7-969c-147999f1544f|Terskelfaktor for 12 måneder|Desimaltall|double|| G|Intern
|0194881f-943d-77a7-969c-147999f15450|Terskelfaktor for 36 måneder|Desimaltall|double|| G|Intern
|0194881f-943d-77a7-969c-147999f15451|Snittinntekt siste 36 måneder|Penger|Beløp|||Intern
|0194881f-943d-77a7-969c-147999f15452|Stønadsuker ved siste 12 måneder|Heltall|int|| Uker|Intern
|0194881f-943d-77a7-969c-147999f15453|Stønadsuker ved siste 36 måneder|Heltall|int|| Uker|Intern
|0194881f-943d-77a7-969c-147999f15454|Over terskel for 12 måneder|Boolsk|boolean|||Intern
|0194881f-943d-77a7-969c-147999f15455|Over terskel for 36 måneder|Boolsk|boolean|||Intern
|0194881f-943d-77a7-969c-147999f15456|Antall stønadsuker|Heltall|int|| Uker|Intern
|0194881f-943d-77a7-969c-147999f15457|Antall stønadsdager|Heltall|int|| Dager|Resultat
|0194881f-943d-77a7-969c-147999f15458|Stønadsuker når kravet til minste arbeidsinntekt ikke er oppfylt|Heltall|int|| Uker|Intern
|0194881f-943d-77a7-969c-147999f15459|Antall stønadsuker (stønadsperiode)|Heltall|int|| Uker|Resultat
|01a235df-a3f9-7d34-be3a-592f1e3d142c|Stønadsuker basert på minsteinntekt|Heltall|int|| Uker|Resultat
### § 4-15. Antall stønadsuker (stønadsperiode)
*Type:* Vilkår
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|01a19ba4-7872-7338-8663-f88d45b351bf|Har gjenstående periode av dagpenger|Boolsk|boolean|||Resultat
### § 4-16. Gjenopptak av løpende stønadsperiode
*Type:* Vilkår
#### Avklaringer
- GjenopptakEtter12Uker - [Avbruddsperioden er 12 uker eller mer](./avklaringer.approved.md#avbruddsperioden-er-12-uker-eller-mer)
#### Avhenger på data fra
- [§ 0-0. Meldekortberegning](#-0-0-meldekortberegning)
- [§ 3-1. Søknadstidspunkt](#-3-1-søknadstidspunkt)
- [§ 4-11. Dagpengegrunnlag](#-4-11-dagpengegrunnlag)
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|019a2fda-4ad6-7711-89ec-38dec1b86293|Oppfyller kravet for gjenopptak av stønadsperiode|Boolsk|boolean|||Resultat
|019a2feb-305b-77f0-bfa9-7facc0c5480c|Siste dag med forbruk|Dato|LocalDate|||Intern
|019a2ff0-1674-716f-91dd-a454cbff8b19|Kravet til antall uker før gjenopptak|Heltall|int|| Uker|Utgangspunkt
|019a3001-3cfe-7eae-857b-355c070ce2ec|Siste mulige dato for gjenopptak|Dato|LocalDate|||Intern
|019ce147-cbd3-78a9-8dba-0cc7d10df505|Avbruddet har vart i 12 uker eller mer|Boolsk|boolean|||Resultat
|019cf5e9-6e7e-7988-9ae5-b91341d5cef0|Antall uker med arbeid for nytt grunnlag|Heltall|int|| Uker|Resultat
|019d0059-0e34-76a7-ab91-42925a1d03a3|Antall gjenstående dager for å kunne gjenoppta|Heltall|int|| Dager|Utgangspunkt
|019d0059-315e-71a0-a538-71e74a281a30|Har startet forbruk av stønadsperiode|Boolsk|boolean|||Intern
|019d0059-6cde-7184-8383-736d18e3f9f7|Har periode igjen å gjenoppta|Boolsk|boolean|||Intern
|019d0059-a863-7074-ac2d-5a7086a45e8d|Har søkt innen fristen for gjenopptak|Boolsk|boolean|||Intern
|019d0062-e45b-70e3-92ec-dd29b5d6c9fb|Første virkedag i avbruddsperiode|Dato|LocalDate|||Intern
|019e1a2b-7c3d-7e4f-8a5b-6c7d8e9f0a1b|Tidligste dato for opphold på 12 uker eller mer|Dato|LocalDate|||Intern
|019e1a2c-1d4e-7f50-9b6c-7d8e9f0a1b2c|Nytt dagpengegrunnlag er høyere enn forrige grunnlag|Boolsk|boolean|||Intern
|019e1a2c-2e5f-7061-8c7d-8e9f0a1b2c3d|Har fått nytt grunnlag etter opphold|Boolsk|boolean|||Resultat
|019e2b3c-4a5b-7c6d-8e7f-9a0b1c2d3e4f|Avbruddet skyldes arbeid|Boolsk|boolean|||Resultat
|019e2b3c-5b6c-7d7e-9f80-0b1c2d3e4f50|Skal grunnlaget beregnes på nytt etter avbrudd|Boolsk|boolean|||Resultat
### § 4-19. Dagpenger etter avtjent verneplikt
*Type:* Vilkår
#### Avklaringer
- Verneplikt - [Verneplikt](./avklaringer.approved.md#verneplikt)
#### Avhenger på data fra
- [§ 3-1. Søknadstidspunkt](#-3-1-søknadstidspunkt)
- [§ 4-11. Dagpengegrunnlag](#-4-11-dagpengegrunnlag)
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|01948d3c-4bea-7802-9d18-5342a5e2be99|Bruker har oppgitt verneplikt i søknaden|Boolsk|boolean|Verneplikt||Ekstern
|01948d43-e218-76f1-b29b-7e604241d98a|Oppfyller kravet til verneplikt|Boolsk|boolean|||Resultat
|01a23604-6d0c-7a2d-8f35-9c1b7e4a52d1|Bruker har valgt vernepliktsregler fremfor ordinære dagpengeregler|Boolsk|boolean|||Intern
### § 4-19. Verneplikt (fastsetting)
*Type:* Fastsettelse
#### Avhenger på data fra
- [§ 3-1. Søknadstidspunkt](#-3-1-søknadstidspunkt)
- [§ 4-11. Dagpengegrunnlag](#-4-11-dagpengegrunnlag)
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|0194881f-9421-766c-9dc6-41fe6c9a1dff|Antall G som gis som grunnlag ved verneplikt|Desimaltall|double|| G|Intern
|0194881f-9421-766c-9dc6-41fe6c9a1e00|Grunnlag som gis ved verneplikt|Penger|Beløp|||Resultat
|0194881f-9421-766c-9dc6-41fe6c9a1e01|Periode som gis ved verneplikt|Heltall|int|| Uker|Resultat
|0194881f-9421-766c-9dc6-41fe6c9a1e02|Fastsatt vanlig arbeidstid for verneplikt|Desimaltall|double|| Timer|Resultat
### § 4-20. Tidsbegrenset bortfall av dagpenger
*Type:* Fastsettelse
#### Avhenger på data fra
- [§ 4-15. Antall stønadsuker (stønadsperiode)](#-4-15-antall-stønadsuker-(stønadsperiode))
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|956a3057-d81c-42b0-bc49-156098556d7e|Ingen dager med tidsbegrenset bortfall|Heltall|int|| Dager|Utgangspunkt
|019df7d6-5156-7785-a6fd-54f5af1244be|Antall dager med tidsbegrenset bortfall|Heltall|int|| Dager|Resultat
|019df9b1-7052-72e9-9232-547f7cb6ba60|Er ilagt tidsbegrenset bortfall av dagpenger|Boolsk|boolean|||Utgangspunkt
|019e8300-20f7-7cba-b8dc-7bebfd86dcf3|Antall uker med tidsbegrenset bortfall|Heltall|int|| Uker|Utgangspunkt
|022adcbd-aae7-482d-9259-1799cb1f9fbe|Beregnet antall dager med tidsbegrenset bortfall|Heltall|int|| Dager|Intern
### § 4-22. Bortfall ved streik og lock-out
*Type:* Vilkår
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|0194881f-91df-746a-a8ac-4a6b2b30685d|Brukeren deltar i streik eller er omfattet av lock-out|Boolsk|boolean|||Utgangspunkt
|0194881f-91df-746a-a8ac-4a6b2b30685e|Brukeren er ledig ved samme bedrift eller arbeidsplass, og blir påvirket av utfallet|Boolsk|boolean|||Utgangspunkt
|0194881f-91df-746a-a8ac-4a6b2b30685f|Brukeren er ikke påvirket av streik eller lock-out|Boolsk|boolean|||Resultat
### § 4-23. Bortfall på grunn av alder
*Type:* Vilkår
#### Avhenger på data fra
- [§ 3-1. Søknadstidspunkt](#-3-1-søknadstidspunkt)
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|0194881f-940b-76ff-acf5-ba7bcb367233|Fødselsdato|Dato|LocalDate|Fødselsdato||Ekstern
|0194881f-940b-76ff-acf5-ba7bcb367234|Aldersgrense|Heltall|int|| År|Utgangspunkt
|0194881f-940b-76ff-acf5-ba7bcb367235|Dato søker når maks alder|Dato|LocalDate|||Intern
|0194881f-940b-76ff-acf5-ba7bcb367236|Siste mulige dag bruker kan oppfylle alderskrav|Dato|LocalDate|||Intern
|0194881f-940b-76ff-acf5-ba7bcb367237|Oppfyller kravet til alder|Boolsk|boolean|||Resultat
### § 4-24. Medlem som har fulle ytelser etter folketrygdloven eller avtalefestet pensjon
*Type:* Vilkår
#### Avklaringer
- FulleYtelser - [Andre fulle ytelser etter folketrygdloven](./avklaringer.approved.md#andre-fulle-ytelser-etter-folketrygdloven)
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|0194881f-943f-78d9-b874-00a4944c54f1|Oppfyller vilkåret om å ikke motta andre fulle ytelser|Boolsk|boolean|||Resultat
### § 4-25. Samordning med reduserte ytelser fra folketrygden, eller redusert avtalefestet pensjon
*Type:* Fastsettelse
#### Avklaringer
- Samordning - [Samordning](./avklaringer.approved.md#samordning)
#### Avhenger på data fra
- [§ 3-1. Søknadstidspunkt](#-3-1-søknadstidspunkt)
- [§ 4-3. Tap av arbeidsinntekt og arbeidstid](#-4-3-tap-av-arbeidsinntekt-og-arbeidstid)
- [§ 4-12. Dagpengenes størrelse](#-4-12-dagpengenes-størrelse)
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|0194881f-9433-70e9-a85b-c246150c45cd|Sykepenger etter lovens kapittel 8|Boolsk|boolean|Sykepenger||Ekstern
|0194881f-9433-70e9-a85b-c246150c45ce|Pleiepenger etter lovens kapittel 9|Boolsk|boolean|Pleiepenger||Ekstern
|0194881f-9433-70e9-a85b-c246150c45cf|Omsorgspenger etter lovens kapittel 9|Boolsk|boolean|Omsorgspenger||Ekstern
|0194881f-9433-70e9-a85b-c246150c45d0|Opplæringspenger etter lovens kapittel 9|Boolsk|boolean|Opplæringspenger||Ekstern
|0194881f-9433-70e9-a85b-c246150c45d1|Uføretrygd etter lovens kapittel 12|Boolsk|boolean|Uføre||Ekstern
|0194881f-9433-70e9-a85b-c246150c45d2|Foreldrepenger etter lovens kapittel 14|Boolsk|boolean|Foreldrepenger||Ekstern
|0194881f-9433-70e9-a85b-c246150c45d3|Svangerskapspenger etter lovens kapittel 14|Boolsk|boolean|Svangerskapspenger||Ekstern
|0194881f-9433-70e9-a85b-c246150c45d4|Sykepenger dagsats|Penger|Beløp|||Utgangspunkt
|0194881f-9433-70e9-a85b-c246150c45d5|Pleiepenger dagsats|Penger|Beløp|||Utgangspunkt
|0194881f-9433-70e9-a85b-c246150c45d6|Omsorgspenger dagsats|Penger|Beløp|||Utgangspunkt
|0194881f-9433-70e9-a85b-c246150c45d7|Opplæringspenger dagsats|Penger|Beløp|||Utgangspunkt
|0194881f-9433-70e9-a85b-c246150c45d8|Uføre dagsats|Penger|Beløp|||Utgangspunkt
|0194881f-9433-70e9-a85b-c246150c45d9|Foreldrepenger dagsats|Penger|Beløp|||Utgangspunkt
|0194881f-9433-70e9-a85b-c246150c45da|Svangerskapspenger dagsats|Penger|Beløp|||Utgangspunkt
|0194881f-9434-79e8-a64d-1a23cc5d86e9|Sum andre ytelser|Penger|Beløp|||Intern
|0194881f-9434-79e8-a64d-1a23cc5d86ea|Medlem har reduserte ytelser fra folketrygden (Samordning)|Boolsk|boolean|||Resultat
|0194881f-9434-79e8-a64d-1a23cc5d86eb|Samordnet dagsats uten barnetillegg|Penger|Beløp|||Intern
|0194881f-9434-79e8-a64d-1a23cc5d86ed|Antall timer arbeidstiden skal samordnes mot|Desimaltall|double|| Timer|Utgangspunkt
|0194881f-9434-79e8-a64d-1a23cc5d86ee|Samordnet fastsatt arbeidstid|Desimaltall|double|| Timer|Intern
|0196afaf-afbd-7079-b2cf-3669ad9d86aa|Uføretrygden er gitt med virkningstidspunkt i inneværende år eller innenfor de to siste kalenderår|Boolsk|boolean|||Intern
|0196afbf-e32d-775a-ad10-f476e26dcb6f|Uførebeløp som skal samordnes|Penger|Beløp|||Intern
|0196afc0-6807-7fa3-83e4-cf7f621f3a7e|Sum hvis Uføre ikke skal samordnes|Penger|Beløp|||Utgangspunkt
### § 4-25. Samordning med reduserte ytelser fra folketrygden, eller redusert avtalefestet pensjon
*Type:* Vilkår
#### Avhenger på data fra
- [§ 4-12. Dagpengenes størrelse](#-4-12-dagpengenes-størrelse)
- [§ 4-25. Samordning med reduserte ytelser fra folketrygden, eller redusert avtalefestet pensjon](#-4-25-samordning-med-reduserte-ytelser-fra-folketrygden,-eller-redusert-avtalefestet-pensjon)
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|0194881f-9434-79e8-a64d-1a23cc5d86ec|Samordnet dagsats er større enn 0|Boolsk|boolean|||Intern
|0194881f-9434-79e8-a64d-1a23cc5d86ef|Utfall etter samordning|Boolsk|boolean|||Resultat
### § 4-26. Samordning med ytelser utenfor folketrygden
*Type:* Fastsettelse
#### Avklaringer
- YtelserUtenforFolketrygden - [Ytelser utenfor folketrygden](./avklaringer.approved.md#ytelser-utenfor-folketrygden)
#### Avhenger på data fra
- [§ 3-1. Søknadstidspunkt](#-3-1-søknadstidspunkt)
- [§ 4-11. Dagpengegrunnlag](#-4-11-dagpengegrunnlag)
- [§ 4-12. Dagpengenes størrelse](#-4-12-dagpengenes-størrelse)
- [§ 4-25. Samordning med reduserte ytelser fra folketrygden, eller redusert avtalefestet pensjon](#-4-25-samordning-med-reduserte-ytelser-fra-folketrygden,-eller-redusert-avtalefestet-pensjon)
- [§ 4-26. Samordning med ytelser utenfor folketrygden](#-4-26-samordning-med-ytelser-utenfor-folketrygden)
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|0194881f-942e-7cb0-aa59-05ea449d88e1|Mottar pensjon fra en offentlig tjenestepensjonsordning|Boolsk|boolean|||Utgangspunkt
|0194881f-942e-7cb0-aa59-05ea449d88e2|Mottar redusert uførepensjon fra offentlig pensjonsordning|Boolsk|boolean|||Utgangspunkt
|0194881f-942e-7cb0-aa59-05ea449d88e3|Mottar vartpenger|Boolsk|boolean|||Utgangspunkt
|0194881f-942e-7cb0-aa59-05ea449d88e4|Mottar ventelønn|Boolsk|boolean|||Utgangspunkt
|0194881f-942e-7cb0-aa59-05ea449d88e5|Mottar etterlønn|Boolsk|boolean|||Utgangspunkt
|0194881f-942e-7cb0-aa59-05ea449d88e6|Mottar garantilott fra Garantikassen for fiskere.|Boolsk|boolean|||Utgangspunkt
|0194881f-942e-7cb0-aa59-05ea449d88e7|Pensjon fra en offentlig tjenestepensjonsordning beløp|Penger|Beløp|||Utgangspunkt
|0194881f-942e-7cb0-aa59-05ea449d88e8|Uførepensjon fra offentlig pensjonsordning beløp|Penger|Beløp|||Utgangspunkt
|0194881f-942f-7bde-ab16-68ffd19e9a26|Vartpenger beløp|Penger|Beløp|||Utgangspunkt
|0194881f-942f-7bde-ab16-68ffd19e9a27|Ventelønn beløp|Penger|Beløp|||Utgangspunkt
|0194881f-942f-7bde-ab16-68ffd19e9a28|Etterlønn beløp|Penger|Beløp|||Utgangspunkt
|0194881f-942f-7bde-ab16-68ffd19e9a29|Garantilott fra Garantikassen for fiskere beløp|Penger|Beløp|||Utgangspunkt
|0194881f-942f-7bde-ab16-68ffd19e9a2b|Hvor mange prosent av G skal brukes som terskel ved samordning|Desimaltall|double|| Prosent|Intern
|0194881f-942f-7bde-ab16-68ffd19e9a2c|Beløp tilsvarende nedre terskel av G|Penger|Beløp|||Intern
|0194881f-942f-7bde-ab16-68ffd19e9a2d|Skal samordnes med ytelser utenfor folketrygden|Boolsk|boolean|||Resultat
|0194881f-942f-7bde-ab16-68ffd19e9a2e|Sum av ytelser utenfor folketrygden|Penger|Beløp|||Intern
|0194881f-942f-7bde-ab16-68ffd19e9a2f|Samordnet ukessats uten barnetillegg|Penger|Beløp|||Intern
|0194881f-942f-7bde-ab16-68ffd19e9a30|Minste mulige ukessats som som kan brukes|Penger|Beløp|||Intern
|0194881f-942f-7bde-ab16-68ffd19e9a31|Ukessats trukket ned for ytelser utenfor folketrygden|Penger|Beløp|||Intern
|0194881f-942f-7bde-ab16-68ffd19e9a32|Samordnet ukessats med ytelser utenfor folketrygden|Penger|Beløp|||Intern
|0194881f-942f-7bde-ab16-68ffd19e9a33|Dagsats uten barnetillegg samordnet|Penger|Beløp|||Resultat
### § 4-26. Samordning med ytelser utenfor folketrygden
*Type:* Fastsettelse
#### Avhenger på data fra
- [§ 3-1. Søknadstidspunkt](#-3-1-søknadstidspunkt)
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|0194881f-942e-7cb0-aa59-05ea449d88e0|Oppgitt andre ytelser utenfor NAV i søknaden|Boolsk|boolean|OppgittAndreYtelserUtenforNav||Resultat
### § 4-28. Utestengning
*Type:* Vilkår
#### Avklaringer
- Utestengt - [Bruker er utestengt](./avklaringer.approved.md#bruker-er-utestengt)
#### Avhenger på data fra
- [§ 3-1. Søknadstidspunkt](#-3-1-søknadstidspunkt)
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|0194881f-9447-7e36-a569-3e9f42bff9f6|Bruker er utestengt fra dagpenger|Boolsk|boolean|ErUtestengt||Ekstern
|0194881f-9447-7e36-a569-3e9f42bff9f7|Oppfyller krav til ikke utestengt|Boolsk|boolean|||Resultat
### § 6-35. Omgjøring av vedtak uten klage
*Type:* Prosess
#### Avklaringer
- HarSvartPåOmgjøringUtenKlage - [Omgjøring etter forvaltningsloven § 35](./avklaringer.approved.md#omgjøring-etter-forvaltningsloven--35)
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|019c5673-ae11-7a8a-ae77-170f6ac20944|a. Endringen ikke er til skade for noen som vedtaket retter seg mot eller direkte tilgodeser|Boolsk|boolean|||Utgangspunkt
|019c5676-5c44-73d4-bc65-aee9d9257aa1|b. underretning om vedtaket ikke er kommet fram til vedkommende og vedtaket heller ikke er offentlig kunngjort|Boolsk|boolean|||Utgangspunkt
|019c5676-7c80-7217-a232-15318ff258c5|c. vedtaket må anses ugyldig|Boolsk|boolean|||Utgangspunkt
|019c5676-a923-7e31-83b9-0e77e5a3cdcb|Et forvaltningsorgan kan omgjøre sitt eget vedtak uten at det er påklaget|Boolsk|boolean|||Resultat
### § 6-35. Skal omgjøring uten klage vurderes?
*Type:* Prosess
#### Avklaringer
- SkalOmgjøringUtenKlageVurderes - [Skal vedtaket omgjøres etter forvaltningsloven § 35?](./avklaringer.approved.md#skal-vedtaket-omgjøres-etter-forvaltningsloven--35?)
#### Opplysninger
|UUID|Beskrivelse|Logisk datatype|Datatype|Behov|Enhet|Rolle|
|---|---|---|---|---|---|---|
|019f7004-6585-7728-88b4-256210d72b93|Skal vedtaket omgjøres etter forvaltningsloven § 35?|Boolsk|boolean|||Resultat
