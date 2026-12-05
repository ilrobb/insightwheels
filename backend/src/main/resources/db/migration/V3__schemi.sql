-- =====================================================================
-- V3__schemi.sql  -  Divide le tabelle in tre schemi PostgreSQL
-- =====================================================================
--   f1  -> dati sportivi presi dalle API (RaceHooks, API-Sports)
--   app -> dati del sito (utenti, articoli, commenti)
--   ops -> controllo e manutenzione (audit, log dei job, dizionario errori)
--
-- ALTER TABLE ... SET SCHEMA sposta la tabella con tutto quello che le
-- appartiene: dati, indici, vincoli, colonne identity e chiavi esterne
-- (anche quelle che puntano da uno schema all'altro).
--
-- flyway_schema_history resta in "public": è la tabella in cui Flyway
-- annota le migrazioni già eseguite, e non va spostata durante una migrazione.
-- =====================================================================

CREATE SCHEMA f1;
CREATE SCHEMA app;
CREATE SCHEMA ops;

COMMENT ON SCHEMA f1  IS 'Dati sportivi importati dalle API (RaceHooks, API-Sports)';
COMMENT ON SCHEMA app IS 'Dati del sito: utenti, articoli, commenti';
COMMENT ON SCHEMA ops IS 'Controllo e manutenzione: audit, log dei job, dizionario errori';


-- ---------------------------------------------------------------------
-- f1: dati sportivi
-- ---------------------------------------------------------------------
ALTER TABLE public.grand_prix        SET SCHEMA f1;
ALTER TABLE public.circuit           SET SCHEMA f1;
ALTER TABLE public.team              SET SCHEMA f1;
ALTER TABLE public.driver            SET SCHEMA f1;
ALTER TABLE public.race              SET SCHEMA f1;
ALTER TABLE public.race_result       SET SCHEMA f1;
ALTER TABLE public.qualifying_result SET SCHEMA f1;
ALTER TABLE public.pit_stop          SET SCHEMA f1;
ALTER TABLE public.driver_standing   SET SCHEMA f1;
ALTER TABLE public.team_standing     SET SCHEMA f1;


-- ---------------------------------------------------------------------
-- app: sito
-- ---------------------------------------------------------------------
ALTER TABLE public.app_user SET SCHEMA app;
ALTER TABLE public.article  SET SCHEMA app;
ALTER TABLE public.comment  SET SCHEMA app;


-- ---------------------------------------------------------------------
-- ops: controllo
-- ---------------------------------------------------------------------
ALTER TABLE public.error_code        SET SCHEMA ops;
ALTER TABLE public.job_log           SET SCHEMA ops;
ALTER TABLE public.audit_log         SET SCHEMA ops;
ALTER TABLE public.audit_log_history SET SCHEMA ops;

ALTER PROCEDURE public.archive_audit_log() SET SCHEMA ops;


-- ---------------------------------------------------------------------
-- Procedura di archiviazione: ricreata con i nomi COMPLETI (ops.tabella).
-- ---------------------------------------------------------------------
-- PostgreSQL risolve i nomi delle tabelle dentro una procedura solo quando
-- la esegue, cercandoli nel "search_path" (di solito solo "public").
-- Dopo lo spostamento "audit_log" senza schema non verrebbe più trovata,
-- quindi ogni tabella va scritta come ops.audit_log, ops.job_log, ecc.
-- La logica è identica a quella della V2.
-- Da ora il backend la lancia con:   CALL ops.archive_audit_log();
CREATE OR REPLACE PROCEDURE ops.archive_audit_log()
LANGUAGE plpgsql
AS $$
DECLARE
    v_job_name  CONSTANT VARCHAR := 'archive_audit_log';
    v_started   TIMESTAMPTZ := clock_timestamp();
    v_limit     TIMESTAMPTZ := now() - INTERVAL '1 year';
    v_to_move   INTEGER := 0;
    v_copied    INTEGER := 0;
    v_checked   INTEGER := 0;
    v_deleted   INTEGER := 0;
    v_status    VARCHAR(10) := 'OK';
    v_error     VARCHAR(50);
    v_details   TEXT;
    v_exc_code  TEXT;
BEGIN
    BEGIN
        -- 1) CONTROLLA
        SELECT count(*) INTO v_to_move
        FROM ops.audit_log
        WHERE created_at < v_limit;

        IF v_to_move > 0 THEN
            -- 2) CREA
            INSERT INTO ops.audit_log_history
                (id, user_id, user_email, action, entity_type, entity_id, details, created_at, archived_at)
            SELECT id, user_id, user_email, action, entity_type, entity_id, details, created_at, v_started
            FROM ops.audit_log
            WHERE created_at < v_limit;
            GET DIAGNOSTICS v_copied = ROW_COUNT;

            -- 3) RICONTROLLA
            SELECT count(*) INTO v_checked
            FROM ops.audit_log a
            JOIN ops.audit_log_history h ON h.id = a.id
            WHERE a.created_at < v_limit;

            IF v_copied <> v_to_move OR v_checked <> v_to_move THEN
                RAISE EXCEPTION 'Da spostare %, copiate %, trovate nell''archivio %',
                                v_to_move, v_copied, v_checked
                      USING DETAIL = 'AUDIT_ARCHIVE_COPY_MISMATCH';
            END IF;

            -- 4) CANCELLA
            DELETE FROM ops.audit_log WHERE created_at < v_limit;
            GET DIAGNOSTICS v_deleted = ROW_COUNT;

            IF v_deleted <> v_to_move THEN
                RAISE EXCEPTION 'Copiate %, cancellate %', v_to_move, v_deleted
                      USING DETAIL = 'AUDIT_ARCHIVE_DELETE_MISMATCH';
            END IF;
        END IF;

        v_details := format('Righe archiviate: %s (create prima del %s)', v_to_move, v_limit);

    EXCEPTION WHEN OTHERS THEN
        GET STACKED DIAGNOSTICS v_exc_code = PG_EXCEPTION_DETAIL;
        v_status  := 'KO';
        v_details := SQLERRM;
        IF EXISTS (SELECT 1 FROM ops.error_code WHERE code = v_exc_code) THEN
            v_error := v_exc_code;
        ELSE
            v_error := 'UNEXPECTED_ERROR';
        END IF;
        v_to_move := 0;
    END;

    INSERT INTO ops.job_log (job_name, started_at, ended_at, status, error_code, details, rows_processed)
    VALUES (v_job_name, v_started, clock_timestamp(), v_status, v_error, v_details, v_to_move);
END;
$$;
