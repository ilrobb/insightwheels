package com.insightwheels.client.racehooks.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record FastestLapDTO(

    @JsonProperty("lap")
    Integer lap,

    @JsonProperty("Time")
    TimeDTO time

) {
}
