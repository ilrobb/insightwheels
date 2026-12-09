package com.insightwheels.client.racehooks.dto;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CircuitDTO(
        @JsonProperty("circuitId") String circuitId,
        @JsonProperty("circuitName") String circuitName,
        @JsonProperty("circuitFullName") String circuitFullName,
        @JsonProperty("type") String type,
        @JsonProperty("direction") String direction,
        @JsonProperty("lengthKm") BigDecimal lengthKm,
        @JsonProperty("turns") Integer turns,
        @JsonProperty("totalRacesHeld") Integer totalRacesHeld,
        @JsonProperty("Location") LocationDTO location
) {
}
