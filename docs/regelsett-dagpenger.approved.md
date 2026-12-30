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
  R27["Andre ytelser oppgitt i søknaden (Fastsettelse)"]:::Fastsettelse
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
  style R14 stroke:#ffd43b,stroke-width:5px
  style R25 stroke:#ffd43b,stroke-width:5px
  style R41 stroke:#ffd43b,stroke-width:5px
  R33 -->|data| R0
  R4 -->|data| R1
  R33 -->|data| R2
  R18 -->|data| R2
  R25 -->|data| R2
  R42 -->|data| R2
  R41 -->|data| R2
  KRAV -->|skalVurderes| R2
  R41 -->|påvirkerResultat| R2
  R0 -->|påvirkerResultat| R2
  R33 -->|data| R3
  R2 -->|data| R3
  R26 -->|data| R3
  KRAV -->|skalVurderes| R3
  KRAV -->|påvirkerResultat| R3
  R33 -->|data| R4
  R14 -->|data| R4
  R2 -->|data| R4
  R41 -->|data| R4
  R42 -->|data| R4
  KRAV -->|skalVurderes| R4
  R14 -->|påvirkerResultat| R4
  R41 -->|påvirkerResultat| R4
  R33 -->|data| R5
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
  R41 -->|skalVurderes| R8
  R14 -->|påvirkerResultat| R8
  R41 -->|påvirkerResultat| R8
  R1 -->|data| R9
  R33 -->|data| R9
  R2 -->|data| R9
  R25 -->|skalVurderes| R9
  R4 -->|skalVurderes| R10
  R33 -->|data| R13
  R11 -->|skalVurderes| R13
  R18 -->|data| R14
  R33 -->|data| R14
  R0 -->|skalVurderes| R14
  R0 -->|påvirkerResultat| R14
  R41 -->|påvirkerResultat| R14
  R16 -->|skalVurderes| R15
  R33 -->|data| R17
  R14 -->|skalVurderes| R17
  R41 -->|skalVurderes| R17
  R14 -->|påvirkerResultat| R17
  R41 -->|påvirkerResultat| R17
  R33 -->|data| R18
  R0 -->|skalVurderes| R18
  R25 -->|data| R19
  R20 -->|data| R19
  R0 -->|skalVurderes| R19
  R25 -->|skalVurderes| R19
  R25 -->|påvirkerResultat| R19
  R25 -->|skalVurderes| R20
  R19 -->|påvirkerResultat| R20
  R33 -->|data| R21
  R25 -->|data| R21
  R14 -->|skalVurderes| R21
  R41 -->|skalVurderes| R21
  R25 -->|skalVurderes| R21
  R14 -->|påvirkerResultat| R21
  R41 -->|påvirkerResultat| R21
  R25 -->|påvirkerResultat| R21
  R33 -->|data| R22
  R21 -->|skalVurderes| R22
  R25 -->|skalVurderes| R22
  R21 -->|påvirkerResultat| R22
  R33 -->|data| R23
  R0 -->|skalVurderes| R23
  R25 -->|skalVurderes| R23
  R25 -->|påvirkerResultat| R23
  R0 -->|påvirkerResultat| R23
  R14 -->|påvirkerResultat| R23
  R41 -->|påvirkerResultat| R23
  R33 -->|data| R24
  R0 -->|skalVurderes| R24
  R0 -->|påvirkerResultat| R24
  R25 -->|påvirkerResultat| R24
  R33 -->|data| R25
  R41 -->|data| R25
  R0 -->|skalVurderes| R25
  R33 -->|data| R26
  R2 -->|data| R26
  R28 -->|data| R26
  R3 -->|data| R26
  R27 -->|data| R26
  KRAV -->|skalVurderes| R26
  R14 -->|påvirkerResultat| R26
  R41 -->|påvirkerResultat| R26
  R33 -->|data| R27
  R14 -->|skalVurderes| R27
  R41 -->|skalVurderes| R27
  R33 -->|data| R28
  R34 -->|data| R28
  R3 -->|data| R28
  R14 -->|skalVurderes| R28
  R41 -->|skalVurderes| R28
  R3 -->|data| R29
  R28 -->|data| R29
  KRAV -->|skalVurderes| R29
  R33 -->|data| R30
  R4 -->|data| R30
  KRAV -->|skalVurderes| R30
  R14 -->|skalVurderes| R31
  R41 -->|skalVurderes| R31
  R14 -->|påvirkerResultat| R31
  R41 -->|påvirkerResultat| R31
  R33 -->|data| R32
  R33 -->|data| R34
  R25 -->|data| R34
  R20 -->|data| R34
  R21 -->|data| R34
  R41 -->|data| R34
  R42 -->|data| R34
  R40 -->|data| R34
  R14 -->|skalVurderes| R34
  R41 -->|skalVurderes| R34
  R4 -->|data| R35
  KRAV -->|skalVurderes| R35
  R33 -->|data| R36
  R1 -->|skalVurderes| R36
  R9 -->|skalVurderes| R36
  R33 -->|data| R38
  R14 -->|skalVurderes| R38
  R41 -->|skalVurderes| R38
  R14 -->|påvirkerResultat| R38
  R41 -->|påvirkerResultat| R38
  R33 -->|data| R39
  R14 -->|skalVurderes| R39
  R41 -->|skalVurderes| R39
  R14 -->|påvirkerResultat| R39
  R41 -->|påvirkerResultat| R39
  R34 -->|data| R40
  R28 -->|data| R40
  R23 -->|data| R40
  KRAV -->|skalVurderes| R40
  R14 -->|påvirkerResultat| R40
  R41 -->|påvirkerResultat| R40
  R33 -->|data| R41
  R2 -->|data| R41
  R0 -->|skalVurderes| R41
  R25 -->|påvirkerResultat| R41
  R14 -->|påvirkerResultat| R41
  R33 -->|data| R42
  R2 -->|data| R42
  R25 -->|skalVurderes| R42
  R41 -->|påvirkerResultat| R42
  linkStyle 0,1,2,3,4,5,6,10,11,12,15,16,17,18,19,23,24,25,28,31,38,39,40,43,45,46,51,56,58,59,65,66,73,77,84,88,89,91,92,93,94,95,99,102,103,104,107,108,110,111,117,118,119,120,121,122,123,124,127,129,132,137,142,143,144,148,149,153,154 stroke:#888888
  linkStyle 7,13,20,26,29,32,34,35,41,42,44,47,50,52,53,57,60,61,63,67,68,69,74,75,78,79,85,90,96,100,101,105,106,109,112,113,114,125,126,128,130,131,133,134,138,139,145,150,155 stroke:#d6336c
  linkStyle 8,9,14,21,22,27,30,33,36,37,48,49,54,55,62,64,70,71,72,76,80,81,82,83,86,87,97,98,115,116,135,136,140,141,146,147,151,152,156 stroke:#f08c00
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
| Samordning utenfor folketrygden (Fastsettelse) | Andre ytelser oppgitt i søknaden (Fastsettelse), Dagpengegrunnlag (Fastsettelse), Samordning reduserte ytelser (Fastsettelse) (Fastsettelse), Sats og barnetillegg (Fastsettelse), Søknadstidspunkt (Fastsettelse) | kravPåDagpenger | Minsteinntekt (Vilkår), Verneplikt (Vilkår) |
| Andre ytelser oppgitt i søknaden (Fastsettelse) | Søknadstidspunkt (Fastsettelse) | Minsteinntekt (Vilkår), Verneplikt (Vilkår) | - |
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
