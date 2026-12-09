-- =====================================================================
-- V4__race_laps_e_circuit_info.sql  -  Dati in più per gare e circuiti
-- =====================================================================
-- Da RaceHooks (calendario /{season}/races):
--   race.laps, race.distance_km       -> cambiano da una gara all'altra
--   circuit.type, circuit.direction   -> caratteristiche del circuito
-- Da API-Sports (/circuits), riempite più avanti dalla sua sync:
--   capienza, anno di apertura, primo GP, record sul giro
--
-- Tutte le colonne sono facoltative (niente NOT NULL): le righe già
-- presenti non hanno questi valori, e non tutte le API li danno sempre.
-- =====================================================================


-- ---------------------------------------------------------------------
-- race
-- ---------------------------------------------------------------------
ALTER TABLE f1.race ADD COLUMN laps        INTEGER;          -- giri previsti, es. 58
ALTER TABLE f1.race ADD COLUMN distance_km NUMERIC(7, 3);    -- es. 306.124

COMMENT ON COLUMN f1.race.laps IS 'Giri previsti della gara (quelli fatti da ogni pilota sono in race_result.laps)';


-- ---------------------------------------------------------------------
-- circuit
-- ---------------------------------------------------------------------
-- Niente CHECK sui valori: se RaceHooks ne introduce uno nuovo,
-- la sync non deve fallire per questo.
ALTER TABLE f1.circuit ADD COLUMN type      VARCHAR(20);     -- race (permanente), street (cittadino), road (stradale)
ALTER TABLE f1.circuit ADD COLUMN direction VARCHAR(20);     -- clockwise, anti-clockwise

ALTER TABLE f1.circuit ADD COLUMN capacity         INTEGER;  -- spettatori, es. 80000
ALTER TABLE f1.circuit ADD COLUMN opened_year      INTEGER;  -- es. 1953
ALTER TABLE f1.circuit ADD COLUMN first_grand_prix INTEGER;  -- anno del primo GP di F1, es. 1996

-- Record sul giro. Il pilota è un testo e NON una chiave esterna verso driver:
-- molti record sono di piloti precedenti al 2020, che nel nostro DB non ci sono.
ALTER TABLE f1.circuit ADD COLUMN lap_record_ms     INTEGER;      -- "1:19.813" -> 79813
ALTER TABLE f1.circuit ADD COLUMN lap_record_driver VARCHAR(100); -- es. Charles Leclerc
ALTER TABLE f1.circuit ADD COLUMN lap_record_year   INTEGER;      -- es. 2024
