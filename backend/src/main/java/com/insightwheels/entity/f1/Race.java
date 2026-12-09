package com.insightwheels.entity.f1;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "race", schema = "f1")
public class Race {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "season", nullable = false)
    private Integer season;

    @Column(name = "round", nullable = false)
    private Integer round;

    // Quale GP è (il nome ufficiale)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "grand_prix_id", nullable = false)
    private GrandPrix grandPrix;

    // Dove si è corso davvero
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "circuit_id", nullable = false)
    private Circuit circuit;

    @Column(name = "race_date", nullable = false)
    private LocalDate raceDate;

    // Orario di partenza UTC: può mancare
    @Column(name = "race_time")
    private LocalTime raceTime;

    // Giri previsti della gara (quelli fatti da ogni pilota sono in RaceResult.laps)
    @Column(name = "laps")
    private Integer laps;

    @Column(name = "distance_km", precision = 7, scale = 3)
    private BigDecimal distanceKm;
}
