package com.insightwheels.client.racehooks;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.insightwheels.client.racehooks.response.SeasonResponse;

@Component
public class RaceHooksClient {

    private final RestClient restClient;

    public RaceHooksClient(RestClient.Builder builder, @Value("${insightwheels.racehooks.base-url}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    public SeasonResponse getSeason(int season) {
    return restClient.get()
            .uri("/{season}/races?limit=100", season)
            .retrieve()
            .body(SeasonResponse.class);
    }

    public SeasonResponse getResults(int season, int round) {
        return restClient.get()
                .uri("/{season}/{round}/results", season, round)
                .retrieve()
                .body(SeasonResponse.class);
    }
}
