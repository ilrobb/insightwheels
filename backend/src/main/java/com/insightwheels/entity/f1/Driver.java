package com.insightwheels.entity.f1;

import java.time.LocalDate;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "driver", schema = "f1")
public class Driver {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "racehooks_id", length = 50, nullable = false, unique = true)
    private String racehooksId;

    @Column(name = "api_sports_id", unique = true)
    private Integer apiSportsId;

    @Column(name = "first_name", length = 50, nullable = false)
    private String firstName;

    @Column(name = "last_name", length = 50, nullable = false)
    private String lastName;

    @Column(name = "code", length = 3)
    private String code;

    @Column(name = "permanent_number")
    private Integer permanentNumber;

    @Column(name = "nationality", length = 100)
    private String nationality;

    @Column(name = "birth_date")
    private LocalDate birthDate;

    @Column(name = "image_url", length = 500)
    private String imageUrl;
}
