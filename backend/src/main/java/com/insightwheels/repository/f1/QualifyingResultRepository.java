package com.insightwheels.repository.f1;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.insightwheels.entity.f1.Driver;
import com.insightwheels.entity.f1.QualifyingResult;
import com.insightwheels.entity.f1.Race;

public interface QualifyingResultRepository extends JpaRepository<QualifyingResult, Long> {

    // Chiave naturale: UNIQUE (race_id, driver_id).
    Optional<QualifyingResult> findByRaceAndDriver(Race race, Driver driver);

    boolean existsByRace(Race race);
}
