package com.insightwheels.client.racehooks.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TimeDTO(

    @JsonProperty("millis")
    Integer millis,

    @JsonProperty("time")
    String time

) {
}
