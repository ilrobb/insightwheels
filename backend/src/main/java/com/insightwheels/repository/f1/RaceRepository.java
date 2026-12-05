package com.insightwheels.repository.f1;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.insightwheels.entity.f1.Race;

public interface RaceRepository extends JpaRepository<Race, Long> {

    // Chiave naturale della gara: UNIQUE (season, round).
    Optional<Race> findBySeasonAndRound(Integer season, Integer round);

    // Calendario di una stagione, in ordine.
    List<Race> findBySeasonOrderByRoundAsc(Integer season);
}
