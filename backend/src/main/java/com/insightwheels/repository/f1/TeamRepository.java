package com.insightwheels.repository.f1;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.insightwheels.entity.f1.Team;

public interface TeamRepository extends JpaRepository<Team, Long> {

    Optional<Team> findByRacehooksId(String racehooksId);

    Optional<Team> findByApiSportsId(Integer apiSportsId);
}
