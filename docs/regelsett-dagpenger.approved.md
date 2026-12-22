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
  R2["Beregnet arbeidstid (Fastsettelse)"]:::Fastsettelse
  R3["Dagpengegrunnlag (Fastsettelse)"]:::Fastsettelse
  R4["Sats og barnetillegg (Fastsettelse)"]:::Fastsettelse
  R5["Periode (Fastsettelse)"]:::Fastsettelse
  R6["Egenandel (Fastsettelse)"]:::Fastsettelse
  R7["Eksport til EØS-land (Vilkår)"]:::Vilkår
  R8["Etablering (Vilkår)"]:::Vilkår
  R9["Fulle ytelser (Vilkår)"]:::Vilkår
  R10["Gjenopptak (Vilkår)"]:::Vilkår
  R11["Periode (Vilkår)"]:::Vilkår
  R12["Krav på dagpenger (Vilkår)"]:::Vilkår
  R13["Medlemmets opplysningsplikt (Vilkår)"]:::Vilkår
  R14["Meldeplikt (Vilkår)"]:::Vilkår
  R15["Minsteinntekt (Vilkår)"]:::Vilkår
  R16["Omgjøring uten klage (Prosess)"]:::Prosess
  R17["Skal omgjøring uten klage vurderes? (Prosess)"]:::Prosess
  R18["Opphold (Vilkår)"]:::Vilkår
  R19["Opptjeningsperiode (Fastsettelse)"]:::Fastsettelse
  R20["Permittering (Vilkår)"]:::Vilkår
  R21["Permittering (fastsettelse) (Fastsettelse)"]:::Fastsettelse
  R22["Permittering fiskeindustri (Vilkår)"]:::Vilkår
  R23["Permittering fiskeindustri (Fastsettelse)"]:::Fastsettelse
  R24["Reell arbeidssøker (Vilkår)"]:::Vilkår
  R25["Registrert som arbeidssøker (Vilkår)"]:::Vilkår
  R26["Rettighetstype (Fastsettelse)"]:::Fastsettelse
  R27["Samordning utenfor folketrygden (Fastsettelse)"]:::Fastsettelse
  R28["Samordning reduserte ytelser (Fastsettelse) (Fastsettelse)"]:::Fastsettelse
  R29["Samordning reduserte ytelser (Vilkår)"]:::Vilkår
  R30["Sanksjonsperiode (Fastsettelse)"]:::Fastsettelse
  R31["Streik og lock-out (Vilkår)"]:::Vilkår
  R32["Søknad (Vilkår)"]:::Vilkår
  R33["Søknadstidspunkt (Fastsettelse)"]:::Fastsettelse
  R34["Tap av arbeidsinntekt og arbeidstid (Vilkår)"]:::Vilkår
  R35["Tidsbegrenset bortfall (Fastsettelse)"]:::Fastsettelse
  R36["Tre meldeperioder uten tilstrekkelig tap (Vilkår)"]:::Vilkår
  R37["Uriktige opplysninger og tilbakeholdelse (Vilkår)"]:::Vilkår
  R38["Utdanning (Vilkår)"]:::Vilkår
  R39["Utestengning (Vilkår)"]:::Vilkår
  R40["Fastsettelse av arbeidstid (Fastsettelse)"]:::Fastsettelse
  R41["Verneplikt (Vilkår)"]:::Vilkår
  R42["Verneplikt (fastsetting) (Fastsettelse)"]:::Fastsettelse
  style R0 stroke:#ffd43b,stroke-width:5px
  style R15 stroke:#ffd43b,stroke-width:5px
  style R26 stroke:#ffd43b,stroke-width:5px
  style R41 stroke:#ffd43b,stroke-width:5px
  R33 -->|data| R0
  R5 -->|data| R1
  R15 -->|skalVurderes| R2
  R41 -->|skalVurderes| R2
  R33 -->|data| R3
  R19 -->|data| R3
  R26 -->|data| R3
  R42 -->|data| R3
  R41 -->|data| R3
  KRAV -->|skalVurderes| R3
  R41 -->|påvirkerResultat| R3
  R0 -->|påvirkerResultat| R3
  R33 -->|data| R4
  R3 -->|data| R4
  R27 -->|data| R4
  KRAV -->|skalVurderes| R4
  KRAV -->|påvirkerResultat| R4
  R33 -->|data| R5
  R15 -->|data| R5
  R3 -->|data| R5
  R41 -->|data| R5
  R42 -->|data| R5
  KRAV -->|skalVurderes| R5
  R15 -->|påvirkerResultat| R5
  R41 -->|påvirkerResultat| R5
  R33 -->|data| R6
  R4 -->|data| R6
  R26 -->|data| R6
  KRAV -->|skalVurderes| R6
  KRAV -->|påvirkerResultat| R6
  R26 -->|data| R7
  R26 -->|skalVurderes| R7
  R26 -->|påvirkerResultat| R7
  R26 -->|data| R8
  R26 -->|skalVurderes| R8
  R26 -->|påvirkerResultat| R8
  R15 -->|skalVurderes| R9
  R41 -->|skalVurderes| R9
  R15 -->|påvirkerResultat| R9
  R41 -->|påvirkerResultat| R9
  R1 -->|data| R10
  R33 -->|data| R10
  R3 -->|data| R10
  R26 -->|skalVurderes| R10
  R5 -->|skalVurderes| R11
  R33 -->|data| R14
  R12 -->|skalVurderes| R14
  R19 -->|data| R15
  R33 -->|data| R15
  R0 -->|skalVurderes| R15
  R0 -->|påvirkerResultat| R15
  R41 -->|påvirkerResultat| R15
  R17 -->|skalVurderes| R16
  R33 -->|data| R18
  R15 -->|skalVurderes| R18
  R41 -->|skalVurderes| R18
  R15 -->|påvirkerResultat| R18
  R41 -->|påvirkerResultat| R18
  R33 -->|data| R19
  R0 -->|skalVurderes| R19
  R26 -->|data| R20
  R21 -->|data| R20
  R0 -->|skalVurderes| R20
  R26 -->|skalVurderes| R20
  R26 -->|påvirkerResultat| R20
  R26 -->|skalVurderes| R21
  R20 -->|påvirkerResultat| R21
  R33 -->|data| R22
  R26 -->|data| R22
  R15 -->|skalVurderes| R22
  R41 -->|skalVurderes| R22
  R26 -->|skalVurderes| R22
  R15 -->|påvirkerResultat| R22
  R41 -->|påvirkerResultat| R22
  R26 -->|påvirkerResultat| R22
  R33 -->|data| R23
  R22 -->|skalVurderes| R23
  R26 -->|skalVurderes| R23
  R22 -->|påvirkerResultat| R23
  R33 -->|data| R24
  R0 -->|skalVurderes| R24
  R26 -->|skalVurderes| R24
  R26 -->|påvirkerResultat| R24
  R0 -->|påvirkerResultat| R24
  R15 -->|påvirkerResultat| R24
  R41 -->|påvirkerResultat| R24
  R33 -->|data| R25
  R0 -->|skalVurderes| R25
  R0 -->|påvirkerResultat| R25
  R26 -->|påvirkerResultat| R25
  R33 -->|data| R26
  R41 -->|data| R26
  R0 -->|skalVurderes| R26
  R33 -->|data| R27
  R3 -->|data| R27
  R28 -->|data| R27
  R4 -->|data| R27
  KRAV -->|skalVurderes| R27
  R15 -->|påvirkerResultat| R27
  R41 -->|påvirkerResultat| R27
  R33 -->|data| R28
  R2 -->|data| R28
  R4 -->|data| R28
  R15 -->|skalVurderes| R28
  R41 -->|skalVurderes| R28
  R4 -->|data| R29
  R28 -->|data| R29
  KRAV -->|skalVurderes| R29
  R33 -->|data| R30
  R5 -->|data| R30
  KRAV -->|skalVurderes| R30
  R15 -->|skalVurderes| R31
  R41 -->|skalVurderes| R31
  R15 -->|påvirkerResultat| R31
  R41 -->|påvirkerResultat| R31
  R33 -->|data| R32
  R33 -->|data| R34
  R26 -->|data| R34
  R21 -->|data| R34
  R22 -->|data| R34
  R41 -->|data| R34
  R42 -->|data| R34
  R2 -->|data| R34
  R40 -->|data| R34
  R15 -->|skalVurderes| R34
  R41 -->|skalVurderes| R34
  R5 -->|data| R35
  KRAV -->|skalVurderes| R35
  R33 -->|data| R36
  R1 -->|skalVurderes| R36
  R10 -->|skalVurderes| R36
  R33 -->|data| R38
  R15 -->|skalVurderes| R38
  R41 -->|skalVurderes| R38
  R15 -->|påvirkerResultat| R38
  R41 -->|påvirkerResultat| R38
  R33 -->|data| R39
  R15 -->|skalVurderes| R39
  R41 -->|skalVurderes| R39
  R15 -->|påvirkerResultat| R39
  R41 -->|påvirkerResultat| R39
  R34 -->|data| R40
  R28 -->|data| R40
  R24 -->|data| R40
  KRAV -->|skalVurderes| R40
  R15 -->|påvirkerResultat| R40
  R41 -->|påvirkerResultat| R40
  R33 -->|data| R41
  R3 -->|data| R41
  R0 -->|skalVurderes| R41
  R26 -->|påvirkerResultat| R41
  R15 -->|påvirkerResultat| R41
  R33 -->|data| R42
  R3 -->|data| R42
  R26 -->|skalVurderes| R42
  R41 -->|påvirkerResultat| R42
  linkStyle 0,1,4,5,6,7,8,12,13,14,17,18,19,20,21,25,26,27,30,33,40,41,42,45,47,48,53,58,60,61,67,68,75,79,86,90,91,93,94,95,96,100,101,102,105,106,108,109,115,116,117,118,119,120,121,122,123,126,128,131,136,141,142,143,147,148,152,153 stroke:#888888
  linkStyle 2,3,9,15,22,28,31,34,36,37,43,44,46,49,52,54,55,59,62,63,65,69,70,71,76,77,80,81,87,92,97,103,104,107,110,111,112,124,125,127,129,130,132,133,137,138,144,149,154 stroke:#d6336c
  linkStyle 10,11,16,23,24,29,32,35,38,39,50,51,56,57,64,66,72,73,74,78,82,83,84,85,88,89,98,99,113,114,134,135,139,140,145,146,150,151,155 stroke:#f08c00
```

## Tabell

| Regelsett | Data fra | skalVurderes avhenger av | påvirkerResultat avhenger av |
| --- | --- | --- | --- |
| Alder (Vilkår) | Søknadstidspunkt (Fastsettelse) | - | - |
| Meldekortberegning (Fastsettelse) | Periode (Fastsettelse) | - | - |
| Beregnet arbeidstid (Fastsettelse) | - | Minsteinntekt (Vilkår), Verneplikt (Vilkår) | - |
| Dagpengegrunnlag (Fastsettelse) | Opptjeningsperiode (Fastsettelse), Rettighetstype (Fastsettelse), Søknadstidspunkt (Fastsettelse), Verneplikt (Vilkår), Verneplikt (fastsetting) (Fastsettelse) | kravPåDagpenger | Alder (Vilkår), Verneplikt (Vilkår) |
| Sats og barnetillegg (Fastsettelse) | Dagpengegrunnlag (Fastsettelse), Samordning utenfor folketrygden (Fastsettelse), Søknadstidspunkt (Fastsettelse) | kravPåDagpenger | kravPåDagpenger |
| Periode (Fastsettelse) | Dagpengegrunnlag (Fastsettelse), Minsteinntekt (Vilkår), Søknadstidspunkt (Fastsettelse), Verneplikt (Vilkår), Verneplikt (fastsetting) (Fastsettelse) | kravPåDagpenger | Minsteinntekt (Vilkår), Verneplikt (Vilkår) |
| Egenandel (Fastsettelse) | Rettighetstype (Fastsettelse), Sats og barnetillegg (Fastsettelse), Søknadstidspunkt (Fastsettelse) | kravPåDagpenger | kravPåDagpenger |
| Eksport til EØS-land (Vilkår) | Rettighetstype (Fastsettelse) | Rettighetstype (Fastsettelse) | Rettighetstype (Fastsettelse) |
| Etablering (Vilkår) | Rettighetstype (Fastsettelse) | Rettighetstype (Fastsettelse) | Rettighetstype (Fastsettelse) |
| Fulle ytelser (Vilkår) | - | Minsteinntekt (Vilkår), Verneplikt (Vilkår) | Minsteinntekt (Vilkår), Verneplikt (Vilkår) |
| Gjenopptak (Vilkår) | Dagpengegrunnlag (Fastsettelse), Meldekortberegning (Fastsettelse), Søknadstidspunkt (Fastsettelse) | Rettighetstype (Fastsettelse) | - |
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
| Samordning reduserte ytelser (Fastsettelse) (Fastsettelse) | Beregnet arbeidstid (Fastsettelse), Sats og barnetillegg (Fastsettelse), Søknadstidspunkt (Fastsettelse) | Minsteinntekt (Vilkår), Verneplikt (Vilkår) | - |
| Samordning reduserte ytelser (Vilkår) | Samordning reduserte ytelser (Fastsettelse) (Fastsettelse), Sats og barnetillegg (Fastsettelse) | kravPåDagpenger | - |
| Sanksjonsperiode (Fastsettelse) | Periode (Fastsettelse), Søknadstidspunkt (Fastsettelse) | kravPåDagpenger | - |
| Streik og lock-out (Vilkår) | - | Minsteinntekt (Vilkår), Verneplikt (Vilkår) | Minsteinntekt (Vilkår), Verneplikt (Vilkår) |
| Søknad (Vilkår) | Søknadstidspunkt (Fastsettelse) | - | - |
| Søknadstidspunkt (Fastsettelse) | - | - | - |
| Tap av arbeidsinntekt og arbeidstid (Vilkår) | Beregnet arbeidstid (Fastsettelse), Fastsettelse av arbeidstid (Fastsettelse), Permittering (fastsettelse) (Fastsettelse), Permittering fiskeindustri (Vilkår), Rettighetstype (Fastsettelse), Søknadstidspunkt (Fastsettelse), Verneplikt (Vilkår), Verneplikt (fastsetting) (Fastsettelse) | Minsteinntekt (Vilkår), Verneplikt (Vilkår) | - |
| Tidsbegrenset bortfall (Fastsettelse) | Periode (Fastsettelse) | kravPåDagpenger | - |
| Tre meldeperioder uten tilstrekkelig tap (Vilkår) | Søknadstidspunkt (Fastsettelse) | Gjenopptak (Vilkår), Meldekortberegning (Fastsettelse) | - |
| Uriktige opplysninger og tilbakeholdelse (Vilkår) | - | - | - |
| Utdanning (Vilkår) | Søknadstidspunkt (Fastsettelse) | Minsteinntekt (Vilkår), Verneplikt (Vilkår) | Minsteinntekt (Vilkår), Verneplikt (Vilkår) |
| Utestengning (Vilkår) | Søknadstidspunkt (Fastsettelse) | Minsteinntekt (Vilkår), Verneplikt (Vilkår) | Minsteinntekt (Vilkår), Verneplikt (Vilkår) |
| Fastsettelse av arbeidstid (Fastsettelse) | Reell arbeidssøker (Vilkår), Samordning reduserte ytelser (Fastsettelse) (Fastsettelse), Tap av arbeidsinntekt og arbeidstid (Vilkår) | kravPåDagpenger | Minsteinntekt (Vilkår), Verneplikt (Vilkår) |
| Verneplikt (Vilkår) | Dagpengegrunnlag (Fastsettelse), Søknadstidspunkt (Fastsettelse) | Alder (Vilkår) | Minsteinntekt (Vilkår), Rettighetstype (Fastsettelse) |
| Verneplikt (fastsetting) (Fastsettelse) | Dagpengegrunnlag (Fastsettelse), Søknadstidspunkt (Fastsettelse) | Rettighetstype (Fastsettelse) | Verneplikt (Vilkår) |
