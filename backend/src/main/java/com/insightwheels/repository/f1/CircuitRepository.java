package com.insightwheels.repository.f1;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.insightwheels.entity.f1.Circuit;

public interface CircuitRepository extends JpaRepository<Circuit, Long> {

    // Per la sync: il circuito esiste già? Se sì lo aggiorno, se no lo creo.
    Optional<Circuit> findByRacehooksId(String racehooksId);

    // Per abbinare i dati di API-Sports (immagini, lunghezza, curve).
    Optional<Circuit> findByApiSportsId(Integer apiSportsId);
}
