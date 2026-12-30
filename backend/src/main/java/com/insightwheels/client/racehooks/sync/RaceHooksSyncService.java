package com.insightwheels.client.racehooks.sync;


import java.math.BigDecimal;
import java.util.List;

import com.insightwheels.entity.f1.Driver;
import com.insightwheels.client.racehooks.dto.ResultDTO;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.insightwheels.client.racehooks.RaceHooksClient;
import com.insightwheels.client.racehooks.dto.CircuitDTO;
import com.insightwheels.client.racehooks.dto.ConstructorDTO;
import com.insightwheels.client.racehooks.dto.DriverDTO;
import com.insightwheels.client.racehooks.dto.RaceDTO;
import com.insightwheels.client.racehooks.response.SeasonResponse;
import com.insightwheels.entity.f1.Circuit;
import com.insightwheels.entity.f1.GrandPrix;
import com.insightwheels.entity.f1.Race;
import com.insightwheels.entity.f1.RaceResult;
import com.insightwheels.entity.f1.SessionType;
import com.insightwheels.entity.f1.Team;
import com.insightwheels.repository.f1.CircuitRepository;
import com.insightwheels.repository.f1.DriverRepository;
import com.insightwheels.repository.f1.GrandPrixRepository;
import com.insightwheels.repository.f1.RaceRepository;
import com.insightwheels.repository.f1.RaceResultRepository;
import com.insightwheels.repository.f1.TeamRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Copia nel DB i dati presi da RaceHooks.
 * Ogni metodo si può lanciare più volte: se una riga c'è già la aggiorna,
 * altrimenti la crea (upsert). Così non nascono mai doppioni.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RaceHooksSyncService {

    private final RaceHooksClient raceHooksClient;
    private final CircuitRepository circuitRepository;
    private final GrandPrixRepository grandPrixRepository;
    private final RaceRepository raceRepository;
    private final DriverRepository driverRepository;
    private final TeamRepository teamRepository;
    private final RaceResultRepository raceResultRepository;

    /**
     * Calendario di una stagione: circuiti, Gran Premi e gare.
     * Tutto in una transazione: se qualcosa va storto non resta un calendario a metà.
     *
     * @return quante gare ha salvato (il job lo scrive in job_log.rows_processed)
     */
    @Transactional
    public int syncSeason(int season) {
        // 1. Scarico il calendario da RaceHooks
        SeasonResponse response = raceHooksClient.getSeason(season);
        List<RaceDTO> races = response.rhData().raceTable().races();

        // 2. Una gara alla volta: prima circuito e GP (servono alla gara), poi la gara
        for (RaceDTO dto : races) {
            Circuit circuit = saveCircuit(dto.circuit());
            GrandPrix grandPrix = saveGrandPrix(dto);
            saveRace(season, dto, circuit, grandPrix);
        }

        log.info("Calendario {} sincronizzato: {} gare", season, races.size());
        return races.size();
    }

    @Transactional
    public int syncResults(int season, int round) {

        // Tempo del vincitore in millisecondi. Sta FUORI dal for così resta
        // da un pilota all'altro: lo riempio quando incontro il primo classificato.
        Integer winnerMs = null;

        // 1. Scarico i risultati da RaceHooks
        SeasonResponse response = raceHooksClient.getResults(season, round);

        Race race = raceRepository.findBySeasonAndRound(season, round)
                .orElseThrow(() -> new IllegalStateException("Gara " + season + "/" + round + " non trovata: sincronizza prima il calendario"));

        List<RaceDTO> races = response.rhData().raceTable().races();
        if (races.isEmpty()) {
            return 0;                                   // gara non ancora corsa: niente da salvare
        }
        List<ResultDTO> results = races.get(0).results();   // c'è una sola gara nella risposta

        for (ResultDTO dto : results) {
            Driver driver = saveDriver(dto.driver());
            Team team = saveTeam(dto.constructor());
            // Trova per chiave naturale (race_id, session, driver_id)
            RaceResult raceResult = raceResultRepository.findByRaceAndSessionAndDriver(race, SessionType.RACE, driver)
                    .orElseGet(RaceResult::new);

            raceResult.setRace(race);
            raceResult.setSession(SessionType.RACE);
            raceResult.setDriver(driver);
            raceResult.setTeam(team);
            raceResult.setPosition(dto.position());
            raceResult.setPositionText(dto.positionText());
            raceResult.setPoints(dto.points());
            raceResult.setGrid(dto.grid());
            raceResult.setLaps(dto.laps());
            raceResult.setStatus(dto.status());

            // --- Tempo totale di gara -------------------------------------
            // RaceHooks manda i millisecondi SOLO al vincitore.
            // Agli altri manda il distacco dal primo, come testo: "+31.476".
            // Doppiati e ritirati non hanno proprio il campo Time.
            // Quindi: tempo del pilota = tempo del vincitore + distacco.
            Integer timeMs = null;                      // parte vuoto: se nessun caso sotto vale, resta null

            if (dto.time() != null) {
                String text = dto.time().time();        // es. "1:23:58.209" (vincitore) oppure "+31.476" (altri)

                if (dto.time().millis() != null) {
                    // Caso 1: è il vincitore -> ha già i millisecondi pronti
                    timeMs = dto.time().millis();
                    winnerMs = timeMs;                  // me lo ricordo per i piloti che vengono dopo
                } else if (winnerMs != null && text != null && text.startsWith("+")) {
                    // Caso 2: un altro pilota a pieni giri -> sommo il distacco al tempo del vincitore
                    // text.substring(1) toglie il primo carattere: "+31.476" -> "31.476"
                    timeMs = winnerMs + parseTimeMs(text.substring(1));
                }
            }
            // Caso 3: doppiato o ritirato (Time assente) -> timeMs resta null
            raceResult.setTimeMs(timeMs);

            // --- Giro più veloce -------------------------------------------
            if (dto.fastestLap() != null) {
                raceResult.setFastestLapNumber(dto.fastestLap().lap());
                raceResult.setFastestLapMs(parseTimeMs(dto.fastestLap().time().time()));
            } else {
                // se il giro veloce sparisce dai dati, non lascio nel DB quello vecchio
                raceResult.setFastestLapNumber(null);
                raceResult.setFastestLapMs(null);
            }

            raceResultRepository.save(raceResult);
        }
        return results.size();
        
    }

    // ---------------------------------------------------------------------
    // Ogni metodo fa sempre le stesse 3 mosse:
    //   trova (o crea vuoto) -> copia i dati dal DTO -> salva
    // ---------------------------------------------------------------------

    private Circuit saveCircuit(CircuitDTO dto) {
        // Trova per id RaceHooks (es. "melbourne"), altrimenti ne crea uno nuovo
        Circuit circuit = circuitRepository.findByRacehooksId(dto.circuitId())
                .orElseGet(Circuit::new);

        circuit.setRacehooksId(dto.circuitId());
        circuit.setName(dto.circuitFullName());
        circuit.setLocality(dto.location().locality());
        circuit.setCountry(dto.location().country());
        circuit.setLatitude(dto.location().latitude());
        circuit.setLongitude(dto.location().longitude());
        circuit.setLengthKm(dto.lengthKm());
        circuit.setTurns(dto.turns());
        circuit.setType(dto.type());
        circuit.setDirection(dto.direction());
        // I campi di API-Sports (immagine, capienza, record...) NON si toccano:
        // li riempie l'altra sync, e qui li cancelleremmo.

        // save restituisce l'entity con l'id: serve alla gara
        return circuitRepository.save(circuit);
    }

    private GrandPrix saveGrandPrix(RaceDTO dto) {
        // Trova per nome inglese (es. "Australian Grand Prix")
        GrandPrix grandPrix = grandPrixRepository.findByApiName(dto.raceName())
                .orElseGet(GrandPrix::new);

        grandPrix.setApiName(dto.raceName());
        grandPrix.setCountry(dto.circuit().location().country());

        // Il nome da mostrare si imposta solo la prima volta:
        // poi verrà tradotto in italiano e la sync non deve sovrascriverlo.
        if (grandPrix.getName() == null) {
            grandPrix.setName(dto.raceName());
        }

        return grandPrixRepository.save(grandPrix);
    }
    
    private Driver saveDriver(DriverDTO dto) {
        Driver driver = driverRepository.findByRacehooksId(dto.driverId())
                .orElseGet(Driver::new);

        driver.setRacehooksId(dto.driverId());
        driver.setFirstName(dto.givenName());
        driver.setLastName(dto.familyName());
        driver.setCode(dto.code());
        driver.setPermanentNumber(dto.permanentNumber());

        return driverRepository.save(driver);
    }

    private Team saveTeam(ConstructorDTO dto) {
        Team team = teamRepository.findByRacehooksId(dto.constructorId())
                .orElseGet(Team::new);
        
        team.setRacehooksId(dto.constructorId());
        team.setName(dto.name());
        
        return teamRepository.save(team);
    }

    private void saveRace(int season, RaceDTO dto, Circuit circuit, GrandPrix grandPrix) {
        // Trova per stagione + round (es. 2026, 1)
        Race race = raceRepository.findBySeasonAndRound(season, dto.round())
                .orElseGet(Race::new);

        race.setSeason(season);
        race.setRound(dto.round());
        race.setRaceDate(dto.date());
        race.setLaps(dto.laps());
        race.setDistanceKm(dto.distanceKm());
        race.setCircuit(circuit);
        race.setGrandPrix(grandPrix);
        // raceTime resta vuoto: il calendario di RaceHooks non ha l'orario

        raceRepository.save(race);
    }

    /**
     * Converte un tempo testuale in millisecondi.
     * "1:25.407" -> 85407,  "38.500" -> 38500,  null o vuoto -> null
     */
    private Integer parseTimeMs(String time) {
        if (time == null || time.isBlank()) {
            return null;
        }
        String[] parts = time.split(":");               // "1:25.407" -> ["1", "25.407"]
        int minutes = 0;
        String seconds = parts[0];
        if (parts.length == 2) {                        // c'è anche la parte dei minuti
            minutes = Integer.parseInt(parts[0]);
            seconds = parts[1];
        }
        BigDecimal secondsMs = new BigDecimal(seconds).multiply(BigDecimal.valueOf(1000));
        return minutes * 60_000 + secondsMs.intValue();
    }
}
