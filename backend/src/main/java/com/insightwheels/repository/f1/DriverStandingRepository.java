package com.insightwheels.repository.f1;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.insightwheels.entity.f1.Driver;
import com.insightwheels.entity.f1.DriverStanding;

public interface DriverStandingRepository extends JpaRepository<DriverStanding, Long> {

    // Chiave naturale: UNIQUE (season, driver_id).
    Optional<DriverStanding> findBySeasonAndDriver(Integer season, Driver driver);
}
