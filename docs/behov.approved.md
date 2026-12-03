# Dokumentasjon på behov for opplysninger

Dette er opplysninger som blir innhentet som en del av dagpengebehandlingen. De publiseres som behov på rapiden.

|Behov|Beskrivelse|Logisk datatype|Datatype|Utgåtte behov | 
|---|---|---|---|---|
|AndreØkonomiskeYtelser | Har krav på lønn fra arbeidsgiver | Boolsk|boolean|
|BarnetilleggV2 | Barn fra register/søknad/saksbehandler | BarnDatatype|BarnListe|Barnetillegg
|BostedslandErNorge | Bostedsland er Norge | Boolsk|boolean|
|ErUtestengt | Bruker er utestengt fra dagpenger | Boolsk|boolean|
|Foreldrepenger | Foreldrepenger etter lovens kapittel 14 | Boolsk|boolean|
|Fødselsdato | Fødselsdato | Dato|LocalDate|
|HelseTilAlleTyperJobb | Kan ta alle typer arbeid | Boolsk|boolean|
|Inntekt | Inntektsopplysninger | InntektDataType|Inntekt|
|KanJobbeDeltid | Kan jobbe heltid og deltid | Boolsk|boolean|
|KanJobbeHvorSomHelst | Kan jobbe i hele Norge | Boolsk|boolean|
|Lønnsgaranti | Forskutterte lønnsgarantimidler i form av dagpenger | Boolsk|boolean|
|Omsorgspenger | Omsorgspenger etter lovens kapittel 9 | Boolsk|boolean|
|OppgittAndreYtelserUtenforNav | Oppgitt andre ytelser utenfor NAV i søknaden | Boolsk|boolean|
|Opplæringspenger | Opplæringspenger etter lovens kapittel 9 | Boolsk|boolean|
|Ordinær | Har rett til ordinære dagpenger gjennom arbeidsforhold | Boolsk|boolean|
|Permittert | Skal permittering vurderes | Boolsk|boolean|
|PermittertFiskeforedling | Skal permittert fra fiskeindustrien vurderes | Boolsk|boolean|
|Pleiepenger | Pleiepenger etter lovens kapittel 9 | Boolsk|boolean|
|RegistrertSomArbeidssøker | Registrert som arbeidssøker | Boolsk|boolean|
|Sanksjon | Bruker oppgir selvforskyldt arbeidsløshet | Boolsk|boolean|
|Svangerskapspenger | Svangerskapspenger etter lovens kapittel 14 | Boolsk|boolean|
|Sykepenger | Sykepenger etter lovens kapittel 8 | Boolsk|boolean|
|TarUtdanningEllerOpplæring | Brukeren er under utdanning eller opplæring | Boolsk|boolean|
|Uføre | Uføretrygd etter lovens kapittel 12 | Boolsk|boolean|
|Verneplikt | Bruker har oppgitt verneplikt i søknaden | Boolsk|boolean|
|VilligTilÅBytteYrke | Villig til å bytte yrke | Boolsk|boolean|
|ØnskerDagpengerFraDato | Ønsker dagpenger fra dato | Dato|LocalDate|
|ØnsketArbeidstid | Ønsket arbeidstid | Desimaltall|double|