package com.insightwheels.client.racehooks.json;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.insightwheels.client.racehooks.dto.RaceDTO;

@JsonIgnoreProperties(ignoreUnknown = true)
public record RaceTable(
        @JsonProperty("season") String season,
        @JsonProperty("Races") List<RaceDTO> races
) {
}
