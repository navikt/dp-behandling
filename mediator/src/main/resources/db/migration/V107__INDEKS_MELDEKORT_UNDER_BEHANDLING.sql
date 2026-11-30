CREATE INDEX IF NOT EXISTS meldekort_under_behandling_idx
    ON meldekort (ident)
    WHERE behandling_startet IS NOT NULL
      AND behandling_ferdig IS NULL;
