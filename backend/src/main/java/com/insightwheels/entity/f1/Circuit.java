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
@Table(name = "circuit", schema = "f1") 
public class Circuit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "racehooks_id", length = 50, nullable = false, unique = true)
    private String racehooksId;

    @Column(name = "api_sports_id", unique = true)
    private Integer apiSportsId;

    @Column (name = "name", length = 150, nullable = false)
    private String name;

    @Column(name = "locality", length = 100)
    private String locality;

    @Column(name = "country", length = 100)
    private String country;

    @Column(name = "latitude", precision = 9, scale = 6)
    private BigDecimal latitude;

    @Column(name = "longitude", precision = 9, scale = 6)
    private BigDecimal longitude;

    @Column(name = "length_km", precision = 6, scale = 3)
    private BigDecimal lengthKm;

    @Column(name = "turns")
    private Integer turns;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    // --- Da RaceHooks ---

    // race (permanente), street (cittadino), road (stradale)
    @Column(name = "type", length = 20)
    private String type;

    // clockwise, anti-clockwise
    @Column(name = "direction", length = 20)
    private String direction;

    // --- Da API-Sports ---

    @Column(name = "capacity")
    private Integer capacity;

    @Column(name = "opened_year")
    private Integer openedYear;

    // Anno del primo GP di F1 corso qui
    @Column(name = "first_grand_prix")
    private Integer firstGrandPrix;

    // Record sul giro: tempo in millisecondi ("1:19.813" -> 79813)
    @Column(name = "lap_record_ms")
    private Integer lapRecordMs;

    // Testo e non @ManyToOne: il pilota del record può non essere nel nostro DB
    @Column(name = "lap_record_driver", length = 100)
    private String lapRecordDriver;

    @Column(name = "lap_record_year")
    private Integer lapRecordYear;
}
