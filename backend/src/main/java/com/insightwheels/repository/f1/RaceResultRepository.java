package com.insightwheels.repository.f1;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.insightwheels.entity.f1.Driver;
import com.insightwheels.entity.f1.Race;
import com.insightwheels.entity.f1.RaceResult;
import com.insightwheels.entity.f1.SessionType;

public interface RaceResultRepository extends JpaRepository<RaceResult, Long> {

    // Chiave naturale: UNIQUE (race_id, session, driver_id).
    Optional<RaceResult> findByRaceAndSessionAndDriver(Race race, SessionType session, Driver driver);

    // Per la sync: i risultati di questa gara (o sprint) sono già stati importati?
    boolean existsByRaceAndSession(Race race, SessionType session);
}
