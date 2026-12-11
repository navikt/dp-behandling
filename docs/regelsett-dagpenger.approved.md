# Regelsett - Dagpenger

Viser hvordan regelsettene avhenger av hverandre. Pilen går fra regelsettet som påvirker til regelsettet som påvirkes,
så grunnlag (f.eks. Søknadstidspunkt) ligger til venstre og resultater til høyre.

- `data` (grå): regelsettet bruker opplysninger som et annet regelsett produserer
- `skalVurderes` (rosa): regelsettets `skalVurderes` leser opplysninger fra et annet regelsett
- `påvirkerResultat` (oransje): regelsettets `påvirkerResultat` leser opplysninger fra et annet regelsett
- `kravPåDagpenger`: lesingen skjer via `kravPåDagpenger()`, som igjen leser betingelsene til alle relevante vilkår
- Gul tykk kant: portvakt, et regelsett som minst 5 andre regelsett styres av via `skalVurderes` eller `påvirkerResultat`

Leste opplysninger i `skalVurderes`/`påvirkerResultat` er funnet ved å kjøre lambdaene mot et
opptakende opplysningssett som utforsker alle utfall av hver lesing.

## Graf

```mermaid
graph LR
  classDef Vilkår fill:#1a5fb4,stroke:#0b3d7a,color:#fff
  classDef Fastsettelse fill:#2e7d32,stroke:#1b5e20,color:#fff
  classDef Prosess fill:#b26a00,stroke:#7a4900,color:#fff
  KRAV{{"kravPåDagpenger: alle relevante vilkår"}}
  R0["Alder (Vilkår)"]:::Vilkår
  R1["Meldekortberegning (Fastsettelse)"]:::Fastsettelse
  R2["Dagpengegrunnlag (Fastsettelse)"]:::Fastsettelse
  R3["Sats og barnetillegg (Fastsettelse)"]:::Fastsettelse
  R4["Periode (Fastsettelse)"]:::Fastsettelse
  R5["Egenandel (Fastsettelse)"]:::Fastsettelse
  R6["Eksport til EØS-land (Vilkår)"]:::Vilkår
  R7["Etablering (Vilkår)"]:::Vilkår
  R8["Fulle ytelser (Vilkår)"]:::Vilkår
  R9["Gjenopptak (Vilkår)"]:::Vilkår
  R10["Periode (Vilkår)"]:::Vilkår
  R11["Krav på dagpenger (Vilkår)"]:::Vilkår
  R12["Medlemmets opplysningsplikt (Vilkår)"]:::Vilkår
  R13["Meldeplikt (Vilkår)"]:::Vilkår
  R14["Minsteinntekt (Vilkår)"]:::Vilkår
  R15["Omgjøring uten klage (Prosess)"]:::Prosess
  R16["Skal omgjøring uten klage vurderes? (Prosess)"]:::Prosess
  R17["Opphold (Vilkår)"]:::Vilkår
  R18["Opptjeningsperiode (Fastsettelse)"]:::Fastsettelse
  R19["Permittering (Vilkår)"]:::Vilkår
  R20["Permittering (fastsettelse) (Fastsettelse)"]:::Fastsettelse
  R21["Permittering fiskeindustri (Vilkår)"]:::Vilkår
  R22["Permittering fiskeindustri (Fastsettelse)"]:::Fastsettelse
  R23["Reell arbeidssøker (Vilkår)"]:::Vilkår
  R24["Registrert som arbeidssøker (Vilkår)"]:::Vilkår
  R25["Rettighetstype (Fastsettelse)"]:::Fastsettelse
  R26["Samordning utenfor folketrygden (Fastsettelse)"]:::Fastsettelse
  R27["Samordning reduserte ytelser (Fastsettelse) (Fastsettelse)"]:::Fastsettelse
  R28["Samordning reduserte ytelser (Vilkår)"]:::Vilkår
  R29["Sanksjonsperiode (Fastsettelse)"]:::Fastsettelse
  R30["Streik og lock-out (Vilkår)"]:::Vilkår
  R31["Søknad (Vilkår)"]:::Vilkår
  R32["Søknadstidspunkt (Fastsettelse)"]:::Fastsettelse
  R33["Tap av arbeidsinntekt og arbeidstid (Vilkår)"]:::Vilkår
  R34["Tidsbegrenset bortfall (Fastsettelse)"]:::Fastsettelse
  R35["Tre meldeperioder uten tilstrekkelig tap (Vilkår)"]:::Vilkår
  R36["Uriktige opplysninger og tilbakeholdelse (Vilkår)"]:::Vilkår
  R37["Utdanning (Vilkår)"]:::Vilkår
  R38["Utestengning (Vilkår)"]:::Vilkår
  R39["Fastsettelse av arbeidstid (Fastsettelse)"]:::Fastsettelse
  R40["Verneplikt (Vilkår)"]:::Vilkår
  R41["Verneplikt (fastsetting) (Fastsettelse)"]:::Fastsettelse
  style R0 stroke:#ffd43b,stroke-width:5px
  style R14 stroke:#ffd43b,stroke-width:5px
  style R25 stroke:#ffd43b,stroke-width:5px
  style R40 stroke:#ffd43b,stroke-width:5px
  R32 -->|data| R0
  R4 -->|data| R1
  R32 -->|data| R2
  R18 -->|data| R2
  R25 -->|data| R2
  R41 -->|data| R2
  R40 -->|data| R2
  KRAV -->|skalVurderes| R2
  R40 -->|påvirkerResultat| R2
  R0 -->|påvirkerResultat| R2
  R32 -->|data| R3
  R2 -->|data| R3
  R26 -->|data| R3
  KRAV -->|skalVurderes| R3
  KRAV -->|påvirkerResultat| R3
  R32 -->|data| R4
  R14 -->|data| R4
  R2 -->|data| R4
  R40 -->|data| R4
  R41 -->|data| R4
  KRAV -->|skalVurderes| R4
  R14 -->|påvirkerResultat| R4
  R40 -->|påvirkerResultat| R4
  R32 -->|data| R5
  R3 -->|data| R5
  R25 -->|data| R5
  KRAV -->|skalVurderes| R5
  KRAV -->|påvirkerResultat| R5
  R25 -->|data| R6
  R25 -->|skalVurderes| R6
  R25 -->|påvirkerResultat| R6
  R25 -->|data| R7
  R25 -->|skalVurderes| R7
  R25 -->|påvirkerResultat| R7
  R14 -->|skalVurderes| R8
  R40 -->|skalVurderes| R8
  R14 -->|påvirkerResultat| R8
  R40 -->|påvirkerResultat| R8
  R1 -->|data| R9
  R32 -->|data| R9
  R2 -->|data| R9
  R25 -->|data| R9
  R25 -->|skalVurderes| R9
  R4 -->|skalVurderes| R10
  R32 -->|data| R13
  R11 -->|skalVurderes| R13
  R18 -->|data| R14
  R32 -->|data| R14
  R0 -->|skalVurderes| R14
  R0 -->|påvirkerResultat| R14
  R40 -->|påvirkerResultat| R14
  R16 -->|skalVurderes| R15
  R32 -->|data| R17
  R14 -->|skalVurderes| R17
  R40 -->|skalVurderes| R17
  R14 -->|påvirkerResultat| R17
  R40 -->|påvirkerResultat| R17
  R32 -->|data| R18
  R0 -->|skalVurderes| R18
  R25 -->|data| R19
  R20 -->|data| R19
  R0 -->|skalVurderes| R19
  R25 -->|skalVurderes| R19
  R25 -->|påvirkerResultat| R19
  R25 -->|skalVurderes| R20
  R19 -->|påvirkerResultat| R20
  R32 -->|data| R21
  R25 -->|data| R21
  R14 -->|skalVurderes| R21
  R40 -->|skalVurderes| R21
  R25 -->|skalVurderes| R21
  R14 -->|påvirkerResultat| R21
  R40 -->|påvirkerResultat| R21
  R25 -->|påvirkerResultat| R21
  R32 -->|data| R22
  R21 -->|skalVurderes| R22
  R25 -->|skalVurderes| R22
  R21 -->|påvirkerResultat| R22
  R32 -->|data| R23
  R0 -->|skalVurderes| R23
  R25 -->|skalVurderes| R23
  R25 -->|påvirkerResultat| R23
  R0 -->|påvirkerResultat| R23
  R14 -->|påvirkerResultat| R23
  R40 -->|påvirkerResultat| R23
  R32 -->|data| R24
  R0 -->|skalVurderes| R24
  R0 -->|påvirkerResultat| R24
  R25 -->|påvirkerResultat| R24
  R32 -->|data| R25
  R40 -->|data| R25
  R0 -->|skalVurderes| R25
  R32 -->|data| R26
  R2 -->|data| R26
  R27 -->|data| R26
  R3 -->|data| R26
  KRAV -->|skalVurderes| R26
  R14 -->|påvirkerResultat| R26
  R40 -->|påvirkerResultat| R26
  R32 -->|data| R27
  R33 -->|data| R27
  R3 -->|data| R27
  R14 -->|skalVurderes| R27
  R40 -->|skalVurderes| R27
  R3 -->|data| R28
  R27 -->|data| R28
  KRAV -->|skalVurderes| R28
  R32 -->|data| R29
  R4 -->|data| R29
  KRAV -->|skalVurderes| R29
  R14 -->|skalVurderes| R30
  R40 -->|skalVurderes| R30
  R14 -->|påvirkerResultat| R30
  R40 -->|påvirkerResultat| R30
  R32 -->|data| R31
  R32 -->|data| R33
  R25 -->|data| R33
  R20 -->|data| R33
  R21 -->|data| R33
  R40 -->|data| R33
  R41 -->|data| R33
  R39 -->|data| R33
  R14 -->|skalVurderes| R33
  R40 -->|skalVurderes| R33
  R4 -->|data| R34
  KRAV -->|skalVurderes| R34
  R32 -->|data| R35
  R1 -->|skalVurderes| R35
  R9 -->|skalVurderes| R35
  R32 -->|data| R37
  R14 -->|skalVurderes| R37
  R40 -->|skalVurderes| R37
  R14 -->|påvirkerResultat| R37
  R40 -->|påvirkerResultat| R37
  R32 -->|data| R38
  R14 -->|skalVurderes| R38
  R40 -->|skalVurderes| R38
  R14 -->|påvirkerResultat| R38
  R40 -->|påvirkerResultat| R38
  R33 -->|data| R39
  R27 -->|data| R39
  R23 -->|data| R39
  KRAV -->|skalVurderes| R39
  R14 -->|påvirkerResultat| R39
  R40 -->|påvirkerResultat| R39
  R32 -->|data| R40
  R2 -->|data| R40
  R0 -->|skalVurderes| R40
  R25 -->|påvirkerResultat| R40
  R14 -->|påvirkerResultat| R40
  R32 -->|data| R41
  R2 -->|data| R41
  R25 -->|skalVurderes| R41
  R40 -->|påvirkerResultat| R41
  linkStyle 0,1,2,3,4,5,6,10,11,12,15,16,17,18,19,23,24,25,28,31,38,39,40,41,44,46,47,52,57,59,60,66,67,74,78,85,89,90,92,93,94,95,99,100,101,104,105,107,108,114,115,116,117,118,119,120,121,124,126,129,134,139,140,141,145,146,150,151 stroke:#888888
  linkStyle 7,13,20,26,29,32,34,35,42,43,45,48,51,53,54,58,61,62,64,68,69,70,75,76,79,80,86,91,96,102,103,106,109,110,111,122,123,125,127,128,130,131,135,136,142,147,152 stroke:#d6336c
  linkStyle 8,9,14,21,22,27,30,33,36,37,49,50,55,56,63,65,71,72,73,77,81,82,83,84,87,88,97,98,112,113,132,133,137,138,143,144,148,149,153 stroke:#f08c00
```

## Tabell

| Regelsett | Data fra | skalVurderes avhenger av | påvirkerResultat avhenger av |
| --- | --- | --- | --- |
| Alder (Vilkår) | Søknadstidspunkt (Fastsettelse) | - | - |
| Meldekortberegning (Fastsettelse) | Periode (Fastsettelse) | - | - |
| Dagpengegrunnlag (Fastsettelse) | Opptjeningsperiode (Fastsettelse), Rettighetstype (Fastsettelse), Søknadstidspunkt (Fastsettelse), Verneplikt (Vilkår), Verneplikt (fastsetting) (Fastsettelse) | kravPåDagpenger | Alder (Vilkår), Verneplikt (Vilkår) |
| Sats og barnetillegg (Fastsettelse) | Dagpengegrunnlag (Fastsettelse), Samordning utenfor folketrygden (Fastsettelse), Søknadstidspunkt (Fastsettelse) | kravPåDagpenger | kravPåDagpenger |
| Periode (Fastsettelse) | Dagpengegrunnlag (Fastsettelse), Minsteinntekt (Vilkår), Søknadstidspunkt (Fastsettelse), Verneplikt (Vilkår), Verneplikt (fastsetting) (Fastsettelse) | kravPåDagpenger | Minsteinntekt (Vilkår), Verneplikt (Vilkår) |
| Egenandel (Fastsettelse) | Rettighetstype (Fastsettelse), Sats og barnetillegg (Fastsettelse), Søknadstidspunkt (Fastsettelse) | kravPåDagpenger | kravPåDagpenger |
| Eksport til EØS-land (Vilkår) | Rettighetstype (Fastsettelse) | Rettighetstype (Fastsettelse) | Rettighetstype (Fastsettelse) |
| Etablering (Vilkår) | Rettighetstype (Fastsettelse) | Rettighetstype (Fastsettelse) | Rettighetstype (Fastsettelse) |
| Fulle ytelser (Vilkår) | - | Minsteinntekt (Vilkår), Verneplikt (Vilkår) | Minsteinntekt (Vilkår), Verneplikt (Vilkår) |
| Gjenopptak (Vilkår) | Dagpengegrunnlag (Fastsettelse), Meldekortberegning (Fastsettelse), Rettighetstype (Fastsettelse), Søknadstidspunkt (Fastsettelse) | Rettighetstype (Fastsettelse) | - |
| Periode (Vilkår) | - | Periode (Fastsettelse) | - |
| Krav på dagpenger (Vilkår) | - | - | - |
| Medlemmets opplysningsplikt (Vilkår) | - | - | - |
| Meldeplikt (Vilkår) | Søknadstidspunkt (Fastsettelse) | Krav på dagpenger (Vilkår) | - |
| Minsteinntekt (Vilkår) | Opptjeningsperiode (Fastsettelse), Søknadstidspunkt (Fastsettelse) | Alder (Vilkår) | Alder (Vilkår), Verneplikt (Vilkår) |
| Omgjøring uten klage (Prosess) | - | Skal omgjøring uten klage vurderes? (Prosess) | - |
| Skal omgjøring uten klage vurderes? (Prosess) | - | - | - |
| Opphold (Vilkår) | Søknadstidspunkt (Fastsettelse) | Minsteinntekt (Vilkår), Verneplikt (Vilkår) | Minsteinntekt (Vilkår), Verneplikt (Vilkår) |
| Opptjeningsperiode (Fastsettelse) | Søknadstidspunkt (Fastsettelse) | Alder (Vilkår) | - |
| Permittering (Vilkår) | Permittering (fastsettelse) (Fastsettelse), Rettighetstype (Fastsettelse) | Alder (Vilkår), Rettighetstype (Fastsettelse) | Rettighetstype (Fastsettelse) |
| Permittering (fastsettelse) (Fastsettelse) | - | Rettighetstype (Fastsettelse) | Permittering (Vilkår) |
| Permittering fiskeindustri (Vilkår) | Rettighetstype (Fastsettelse), Søknadstidspunkt (Fastsettelse) | Minsteinntekt (Vilkår), Rettighetstype (Fastsettelse), Verneplikt (Vilkår) | Minsteinntekt (Vilkår), Rettighetstype (Fastsettelse), Verneplikt (Vilkår) |
| Permittering fiskeindustri (Fastsettelse) | Søknadstidspunkt (Fastsettelse) | Permittering fiskeindustri (Vilkår), Rettighetstype (Fastsettelse) | Permittering fiskeindustri (Vilkår) |
| Reell arbeidssøker (Vilkår) | Søknadstidspunkt (Fastsettelse) | Alder (Vilkår), Rettighetstype (Fastsettelse) | Alder (Vilkår), Minsteinntekt (Vilkår), Rettighetstype (Fastsettelse), Verneplikt (Vilkår) |
| Registrert som arbeidssøker (Vilkår) | Søknadstidspunkt (Fastsettelse) | Alder (Vilkår) | Alder (Vilkår), Rettighetstype (Fastsettelse) |
| Rettighetstype (Fastsettelse) | Søknadstidspunkt (Fastsettelse), Verneplikt (Vilkår) | Alder (Vilkår) | - |
| Samordning utenfor folketrygden (Fastsettelse) | Dagpengegrunnlag (Fastsettelse), Samordning reduserte ytelser (Fastsettelse) (Fastsettelse), Sats og barnetillegg (Fastsettelse), Søknadstidspunkt (Fastsettelse) | kravPåDagpenger | Minsteinntekt (Vilkår), Verneplikt (Vilkår) |
| Samordning reduserte ytelser (Fastsettelse) (Fastsettelse) | Sats og barnetillegg (Fastsettelse), Søknadstidspunkt (Fastsettelse), Tap av arbeidsinntekt og arbeidstid (Vilkår) | Minsteinntekt (Vilkår), Verneplikt (Vilkår) | - |
| Samordning reduserte ytelser (Vilkår) | Samordning reduserte ytelser (Fastsettelse) (Fastsettelse), Sats og barnetillegg (Fastsettelse) | kravPåDagpenger | - |
| Sanksjonsperiode (Fastsettelse) | Periode (Fastsettelse), Søknadstidspunkt (Fastsettelse) | kravPåDagpenger | - |
| Streik og lock-out (Vilkår) | - | Minsteinntekt (Vilkår), Verneplikt (Vilkår) | Minsteinntekt (Vilkår), Verneplikt (Vilkår) |
| Søknad (Vilkår) | Søknadstidspunkt (Fastsettelse) | - | - |
| Søknadstidspunkt (Fastsettelse) | - | - | - |
| Tap av arbeidsinntekt og arbeidstid (Vilkår) | Fastsettelse av arbeidstid (Fastsettelse), Permittering (fastsettelse) (Fastsettelse), Permittering fiskeindustri (Vilkår), Rettighetstype (Fastsettelse), Søknadstidspunkt (Fastsettelse), Verneplikt (Vilkår), Verneplikt (fastsetting) (Fastsettelse) | Minsteinntekt (Vilkår), Verneplikt (Vilkår) | - |
| Tidsbegrenset bortfall (Fastsettelse) | Periode (Fastsettelse) | kravPåDagpenger | - |
| Tre meldeperioder uten tilstrekkelig tap (Vilkår) | Søknadstidspunkt (Fastsettelse) | Gjenopptak (Vilkår), Meldekortberegning (Fastsettelse) | - |
| Uriktige opplysninger og tilbakeholdelse (Vilkår) | - | - | - |
| Utdanning (Vilkår) | Søknadstidspunkt (Fastsettelse) | Minsteinntekt (Vilkår), Verneplikt (Vilkår) | Minsteinntekt (Vilkår), Verneplikt (Vilkår) |
| Utestengning (Vilkår) | Søknadstidspunkt (Fastsettelse) | Minsteinntekt (Vilkår), Verneplikt (Vilkår) | Minsteinntekt (Vilkår), Verneplikt (Vilkår) |
| Fastsettelse av arbeidstid (Fastsettelse) | Reell arbeidssøker (Vilkår), Samordning reduserte ytelser (Fastsettelse) (Fastsettelse), Tap av arbeidsinntekt og arbeidstid (Vilkår) | kravPåDagpenger | Minsteinntekt (Vilkår), Verneplikt (Vilkår) |
| Verneplikt (Vilkår) | Dagpengegrunnlag (Fastsettelse), Søknadstidspunkt (Fastsettelse) | Alder (Vilkår) | Minsteinntekt (Vilkår), Rettighetstype (Fastsettelse) |
| Verneplikt (fastsetting) (Fastsettelse) | Dagpengegrunnlag (Fastsettelse), Søknadstidspunkt (Fastsettelse) | Rettighetstype (Fastsettelse) | Verneplikt (Vilkår) |
