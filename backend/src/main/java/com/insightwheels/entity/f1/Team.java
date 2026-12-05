package com.insightwheels.entity.f1;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "team", schema = "f1")
public class Team {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "racehooks_id", length = 50, nullable = false, unique = true)
    private String racehooksId;

    @Column(name = "api_sports_id", unique = true)
    private Integer apiSportsId;

    @Column(name = "name", length = 100, nullable = false)
    private String name;

    @Column(name = "nationality", length = 100)
    private String nationality;

    @Column(name = "logo_url", length = 500)
    private String logoUrl;
}
