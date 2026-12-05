package com.insightwheels.repository.f1;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.insightwheels.entity.f1.Team;
import com.insightwheels.entity.f1.TeamStanding;

public interface TeamStandingRepository extends JpaRepository<TeamStanding, Long> {

    // Chiave naturale: UNIQUE (season, team_id).
    Optional<TeamStanding> findBySeasonAndTeam(Integer season, Team team);
}
