package com.insightwheels.repository.f1;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.insightwheels.entity.f1.Driver;

public interface DriverRepository extends JpaRepository<Driver, Long> {

    Optional<Driver> findByRacehooksId(String racehooksId);

    Optional<Driver> findByApiSportsId(Integer apiSportsId);
}
