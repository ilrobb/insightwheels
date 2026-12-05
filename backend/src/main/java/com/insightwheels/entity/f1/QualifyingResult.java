package com.insightwheels.entity.f1;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter 
@Setter 
@NoArgsConstructor 
@Table(name = "qualifying_result", schema = "f1")
public class QualifyingResult {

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

    @Column(name = "position")
    private Integer position;

    // Chi esce in Q1 ha q2Ms e q3Ms a null
    @Column(name = "q1_ms")
    private Integer q1Ms;

    @Column(name = "q2_ms")
    private Integer q2Ms;

    @Column(name = "q3_ms")
    private Integer q3Ms;
}