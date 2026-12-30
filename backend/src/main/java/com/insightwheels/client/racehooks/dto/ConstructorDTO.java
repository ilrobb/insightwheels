package com.insightwheels.client.racehooks.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ConstructorDTO(
    
    @JsonProperty("constructorId")
    String constructorId,

    @JsonProperty("name")
    String name
) {
}
