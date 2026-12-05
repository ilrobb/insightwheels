package com.insightwheels.entity.f1;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "grand_prix", schema = "f1")
public class GrandPrix {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "api_name", length = 100, nullable = false, unique = true)
    private String apiName;

    @Column(name = "name", length = 100, nullable = false)
    private String name;

    @Column(name = "country", length = 100)
    private String country;
}
