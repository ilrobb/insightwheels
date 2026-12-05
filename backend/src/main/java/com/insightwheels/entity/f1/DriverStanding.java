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
@Table(name = "driver_standing", schema = "f1")
public class DriverStanding {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "season", nullable = false)
    private Integer season;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "driver_id", nullable = false)
    private Driver driver;

    // Ultimo team della stagione: può mancare
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id")
    private Team team;

    @Column(name = "position", nullable = false)
    private Integer position;

    @Column(name = "points", precision = 6, scale = 2, nullable = false)
    private BigDecimal points;

    @Column(name = "wins", nullable = false)
    private Integer wins = 0;
}
