# § 4-19 Verneplikt

## Regeltre

```mermaid
graph RL
  A["Bruker har oppgitt verneplikt i søknaden"] -->|"Ekstern"| B["søknadId"]
  C["Bruker har valgt vernepliktsregler fremfor ordinære dagpengeregler"] -->|"EnAv"| D["Grunnlaget for verneplikt er høyere enn dagpengegrunnlaget"]
  E["Oppfyller kravet til verneplikt"] -->|"ErSann"| A["Bruker har oppgitt verneplikt i søknaden"]
```

## Akseptansetester

```gherkin
#language: no
@dokumentasjon @regel-verneplikt
Egenskap: § 4-19 Verneplikt

  Scenariomal: Søker oppfyller kravet til verneplikt når hen har oppgitt verneplikt i søknaden
    Gitt at søker har "<søkt>" om dagpenger under verneplikt
    Så skal søker få "<utfall>" av verneplikt
  Eksempler:
    | søkt | utfall |
    | Ja   | Ja     |
    | Nei  | Nei    |

  Scenariomal: Søker velger vernepliktsregler når grunnlaget for verneplikt er gunstigst
    Gitt at søker har "Ja" om dagpenger under verneplikt
    Og at grunnlaget for verneplikt er "<gunstigst>" sammenlignet med dagpengegrunnlaget
    Så skal søker ha valgt vernepliktsregler "<valgt>"
  Eksempler:
    | gunstigst | valgt |
    | Ja        | Ja    |
    | Nei       | Nei   |
``` 