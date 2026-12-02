CREATE INDEX IF NOT EXISTS melding_ubehandlet_idx
    ON melding (lest_dato)
    WHERE behandlet_tidspunkt IS NULL;
