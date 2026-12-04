-- =====================================================================
-- V1__schema.sql  -  Schema iniziale di InsightWheels (PostgreSQL)
-- =====================================================================
-- Flyway esegue questo file UNA volta sola, al primo avvio del backend.
-- Da quel momento NON va più modificato: ogni cambiamento allo schema
-- si fa con un nuovo file (V2__..., V3__...).
--
-- Convenzioni usate in tutto il file:
--  * Chiave primaria: "id BIGINT GENERATED ALWAYS AS IDENTITY"
--    (lo standard SQL per l'autoincremento; in JPA corrisponde a
--    @GeneratedValue(strategy = GenerationType.IDENTITY) con campo Long).
--  * Gli id delle API esterne stanno in colonne UNIQUE separate
--    (racehooks_id, api_sports_id): i job li usano per capire se una riga
--    esiste già (aggiorna) oppure no (inserisci).
--  * Numeri interi come INTEGER e non SMALLINT: con ddl-auto=validate
--    Hibernate controlla i tipi, e un campo Java Integer vuole INTEGER.
--  * Tempi di gara in MILLISECONDI (INTEGER): si ordinano e confrontano
--    facilmente; il frontend li formatta come "1:25.407".
--  * Punti come NUMERIC (in Java BigDecimal): esistono i mezzi punti.
--  * Date e ore con fuso: TIMESTAMPTZ (in Java Instant o OffsetDateTime).
--  * Valori "a scelta fissa" (ruolo, sessione...) come VARCHAR + CHECK:
--    in Java sono enum con @Enumerated(EnumType.STRING).
-- =====================================================================


-- ---------------------------------------------------------------------
-- DATI F1 (riempiti dai job pianificati)
-- ---------------------------------------------------------------------

-- Gran Premio: il nome "ufficiale" che mostriamo, in italiano.
-- Una riga per GP, valida per tutti gli anni (es. "GP d'Italia").
-- api_name è il nome che arriva da RaceHooks ("Italian Grand Prix"):
-- il job lo usa per trovare il GP giusto. Se il GP è nuovo, il job lo
-- crea con name = api_name e la traduzione si corregge a mano dopo.
CREATE TABLE grand_prix (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    api_name    VARCHAR(100) NOT NULL UNIQUE,
    name        VARCHAR(100) NOT NULL,
    country     VARCHAR(100)
);

-- Circuito: il tracciato fisico (dove si corre davvero).
CREATE TABLE circuit (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    racehooks_id    VARCHAR(50)  NOT NULL UNIQUE,   -- es. "monza"
    api_sports_id   INTEGER      UNIQUE,            -- abbinato a mano, può mancare
    name            VARCHAR(150) NOT NULL,
    locality        VARCHAR(100),
    country         VARCHAR(100),
    latitude        NUMERIC(9, 6),
    longitude       NUMERIC(9, 6),
    length_km       NUMERIC(6, 3),
    turns           INTEGER,
    image_url       VARCHAR(500)                    -- da API-Sports
);

-- Team (costruttore).
CREATE TABLE team (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    racehooks_id    VARCHAR(50)  NOT NULL UNIQUE,   -- es. "ferrari"
    api_sports_id   INTEGER      UNIQUE,
    name            VARCHAR(100) NOT NULL,
    nationality     VARCHAR(100),
    logo_url        VARCHAR(500)
);

-- Pilota.
CREATE TABLE driver (
    id                  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    racehooks_id        VARCHAR(50)  NOT NULL UNIQUE,   -- es. "leclerc-charles"
    api_sports_id       INTEGER      UNIQUE,
    first_name          VARCHAR(50)  NOT NULL,
    last_name           VARCHAR(50)  NOT NULL,
    code                VARCHAR(3),                     -- es. "LEC" (i piloti vecchi possono non averlo)
    permanent_number    INTEGER,
    nationality         VARCHAR(100),
    birth_date          DATE,
    image_url           VARCHAR(500)
);

-- Gara: un evento del calendario.
-- grand_prix_id = quale GP è (il nome), circuit_id = dove si è corso.
-- Così "2026 · GP del Bahrein · Circuito di Sepang" si ottiene con due JOIN.
CREATE TABLE race (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    season          INTEGER NOT NULL,
    round           INTEGER NOT NULL,
    grand_prix_id   BIGINT  NOT NULL REFERENCES grand_prix (id),
    circuit_id      BIGINT  NOT NULL REFERENCES circuit (id),
    race_date       DATE    NOT NULL,
    race_time       TIME,                           -- orario di partenza UTC, se noto
    CONSTRAINT uq_race_season_round UNIQUE (season, round)
);

-- Risultato di un pilota in una gara (RACE) o in una sprint (SPRINT).
-- Contiene anche il suo giro più veloce: per questo non serve una
-- tabella fastest_lap. E pilota + team + stagione (via race) dicono già
-- per chi correva: per questo non serve una tabella driver_season.
CREATE TABLE race_result (
    id                  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    race_id             BIGINT       NOT NULL REFERENCES race (id) ON DELETE CASCADE,
    driver_id           BIGINT       NOT NULL REFERENCES driver (id),
    team_id             BIGINT       NOT NULL REFERENCES team (id),
    session             VARCHAR(10)  NOT NULL CHECK (session IN ('RACE', 'SPRINT')),
    position            INTEGER,                    -- NULL se ritirato / squalificato
    position_text       VARCHAR(5)   NOT NULL,      -- "1", "2"... oppure "R" (ritirato), "D", "W"...
    grid                INTEGER,                    -- posizione in griglia (0 = partito dai box)
    points              NUMERIC(5, 2) NOT NULL DEFAULT 0,
    laps                INTEGER,
    status              VARCHAR(50),                -- "Finished", "DNF", "+1 Lap"...
    time_ms             INTEGER,                    -- tempo totale, solo per chi ha finito
    fastest_lap_number  INTEGER,                    -- in quale giro ha fatto il suo giro migliore
    fastest_lap_ms      INTEGER,                    -- durata di quel giro
    CONSTRAINT uq_result_race_session_driver UNIQUE (race_id, session, driver_id)
);

-- Qualifiche (Q1, Q2, Q3). Chi esce in Q1 ha q2_ms e q3_ms a NULL.
CREATE TABLE qualifying_result (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    race_id     BIGINT  NOT NULL REFERENCES race (id) ON DELETE CASCADE,
    driver_id   BIGINT  NOT NULL REFERENCES driver (id),
    team_id     BIGINT  NOT NULL REFERENCES team (id),
    position    INTEGER,
    q1_ms       INTEGER,
    q2_ms       INTEGER,
    q3_ms       INTEGER,
    CONSTRAINT uq_quali_race_driver UNIQUE (race_id, driver_id)
);

-- Pit stop: uno per riga.
CREATE TABLE pit_stop (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    race_id         BIGINT  NOT NULL REFERENCES race (id) ON DELETE CASCADE,
    driver_id       BIGINT  NOT NULL REFERENCES driver (id),
    stop_number     INTEGER NOT NULL,               -- 1° sosta, 2° sosta...
    lap             INTEGER NOT NULL,
    duration_ms     INTEGER,                        -- tempo totale nella pit lane
    CONSTRAINT uq_pitstop_race_driver_stop UNIQUE (race_id, driver_id, stop_number)
);

-- Classifica piloti di una stagione, salvata così come arriva da
-- RaceHooks e sovrascritta dal job ogni lunedì.
CREATE TABLE driver_standing (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    season      INTEGER       NOT NULL,
    driver_id   BIGINT        NOT NULL REFERENCES driver (id),
    team_id     BIGINT        REFERENCES team (id),  -- ultimo team della stagione
    position    INTEGER       NOT NULL,
    points      NUMERIC(6, 2) NOT NULL,
    wins        INTEGER       NOT NULL DEFAULT 0,
    CONSTRAINT uq_driver_standing UNIQUE (season, driver_id)
);

-- Classifica costruttori di una stagione.
CREATE TABLE team_standing (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    season      INTEGER       NOT NULL,
    team_id     BIGINT        NOT NULL REFERENCES team (id),
    position    INTEGER       NOT NULL,
    points      NUMERIC(6, 2) NOT NULL,
    wins        INTEGER       NOT NULL DEFAULT 0,
    CONSTRAINT uq_team_standing UNIQUE (season, team_id)
);


-- ---------------------------------------------------------------------
-- SITO (utenti, articoli, commenti)
-- ---------------------------------------------------------------------

-- "user" è una parola riservata in PostgreSQL: per questo app_user.
CREATE TABLE app_user (
    id                      BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email                   VARCHAR(255) NOT NULL UNIQUE,   -- salvata sempre in minuscolo
    display_name            VARCHAR(50)  NOT NULL,
    password_hash           VARCHAR(100) NOT NULL,          -- hash BCrypt, MAI la password in chiaro
    role                    VARCHAR(20)  NOT NULL DEFAULT 'USER'
                            CHECK (role IN ('USER', 'JOURNALIST', 'ADMIN')),
    -- Consenso newsletter: la scelta Sì/No è obbligatoria (NOT NULL, nessun
    -- default), ma "No" è ammesso. La data serve a dimostrare quando è stato dato (GDPR).
    newsletter_consent      BOOLEAN      NOT NULL,
    newsletter_consent_at   TIMESTAMPTZ,
    created_at              TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Articolo scritto da un giornalista (o da un admin).
CREATE TABLE article (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    author_id       BIGINT       NOT NULL REFERENCES app_user (id),
    title           VARCHAR(200) NOT NULL,
    slug            VARCHAR(220) NOT NULL UNIQUE,   -- per l'URL: /news/verstappen-vince-a-monza
    summary         VARCHAR(500),
    body            TEXT         NOT NULL,
    image_url       VARCHAR(500),
    status          VARCHAR(20)  NOT NULL DEFAULT 'DRAFT'
                    CHECK (status IN ('DRAFT', 'PUBLISHED')),
    published_at    TIMESTAMPTZ,                    -- valorizzata quando passa a PUBLISHED
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Commento di un utente registrato a un articolo.
-- Se l'articolo viene cancellato, spariscono anche i suoi commenti (CASCADE).
CREATE TABLE comment (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    article_id  BIGINT      NOT NULL REFERENCES article (id) ON DELETE CASCADE,
    user_id     BIGINT      NOT NULL REFERENCES app_user (id),
    body        TEXT        NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);


-- ---------------------------------------------------------------------
-- INDICI
-- ---------------------------------------------------------------------
-- PostgreSQL crea da solo un indice per PRIMARY KEY e UNIQUE, ma NON per
-- le chiavi esterne. Li aggiungiamo dove faremo ricerche frequenti.
CREATE INDEX idx_race_circuit          ON race (circuit_id);
CREATE INDEX idx_race_grand_prix       ON race (grand_prix_id);
CREATE INDEX idx_result_driver         ON race_result (driver_id);   -- "tutte le gare di Leclerc"
CREATE INDEX idx_result_team           ON race_result (team_id);
CREATE INDEX idx_quali_driver          ON qualifying_result (driver_id);
CREATE INDEX idx_pitstop_driver        ON pit_stop (driver_id);
CREATE INDEX idx_article_published     ON article (status, published_at DESC);  -- ultime news
CREATE INDEX idx_comment_article       ON comment (article_id, created_at);
