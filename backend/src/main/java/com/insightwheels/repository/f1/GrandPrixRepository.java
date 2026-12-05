package com.insightwheels.repository.f1;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.insightwheels.entity.f1.GrandPrix;

public interface GrandPrixRepository extends JpaRepository<GrandPrix, Long> {

    // apiName = il nome come arriva da RaceHooks, es. "Italian Grand Prix".
    Optional<GrandPrix> findByApiName(String apiName);
}
