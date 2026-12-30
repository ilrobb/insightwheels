package com.insightwheels.client.racehooks.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record DriverDTO(

    @JsonProperty("driverId")
    String driverId,

    @JsonProperty("givenName")
    String givenName,

    @JsonProperty("familyName")
    String familyName,

    @JsonProperty("permanentNumber")
    Integer permanentNumber,

    @JsonProperty("code")
    String code,

    @JsonProperty("countryOfBirth")
    String countryOfBirth

) {
}