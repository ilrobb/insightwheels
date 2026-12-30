package com.insightwheels.client.racehooks.dto;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ResultDTO(

    @JsonProperty("position")
    Integer position,

    @JsonProperty("positionText")
    String positionText,

    @JsonProperty("points")
    BigDecimal points,

    @JsonProperty("number")
    Integer number,

    @JsonProperty("grid")
    Integer grid,

    @JsonProperty("laps")
    Integer laps,

    @JsonProperty("status")
    String status,

    @JsonProperty("Driver")
    DriverDTO driver,

    @JsonProperty("Constructor")
    ConstructorDTO constructor,

    @JsonProperty("Time")
    TimeDTO time,

    @JsonProperty("FastestLap")
    FastestLapDTO fastestLap

) {
}
