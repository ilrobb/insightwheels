package com.insightwheels.client.racehooks.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record RaceDTO(
        @JsonProperty("season") String season,
        @JsonProperty("round") Integer round,
        @JsonProperty("raceName") String raceName,
        @JsonProperty("date") LocalDate date,
        @JsonProperty("dataQualityTier") String dataQualityTier,
        @JsonProperty("laps") Integer laps,
        @JsonProperty("distanceKm") BigDecimal distanceKm,
        @JsonProperty("qualifyingFormat") String qualifyingFormat,
        @JsonProperty("Circuit") CircuitDTO circuit,
        @JsonProperty("Results") List<ResultDTO> results
) {

}
