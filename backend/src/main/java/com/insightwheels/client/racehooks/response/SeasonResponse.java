package com.insightwheels.client.racehooks.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.insightwheels.client.racehooks.json.RhData;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SeasonResponse(
        @JsonProperty("RHData") RhData rhData
) {}
