# Lag Popp-filen for 2025


## Les kildefilen

Kilden er en kommaseparert CSV med én rad per person fra tabellen `uttrekk_2025_popp` . Uttrekket vi brukte
4. desember, hadde 50 datarader og ingen overskriftsrad. Kolonnene står i
denne rekkefølgen:

| Posisjon | Felt |
|---|---|
| 1 | `ident` |
| 2 | `sum_utbetaling_2025` |
| 3 | `totalt_barnetillegg` |
| 4 | `uavkortet_grunnlag_12mnd` |
| 5 | `uavkortet_grunnlag_36mnd` |

Det tidligere uttrekket hadde overskriftsrad med disse feltnavnene.
Sjekk derfor om kilden har overskriftsrad før du leser den. Ikke hopp over
første person hvis overskriftsraden mangler.

Les fødselsnummer som tekst, slik at eventuelle innledende nuller beholdes.
Bruk eksakte tall, ikke binære flyttall, når du beregner grunnlaget.

## Lag én P-rad per person

Utfilen skal ha denne feltrekkefølgen:

```text
P,FNR,ÅR,NY,UTBETALTE DAGPENGER,BARNETILLEGG,FERIETILLEGG,UAVKORTET DAGPENGEGRUNNLAG
```

Dette viser formatet, ikke en overskriftsrad som skal skrives til filen.
`P` og `NY` er faste tekstverdier. Apostrofene i formatbeskrivelsen fra
Popp skal ikke være med i filen.

| Felt i utfilen | Verdi |
|---|---|
| Radtype | `P` |
| FNR | `ident`, uendret |
| År | `2025` |
| Endringstype | `NY` |
| Utbetalte dagpenger | `sum_utbetaling_2025`, uendret |
| Barnetillegg | `totalt_barnetillegg`, uendret |
| Ferietillegg | `0` |
| Uavkortet dagpengegrunnlag | Beregnes etter regelen nedenfor |

`sum_utbetaling_2025` inkluderer barnetillegg. Barnetillegget skal likevel
ikke trekkes fra dette beløpet, og skal også stå i sitt eget felt.

### Beregn uavkortet dagpengegrunnlag

```text
årsgrunnlag fra 36 måneder = uavkortet_grunnlag_36mnd / 3
grunnlag = maks(uavkortet_grunnlag_12mnd, årsgrunnlag fra 36 måneder)
utverdi = grunnlag avrundet til nærmeste hele krone, med 0,5 opp
```

Del på 3 før du sammenligner. Avrund først etter at du har valgt maksimum.
Ikke rund ned ved å fjerne desimalene.

Eksempler med konstruerte beløp:

| 12-månedersgrunnlag | 36-månedersgrunnlag | Maksimum før avrunding | Utverdi |
|---|---|---|---|
| 500 000 | 1 200 000 | 500 000 | 500000 |
| 400 000 | 1 500 001 | 500 000,333… | 500000 |
| 400 000 | 1 500 002 | 500 000,666… | 500001 |

## Avslutt med én T-rad

Skriv én rad etter siste person:

```csv
T,50
```

Andre felt er ikke tillatt på T-raden. Tallet skal være antall P-rader i
den aktuelle filen, ikke alltid 50. År, `SUM` og beløpssummer skal ikke med.

## Skriv og kontroller utfilen

Skriv en ny fil med komma som separator, UTF-8 uten BOM og linjeskift LF.
Filen skal ikke ha overskriftsrad. Skriv beløp som hele kroner uten
tusenskilletegn eller desimaler. Behold personenes rekkefølge fra kilden.

Kontroller før levering:

- Hver kilderad har fem felt, og hvert fødselsnummer har elleve sifre.
- Hver person forekommer én gang. Stopp ved duplikater i stedet for å summere dem automatisk.
- Beløpene er gyldige, ikke-negative tall. Utbetaling og barnetillegg er hele kroner.
- Hver P-rad har åtte felt, og alle felt stemmer med mappingen og beregningsregelen.
- Siste rad har nøyaktig to felt: `T` og antall P-rader.
- Summen av utbetalingene og summen av barnetillegg stemmer med kilden, selv om summene ikke står på T-raden.
- Originalfilen er uendret.

Vi beregnet grunnlaget med eksakte brøker og kontrollerte deretter alle
utverdier med en uavhengig desimalberegning (`ROUND_HALF_UP`).
Kontrollen omfattet alle 50 personrader og sluttraden `T,50`.
Den korrigerte regelen endret grunnlaget for alle 50 personer sammenlignet
med den gamle regelen. For 11 personer måtte vi avrunde maksimumsverdien.

## Hva vi rettet

Den første versjonen brukte feilaktig
`maks(uavkortet_grunnlag_12mnd, uavkortet_grunnlag_36mnd)`.
Versjon 2 deler 36-månedersgrunnlaget på 3 før sammenligningen.
Den endelige T-raden inneholder bare radtype og antall, etter at Popp
endret formatkravet.

CSV-filene inneholder fødselsnummer og ytelsesopplysninger. Ikke legg dem
i Git, lim inn personrader i dokumentasjonen eller skriv dem til logger.
Den genererte filen fikk filrettigheter `600`, slik at bare fileieren kan
lese og skrive den.
