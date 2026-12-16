package no.nav.dagpenger.opplysning.regel

// Hvordan en regel planlegges i forhold til regelgrafen
internal enum class Planvalg {
    // Planlegges alltid, uten å se på avhengighetene
    INKLUDER,

    // Planlegges aldri
    UTELAT,

    // Planlegges ut fra avhengighetene og eksisterende produkt
    TRAVERSER,
}
