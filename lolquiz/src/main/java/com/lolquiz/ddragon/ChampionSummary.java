package com.lolquiz.ddragon;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ChampionSummary(
    String id,
    String key,
    String name,
    String title,
    String blurb,
    List<String> tags) {
}
