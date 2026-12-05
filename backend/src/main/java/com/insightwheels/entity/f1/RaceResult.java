package com.insightwheels.entity.f1;

import java.math.BigDecimal;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "race_result", schema = "f1")
public class RaceResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "race_id", nullable = false)
    private Race race;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "driver_id", nullable = false)
    private Driver driver;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "team_id", nullable = false)
    private Team team;

    // RACE o SPRINT: salvato come testo grazie a EnumType.STRING
    @Enumerated(EnumType.STRING)
    @Column(name = "session", length = 10, nullable = false)
    private SessionType session;

    // NULL se ritirato o squalificato
    @Column(name = "position")
    private Integer position;

    @Column(name = "position_text", length = 5, nullable = false)
    private String positionText;

    @Column(name = "grid")
    private Integer grid;

    @Column(name = "points", precision = 5, scale = 2, nullable = false)
    private BigDecimal points = BigDecimal.ZERO;

    @Column(name = "laps")
    private Integer laps;

    @Column(name = "status", length = 50)
    private String status;

    @Column(name = "time_ms")
    private Integer timeMs;

    @Column(name = "fastest_lap_number")
    private Integer fastestLapNumber;

    @Column(name = "fastest_lap_ms")
    private Integer fastestLapMs;
}
