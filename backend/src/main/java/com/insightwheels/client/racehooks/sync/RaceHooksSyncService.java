package com.insightwheels.client.racehooks.sync;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.insightwheels.client.racehooks.RaceHooksClient;
import com.insightwheels.client.racehooks.dto.CircuitDTO;
import com.insightwheels.client.racehooks.dto.RaceDTO;
import com.insightwheels.client.racehooks.response.SeasonResponse;
import com.insightwheels.entity.f1.Circuit;
import com.insightwheels.entity.f1.GrandPrix;
import com.insightwheels.entity.f1.Race;
import com.insightwheels.repository.f1.CircuitRepository;
import com.insightwheels.repository.f1.GrandPrixRepository;
import com.insightwheels.repository.f1.RaceRepository;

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
}
