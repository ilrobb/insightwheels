-- =====================================================================
-- V2__audit_e_job.sql  -  Audit delle azioni, log dei job, dizionario errori
-- =====================================================================
-- Contenuto:
--  1. error_code         dizionario dei messaggi di errore (scritto dallo sviluppatore)
--  2. job_log            una riga per ogni esecuzione di un job (DB o backend)
--  3. audit_log          chi ha fatto cosa (login e creazioni/modifiche/cancellazioni)
--  4. audit_log_history  archivio delle righe di audit più vecchie di un anno
--  5. article.updated_by chi ha modificato un articolo per ultimo
--  6. archive_audit_log  procedura che sposta l'audit vecchio nell'archivio
-- =====================================================================


-- ---------------------------------------------------------------------
-- 1. DIZIONARIO DEGLI ERRORI
-- ---------------------------------------------------------------------
-- Ogni errore "previsto" ha un codice stabile e un messaggio leggibile.
-- I job scrivono in job_log SOLO il codice (più i dettagli tecnici);
-- il testo per l'admin (email, dashboard) si prende da qui.
-- Per aggiungere un codice: INSERT in una nuova migrazione (V3__..., ecc.).
CREATE TABLE error_code (
    code        VARCHAR(50)  PRIMARY KEY,           -- es. AUDIT_ARCHIVE_COPY_MISMATCH
    severity    VARCHAR(10)  NOT NULL
                CHECK (severity IN ('WARNING', 'ERROR', 'CRITICAL')),
    message     VARCHAR(500) NOT NULL,              -- cosa è successo (per l'admin)
    hint        VARCHAR(500)                        -- cosa fare
);

INSERT INTO error_code (code, severity, message, hint) VALUES
    ('UNEXPECTED_ERROR', 'ERROR',
     'Errore imprevisto durante l''esecuzione del job.',
     'Leggere i dettagli tecnici in job_log e i log del backend.'),
    ('AUDIT_ARCHIVE_COPY_MISMATCH', 'CRITICAL',
     'Archiviazione audit: le righe copiate nello storico non corrispondono a quelle da spostare.',
     'Nessuna riga è stata cancellata (operazione annullata). Controllare audit_log e audit_log_history.'),
    ('AUDIT_ARCHIVE_DELETE_MISMATCH', 'CRITICAL',
     'Archiviazione audit: le righe cancellate da audit_log non corrispondono a quelle copiate.',
     'L''operazione è stata annullata. Controllare se qualcuno modifica audit_log durante il job.'),
    ('SYNC_API_UNAVAILABLE', 'ERROR',
     'Sincronizzazione dati F1: l''API esterna non risponde o ha restituito un errore.',
     'Verificare lo stato di RaceHooks / API-Sports; il job riproverà alla prossima esecuzione.'),
    ('SYNC_RATE_LIMIT', 'WARNING',
     'Sincronizzazione dati F1: superato il limite di richieste dell''API esterna.',
     'Il job riprenderà alla prossima esecuzione; se succede spesso, rallentare le chiamate.'),
    ('SYNC_INVALID_DATA', 'ERROR',
     'Sincronizzazione dati F1: l''API ha restituito dati non validi o incompleti.',
     'Confrontare la risposta dell''API con i campioni salvati e aggiornare il codice di import.');


-- ---------------------------------------------------------------------
-- 2. LOG DEI JOB
-- ---------------------------------------------------------------------
-- Una riga per ogni esecuzione. La scrivono sia le procedure sul DB sia
-- i job del backend (es. sincronizzazione RaceHooks).
--  * error_code -> QUALE errore (collegato al dizionario, NULL se OK)
--  * details    -> il dettaglio tecnico di QUESTA esecuzione
--                  (es. "Da spostare 120, copiate 118" o il messaggio di PostgreSQL)
--  * notified_at -> quando l'email agli admin è partita (NULL = ancora da avvisare),
--                  così il controllo ogni 15 minuti non rimanda la stessa email.
CREATE TABLE job_log (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    job_name        VARCHAR(100) NOT NULL,
    started_at      TIMESTAMPTZ  NOT NULL,
    ended_at        TIMESTAMPTZ,
    status          VARCHAR(10)  NOT NULL CHECK (status IN ('OK', 'KO')),
    error_code      VARCHAR(50)  REFERENCES error_code (code),
    details         TEXT,
    rows_processed  INTEGER,
    notified_at     TIMESTAMPTZ,
    -- Regola: un KO ha sempre un codice di errore, un OK non ne ha.
    CONSTRAINT ck_job_log_error CHECK (
        (status = 'OK' AND error_code IS NULL) OR
        (status = 'KO' AND error_code IS NOT NULL)
    )
);

CREATE INDEX idx_job_log_name_started ON job_log (job_name, started_at DESC);
-- Indice "parziale": contiene solo i KO non ancora notificati, quindi la
-- query del controllo ogni 15 minuti resta velocissima anche con anni di log.
CREATE INDEX idx_job_log_ko_to_notify ON job_log (started_at)
    WHERE status = 'KO' AND notified_at IS NULL;


-- ---------------------------------------------------------------------
-- 3. AUDIT
-- ---------------------------------------------------------------------
-- Si registrano login (anche falliti) e creazioni/modifiche/cancellazioni.
-- Le letture NO, altrimenti la tabella si riempie senza dare informazioni utili.
CREATE TABLE audit_log (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id     BIGINT       REFERENCES app_user (id) ON DELETE SET NULL,  -- NULL = sistema / anonimo
    user_email  VARCHAR(255),          -- copia: resta leggibile anche se l'utente viene cancellato
    action      VARCHAR(50)  NOT NULL, -- es. LOGIN, LOGIN_FAILED, ARTICLE_CREATED, USER_ROLE_CHANGED
    entity_type VARCHAR(50),           -- es. ARTICLE, COMMENT, APP_USER
    entity_id   BIGINT,
    details     JSONB,                 -- es. {"from": "USER", "to": "JOURNALIST"}
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_audit_created ON audit_log (created_at);          -- usato dall'archiviazione
CREATE INDEX idx_audit_user    ON audit_log (user_id, created_at DESC);
CREATE INDEX idx_audit_entity  ON audit_log (entity_type, entity_id);


-- ---------------------------------------------------------------------
-- 4. ARCHIVIO DELL'AUDIT
-- ---------------------------------------------------------------------
-- Stesse colonne di audit_log, ma:
--  * id NON è autoincrementale: conserva l'id originale della riga;
--  * niente chiave esterna su user_id: l'archivio non deve bloccare
--    né dipendere da modifiche future agli utenti;
--  * archived_at = quando la riga è stata spostata qui.
CREATE TABLE audit_log_history (
    id          BIGINT       PRIMARY KEY,
    user_id     BIGINT,
    user_email  VARCHAR(255),
    action      VARCHAR(50)  NOT NULL,
    entity_type VARCHAR(50),
    entity_id   BIGINT,
    details     JSONB,
    created_at  TIMESTAMPTZ  NOT NULL,
    archived_at TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_audit_history_created ON audit_log_history (created_at);


-- ---------------------------------------------------------------------
-- 5. CHI HA MODIFICATO UN ARTICOLO PER ULTIMO
-- ---------------------------------------------------------------------
ALTER TABLE article ADD COLUMN updated_by BIGINT REFERENCES app_user (id);


-- ---------------------------------------------------------------------
-- 6. PROCEDURA DI ARCHIVIAZIONE
-- ---------------------------------------------------------------------
-- Sposta in audit_log_history le righe di audit_log più vecchie di un anno.
-- La lancia il backend ogni notte alle 02:00 con:   CALL archive_audit_log();
--
-- Passi: 1) conta  2) copia  3) ricontrolla  4) cancella.
-- Tutto il lavoro sta in un blocco BEGIN ... EXCEPTION: se un passo fallisce,
-- PostgreSQL annulla SOLO quel blocco (nessuna riga persa o duplicata), poi
-- la riga KO in job_log viene scritta FUORI dal blocco, quindi resta salvata.
--
-- Per segnalare un errore "previsto" si usa RAISE ... USING DETAIL = '<codice>':
-- nel gestore il codice si recupera con PG_EXCEPTION_DETAIL.
CREATE OR REPLACE PROCEDURE archive_audit_log()
LANGUAGE plpgsql
AS $$
DECLARE
    v_job_name  CONSTANT VARCHAR := 'archive_audit_log';
    v_started   TIMESTAMPTZ := clock_timestamp();
    v_limit     TIMESTAMPTZ := now() - INTERVAL '1 year';  -- calcolato UNA volta sola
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
        -- 1) CONTROLLA: quante righe vanno spostate?
        SELECT count(*) INTO v_to_move
        FROM audit_log
        WHERE created_at < v_limit;

        IF v_to_move > 0 THEN
            -- 2) CREA: copia nell'archivio
            INSERT INTO audit_log_history
                (id, user_id, user_email, action, entity_type, entity_id, details, created_at, archived_at)
            SELECT id, user_id, user_email, action, entity_type, entity_id, details, created_at, v_started
            FROM audit_log
            WHERE created_at < v_limit;
            GET DIAGNOSTICS v_copied = ROW_COUNT;

            -- 3) RICONTROLLA: ogni riga da spostare deve essere davvero nell'archivio
            SELECT count(*) INTO v_checked
            FROM audit_log a
            JOIN audit_log_history h ON h.id = a.id
            WHERE a.created_at < v_limit;

            IF v_copied <> v_to_move OR v_checked <> v_to_move THEN
                RAISE EXCEPTION 'Da spostare %, copiate %, trovate nell''archivio %',
                                v_to_move, v_copied, v_checked
                      USING DETAIL = 'AUDIT_ARCHIVE_COPY_MISMATCH';
            END IF;

            -- 4) CANCELLA da audit_log
            DELETE FROM audit_log WHERE created_at < v_limit;
            GET DIAGNOSTICS v_deleted = ROW_COUNT;

            IF v_deleted <> v_to_move THEN
                RAISE EXCEPTION 'Copiate %, cancellate %', v_to_move, v_deleted
                      USING DETAIL = 'AUDIT_ARCHIVE_DELETE_MISMATCH';
            END IF;
        END IF;

        v_details := format('Righe archiviate: %s (create prima del %s)', v_to_move, v_limit);

    EXCEPTION WHEN OTHERS THEN
        -- Qui le modifiche del blocco sopra sono GIÀ state annullate.
        GET STACKED DIAGNOSTICS v_exc_code = PG_EXCEPTION_DETAIL;
        v_status  := 'KO';
        v_details := SQLERRM;
        -- Se il codice è nel dizionario lo uso, altrimenti è un errore imprevisto.
        IF EXISTS (SELECT 1 FROM error_code WHERE code = v_exc_code) THEN
            v_error := v_exc_code;
        ELSE
            v_error := 'UNEXPECTED_ERROR';
        END IF;
        v_to_move := 0;
    END;

    INSERT INTO job_log (job_name, started_at, ended_at, status, error_code, details, rows_processed)
    VALUES (v_job_name, v_started, clock_timestamp(), v_status, v_error, v_details, v_to_move);
END;
$$;
