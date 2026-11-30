package com.lolquiz.ddragon;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

public class DataDragonClient {

  private static final String VERSIONS_URL = "https://ddragon.leagueoflegends.com/api/versions.json";
  private static final String CHAMPION_URL_TEMPLATE = "https://ddragon.leagueoflegends.com/cdn/16.23.1/data/en_US/champion.json";

  private final HttpClient httpClient;
  private final ObjectMapper objectMapper;
  private final AtomicReference<List<ChampionSummary>> championCache = new AtomicReference<>();
  private volatile String activeVersion;

  public DataDragonClient() {
    this(
        HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build(),
        new ObjectMapper());
  }

  public DataDragonClient(HttpClient httpClient, ObjectMapper objectMapper) {
    this.httpClient = httpClient;
    this.objectMapper = objectMapper;
  }

  public String getActiveVersion() {
    return activeVersion;
  }

  public List<ChampionSummary> getChampions() {
    List<ChampionSummary> existing = championCache.get();
    if (existing != null) {
      return existing;
    }
    return refreshChampions();
  }

  public synchronized List<ChampionSummary> refreshChampions() {
    List<ChampionSummary> existing = championCache.get();
    if (existing != null && activeVersion != null) {
      return existing;
    }

    try {
      String versionsJson = getBody(VERSIONS_URL);
      List<String> versions = objectMapper.readValue(
          versionsJson,
          new TypeReference<List<String>>() {
          });
      if (versions == null || versions.isEmpty()) {
        throw new IllegalStateException("Data Dragon returned an empty versions list");
      }

      String latestVersion = versions.get(0);
      String championUrl = CHAMPION_URL_TEMPLATE.formatted(latestVersion);
      String championJson = getBody(championUrl);

      ChampionResponse response = objectMapper.readValue(championJson, ChampionResponse.class);
      if (response.data() == null || response.data().isEmpty()) {
        throw new IllegalStateException("Data Dragon champion data was empty for version " + latestVersion);
      }

      List<ChampionSummary> champions = List.copyOf(response.data().values());
      this.activeVersion = latestVersion;
      this.championCache.set(champions);
      return champions;
    } catch (IOException | InterruptedException e) {
      if (e instanceof InterruptedException) {
        Thread.currentThread().interrupt();
      }
      throw new IllegalStateException("Failed to fetch or parse Data Dragon champion data", e);
    }
  }

  private String getBody(String url) throws IOException, InterruptedException {
    HttpRequest request = HttpRequest.newBuilder()
        .uri(URI.create(url))
        .timeout(Duration.ofSeconds(15))
        .header("Accept", "application/json")
        .GET()
        .build();

    HttpResponse<String> response = httpClient.send(
        request,
        HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

    if (response.statusCode() < 200 || response.statusCode() >= 300) {
      throw new IOException("HTTP " + response.statusCode() + " from " + url);
    }
    return response.body();
  }
}
