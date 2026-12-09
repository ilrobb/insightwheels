package com.insightwheels.client.racehooks.dto;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record LocationDTO(
    @JsonProperty("lat") BigDecimal latitude,
    @JsonProperty("long") BigDecimal longitude,
    @JsonProperty("locality") String locality,
    @JsonProperty("country") String country
) {

}
