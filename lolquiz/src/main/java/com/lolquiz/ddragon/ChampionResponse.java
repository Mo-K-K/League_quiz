package com.lolquiz.ddragon;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ChampionResponse(
    String version,
    Map<String, ChampionSummary> data) {
}
