# Regelkjøring: klasser og flyt

Pakke: `opplysninger/.../opplysning/regelkjøring`. Diagrammene viser tilstanden etter at `Regelkjøring` ble delt i
planlegger, regelkjører, opprydding og regelkjøring per prøvingsdato.

`Regelkjøring` er en fasade som itererer prøvingsdatoer. Selve regelkjøringen for én prøvingsdato ligger i
`PrøvingsdatoRegelkjøring`: planlegg, kjør reglene i planen, planlegg på nytt, helt til planen er tom (`Stabilt`).

## Sekvensdiagram: én `evaluer()`

```mermaid
sequenceDiagram
    autonumber
    participant K as Kaller (Behandling)
    participant RK as Regelkjøring
    participant PR as PrøvingsdatoRegelkjøring
    participant DP as Dagsplanlegger
    participant PT as Plantraverserer
    participant PU as Planutkast
    participant R as Regel
    participant RU as Regelkjører
    participant O as Opplysninger
    participant OP as Opprydding
    participant OB as Observers

    K->>RK: evaluer()
    Note over RK: medSpan("regelkjøring.evaluer")

    loop for hver dato i Prøvingsdatoer (stopp etter dag med informasjonsbehov)
        RK->>PR: kjørFor(dato)
        PR->>DP: planlegg()
        DP->>PT: new Plantraverserer(view, produsenter)
        loop for hver ønsket opplysning med produsent
            DP->>PT: planlegg(regel)
            PT->>R: planvalg / relevanteAvhengigheter / erKlarTilKjøring
            PT->>PU: inkluder(regel) eller utsett(regel)
        end
        DP->>PT: plan()
        PT->>PU: ferdigstill()
        PU-->>DP: Produksjonsplan(ekstern, intern)
        DP-->>PR: plan

        loop mens plan.skalKjøres (planleggOgKjør)
            PR->>RU: kjør(plan)
            loop for hver regel i plan
                RU->>R: erKlarTilKjøring(view)?
                RU->>R: lagProdukt(view, dato)
                RU->>O: leggTil(produkt)
                Note over O,RU: view er live, så neste regel ser produktet
            end
            PR->>DP: planlegg()
            Note over PR,DP: Planleggeren er pakket inn i LoopbeskyttetPlanlegger,<br/>som kaster hvis planen er lik forrige. Se klassediagrammet.
        end

        PR->>OP: fjernUtlededeSomIkkeTrengs(dato, stabilt.plan.ekstern)
        Note over OP: Gjør ingenting hvis eksterne regler venter
        OP->>O: fjernHvis(utledet, ikke brukt, tilhører denne dagen)
        PR->>O: markerBehandlet(dato)
        PR-->>RK: Regelkjøringsrapport for dagen
        RK->>OB: evaluert(rapport, alle, aktive)
    end

    RK->>RK: reduce(Regelkjøringsrapport::plus)
    RK->>OB: evaluertPeriode(totalrapport)
    Note over OB: LoggingObserver logger, TracingObserver skriver til span
    RK-->>K: Regelkjøringsrapport
```

## Klassediagram

```mermaid
classDiagram
    direction LR

    class Regelkjøring {
        +evaluer() Regelkjøringsrapport
        +leggTilObservatør(observer)
        -evaluerPrøvingsperiode(prøvingsdatoer)
    }
    class Prøvingsdatoer {
        <<interface>>
        Iterable~LocalDate~
    }
    class Prøvingsperiode
    class Enkeltdager
    class PrøvingsdatoRegelkjøring {
        <<internal>>
        +kjørFor(prøvingsdato) Regelkjøringsrapport
        -kjørTilStabilt(prøvingsdato) Stabilt
        -planleggOgKjør(planlegger, regelkjører) Stabilt
        -rapport(stabilt, prøvingsdato)
    }
    class Planlegger {
        <<interface>>
        +planlegg() Produksjonsplan
    }
    class Dagsplanlegger {
        <<internal>>
        +planlegg() Produksjonsplan
    }
    class LoopbeskyttetPlanlegger {
        <<internal, decorator>>
        forrige
        historikk
        +planlegg() Produksjonsplan
    }
    class PlanKonvergerteIkkeException {
        <<internal>>
        plan
        historikk
    }
    class Loopdiagnostikk {
        <<internal>>
        +rapporter(feil) RegelkjøringLoopException
    }
    class Regelkjører {
        <<internal>>
        +kjør(plan) List~Regel~
    }
    class Opprydding {
        <<internal>>
        +fjernUtlededeSomIkkeTrengs(dato, eksterneRegler)
    }
    class Produksjonsplan {
        <<data>>
        ekstern: Set~Regel~
        intern: List~Regel~
        +skalKjøres
        +trenger
        +informasjonsbehov(opplysninger)
    }
    class Plantraverserer {
        <<internal>>
        +planlegg(regel)
        +plan() Produksjonsplan
    }
    class Planutkast {
        <<internal>>
        +inkluder(regel)
        +utsett(regel)
        +erInkludert(regel)
        +erUtsatt(regel)
        +ferdigstill() Produksjonsplan
    }
    class Forretningsprosess {
        <<interface>>
        +regelsett() List~Regelsett~
        +produsenter(regelverksdato, opplysninger) Map
        +ønsketResultat(opplysninger) Set
        +gjeldendeRegler(regelverksdato) Set
        +kanLeggeTil(opplysninger, type, dato) Boolean
    }
    class Regelsett
    class Regel~T~ {
        +produserer
        +avhengerAv
        +planvalg(opplysninger) Planvalg
        +relevanteAvhengigheter(opplysninger)
        +skalBeregnesPåNytt(opplysninger)
        +erKlarTilKjøring(opplysninger)
        +lagProdukt(opplysninger, dato) Opplysning
    }
    class Ekstern~T~
    class Avhengighetsgraf {
        +nødvendigeOpplysninger(opplysninger, ønsket)
    }
    class Opplysninger {
        +forDato(dato) LesbarOpplysninger
        +leggTil(opplysning)
        +fjernHvis(predikat)
        +markerBehandlet(dato)
        +fjernet()
    }
    class Regelkjøringsrapport {
        kjørteRegler
        mangler
        informasjonsbehov
        fjernet
        prøvingsdato
        +plus(annen)
    }
    class RegelkjøringObserver {
        <<interface>>
        +evaluert(rapport, alle, aktive)
        +evaluertPeriode(rapport)
    }
    class LoggingObserver
    class TracingObserver
    class Avklaringer

    Prøvingsdatoer <|.. Prøvingsperiode
    Prøvingsdatoer <|.. Enkeltdager
    Planlegger <|.. Dagsplanlegger
    Planlegger <|.. LoopbeskyttetPlanlegger
    LoopbeskyttetPlanlegger o-- Planlegger : pakker inn
    Regel <|-- Ekstern
    RegelkjøringObserver <|.. LoggingObserver
    RegelkjøringObserver <|.. TracingObserver
    RegelkjøringObserver <|.. Avklaringer

    Regelkjøring --> Prøvingsdatoer : itererer
    Regelkjøring --> PrøvingsdatoRegelkjøring : én per prøvingsdato
    Regelkjøring --> RegelkjøringObserver : melder
    Regelkjøring ..> Regelkjøringsrapport : slår sammen
    PrøvingsdatoRegelkjøring --> LoopbeskyttetPlanlegger : lager per prøvingsdato
    PrøvingsdatoRegelkjøring --> Regelkjører : lager per prøvingsdato
    PrøvingsdatoRegelkjøring --> Opprydding
    PrøvingsdatoRegelkjøring ..> Loopdiagnostikk : ved loop
    PrøvingsdatoRegelkjøring ..> Regelkjøringsrapport : bygger
    LoopbeskyttetPlanlegger ..> PlanKonvergerteIkkeException : kaster
    Dagsplanlegger --> Forretningsprosess : produsenter, ønsket
    Dagsplanlegger ..> Plantraverserer : oppretter
    Plantraverserer --> Planutkast : inkluder / utsett
    Plantraverserer ..> Regel : stiller spørsmål
    Planutkast ..> Produksjonsplan : ferdigstill
    Regelkjører ..> Regel : erKlarTilKjøring / lagProdukt
    Regelkjører --> Opplysninger : leggTil (legger til produkter)
    Opprydding --> Avhengighetsgraf
    Opprydding --> Forretningsprosess : ønsketResultat
    Opprydding --> Opplysninger : fjernHvis (fjerner utledet)
    Forretningsprosess --> Regelsett
    Regelsett --> Regel
```

`Regel` kjenner ikke lenger planleggingen. `Plantraverserer` eier traverseringen, og `Regel` svarer på spørsmål gjennom tre kroker (`planvalg`, `relevanteAvhengigheter`, `skalBeregnesPåNytt`) i tillegg til `erKlarTilKjøring`.

## Planlegging: avgjørelse per regel

```mermaid
flowchart TD
    A["Plantraverserer.planlegg(regel)"] --> P{"regel.planvalg"}
    P -- INKLUDER --> I["inkluder(regel)"]
    P -- UTELAT --> Z[Ferdig]
    P -- TRAVERSER --> B{"Allerede besøkt?"}
    B -- ja --> Z[Ferdig]
    B -- nei --> C{"Finnes produktet i opplysningene?"}
    C -- nei --> D["Planlegg relevanteAvhengigheter først"]
    D --> E{"Noen avhengighet utsatt?"}
    E -- ja --> U["utsett(regel)"]
    E -- nei --> F{"regel.erKlarTilKjøring?"}
    F -- ja --> I["inkluder(regel)"]
    F -- nei --> U
    C -- "ja, utledet av noe" --> G["Planlegg avhengigheter først"]
    G --> H{"Noen avhengighet utsatt?"}
    H -- ja --> U
    H -- nei --> J{"Utdatert? (annet grunnlag, eller intern oppstrøms inkludert og ikke KUN_SISTE)"}
    J -- nei --> Z
    J -- ja --> K{"skalBeregnesPåNytt og erKlarTilKjøring?"}
    K -- ja --> I
    K -- nei --> Z
    C -- "ja, ikke utledet (saksbehandler/hendelse)" --> Z
```

`Planutkast.erUtsatt` regner også en planlagt `Ekstern`-regel som utsatt, siden den må besvares utenfra før
avhengige regler kan kjøres.

## Ansvar per klasse («forstår hvordan …»)

| Klasse | Forstår hvordan … | Snakker med |
|---|---|---|
| **Regelkjøring** | gå gjennom prøvingsdatoene, stoppe etter første dag med informasjonsbehov, slå sammen rapportene og melde til observers | `Prøvingsdatoer`, `PrøvingsdatoRegelkjøring`, observers |
| **PrøvingsdatoRegelkjøring** | bringe én prøvingsdato til en stabil tilstand: planlegg og kjør til planen er tom, rydd opp, marker behandlet og lag rapport | `LoopbeskyttetPlanlegger`, `Regelkjører`, `Opprydding`, `Loopdiagnostikk`, `Opplysninger` |
| **Planlegger** (`Dagsplanlegger`) | lage en `Produksjonsplan` for én prøvingsdato fra det som ønskes og det som finnes nå | `Forretningsprosess`, `Plantraverserer` |
| **LoopbeskyttetPlanlegger** | oppdage at planleggingen ikke konvergerer (samme interne plan to ganger på rad) og si fra med `PlanKonvergerteIkkeException` | `Planlegger` |
| **Loopdiagnostikk** | forklare hvorfor planen ikke konvergerer: span-event og feilmelding med hva som finnes for hver regel | `Opplysninger`, `Span` |
| **Regelkjører** | kjøre reglene i en plan, én om gangen, og legge produktene i opplysningene | `Regel`, `Opplysninger` |
| **Opprydding** | avgjøre hvilke utledede opplysninger som ikke lenger trengs for ønsket resultat, og fjerne dem | `Avhengighetsgraf`, `Forretningsprosess`, `Opplysninger` |
| **Produksjonsplan** | si hvilke regler som skal kjøres nå, hvilke som venter på utsiden, hva som mangler og hvilket informasjonsbehov det gir | – (ren data) |
| **Plantraverserer** | traversere regelgrafen fra ønsket resultat, planlegge oppstrøms først og avgjøre inkluder/utsett per regel | `Regel`, `Planutkast`, `LesbarOpplysninger` |
| **Planutkast** | samle inkluderte og utsatte regler (med bevart rekkefølge) mens traverseringen pågår | `Plantraverserer` |
| **Regel** | regne ut sitt produkt, si hva den avhenger av, og svare på planleggingsspørsmål (`planvalg`, `relevanteAvhengigheter`, `skalBeregnesPåNytt`, `erKlarTilKjøring`) | `LesbarOpplysninger` |
| **Avhengighetsgraf** | finne alle opplysningstyper som trengs for et ønsket resultat | `Regel`, `Opplysninger` |
| **Forretningsprosess** | si hvilke regelsett og regler som gjelder, hva som ønskes, og om en opplysning kan legges til (`kanLeggeTil`) | `Regelsett`, `Opplysninger` |

## Gjenstår

1. **`HvisSannMedResultat` og avhengigheter.** Planleggingen bruker bare `sjekk` og valgt gren når produktet mangler, men
   `Utledning`, gyldighetsperiode, Faktum/Hypotese og `sammeGrunnlag` bruker alle tre. Den uvalgte grenen kan derfor lekke
   inn. Skriv karakteriseringstester, og vurder «effektive avhengigheter». Pass på lagrede `Utledning`.
2. **Navn:** `Avhengighetsgraf` → `Regelgraf`, feltet `prøvingsperiode` → `prøvingsdatoer`, og `Produksjonsplan` → `Regelplan`. `Regelkjøringsrapport` er også uavklart.
3. **`Opprydding`** kan i neste omgang kalle `Forretningsprosess` direkte uten å gå via dagsevalueringen, og på sikt
   trekkes helt ut av regelkjøringen.

## Sluttbilde

```mermaid
flowchart LR
    RK[Regelkjøring] --> PR[PrøvingsdatoRegelkjøring]
    PR --> LP[LoopbeskyttetPlanlegger]
    LP --> DP[Dagsplanlegger]
    PR --> LD[Loopdiagnostikk]
    PR --> RU[Regelkjører]
    DP --> PT[Plantraverserer]
    PT --> PU[Planutkast]
    PT --> RE[Regel]
    RU --> RE
    PR --> OP[Opprydding]
    OP --> AG[Avhengighetsgraf]
    RK --> OB[Observers]
```

