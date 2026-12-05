package com.insightwheels.repository.f1;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.insightwheels.entity.f1.Driver;
import com.insightwheels.entity.f1.PitStop;
import com.insightwheels.entity.f1.Race;

public interface PitStopRepository extends JpaRepository<PitStop, Long> {

    // Chiave naturale: UNIQUE (race_id, driver_id, stop_number).
    Optional<PitStop> findByRaceAndDriverAndStopNumber(Race race, Driver driver, Integer stopNumber);

    boolean existsByRace(Race race);
}
