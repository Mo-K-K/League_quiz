package com.lolquiz.ddragon;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

public class DataDragonClient {

  private static final String VERSIONS_URL = "https://ddragon.leagueoflegends.com/api/versions.json";
  private static final String CHAMPION_LIST_URL = "https://ddragon.leagueoflegends.com/cdn/%s/data/en_US/champion.json";
  private static final String CHAMPION_DETAIL_URL = "https://ddragon.leagueoflegends.com/cdn/%s/data/en_US/champion/%s.json";
  private static final String ITEM_URL = "https://ddragon.leagueoflegends.com/cdn/%s/data/en_US/item.json";

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record ChampionStubDto(String id, String key, String name) {
  }

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record ChampionListEnvelope(Map<String, ChampionStubDto> data) {
  }

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record SpellDto(String id, String name, String description) {
  }

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record PassiveDto(String name, String description) {
  }

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record ChampionDetailDto(
      String id,
      String name,
      PassiveDto passive,
      List<SpellDto> spells) {
  }

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record ChampionDetailEnvelope(Map<String, ChampionDetailDto> data) {
  }

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record ItemDto(
      String name,
      String description,
      Map<String, Boolean> maps) {
  }

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record ItemEnvelope(Map<String, ItemDto> data) {
  }

  private final HttpClient httpClient;
  private final ObjectMapper objectMapper;
  private final AtomicReference<String> latestVersion = new AtomicReference<>();
  private final AtomicReference<List<String>> championIdsCache = new AtomicReference<>();
  private final Map<String, ChampionDetailDto> championDetailCache = new ConcurrentHashMap<>();

  private final AtomicReference<Map<String, ItemDto>> itemCache = new AtomicReference<>();

    public DataDragonClient() {
        this(
                HttpClient.newBuilder()
                        .connectTimeout(Duration.ofSeconds(10))
                        .build(),
                new ObjectMapper()
        );
    }

  public DataDragonClient(HttpClient httpClient, ObjectMapper objectMapper) {
    if (httpClient == null) {
      throw new IllegalArgumentException("httpClient must not be null");
    }
    if (objectMapper == null) {
      throw new IllegalArgumentException("objectMapper must not be null");
    }
    this.httpClient = httpClient;
    this.objectMapper = objectMapper;
  }

  public String getLatestVersion() {
    String cached = latestVersion.get();
    if (cached != null) {
      return cached;
    }
    try {
      List<String> versions = objectMapper.readValue(
          getJson(VERSIONS_URL),
          new TypeReference<List<String>>() {
          });
      if (versions == null || versions.isEmpty()) {
        throw new IllegalStateException("Empty versions list from Data Dragon");
      }
      latestVersion.set(versions.get(0));
      return latestVersion.get();
    } catch (IOException | InterruptedException e) {
      if (e instanceof InterruptedException) {
        Thread.currentThread().interrupt();
      }
      throw new IllegalStateException("Failed to fetch Data Dragon versions", e);
    }
  }

  public List<String> getChampionIds() {
    List<String> cached = championIdsCache.get();
    if (cached != null) {
      return cached;
    }
    String version = getLatestVersion();
    try {
      ChampionListEnvelope envelope = objectMapper.readValue(
          getJson(CHAMPION_LIST_URL.formatted(version)),
          ChampionListEnvelope.class);
      if (envelope == null || envelope.data() == null || envelope.data().isEmpty()) {
        throw new IllegalStateException("Empty champion list from Data Dragon for version " + version);
      }
      List<String> ids = List.copyOf(envelope.data().keySet());
      championIdsCache.set(ids);
      return ids;
    } catch (IOException | InterruptedException e) {
      if (e instanceof InterruptedException) {
        Thread.currentThread().interrupt();
      }
      throw new IllegalStateException("Failed to fetch champion list", e);
    }
  }

  public ChampionDetailDto getChampionDetail(String championId) {
    if (championId == null || championId.isBlank()) {
      throw new IllegalArgumentException("championId must not be blank");
    }
    ChampionDetailDto cached = championDetailCache.get(championId);
    if (cached != null) {
      return cached;
    }
    String version = getLatestVersion();
    try {
      String url = CHAMPION_DETAIL_URL.formatted(version, championId);
      ChampionDetailEnvelope envelope = objectMapper.readValue(
          getJson(url),
          ChampionDetailEnvelope.class);
      if (envelope == null || envelope.data() == null) {
        throw new IllegalStateException("Missing champion data envelope for " + championId);
      }
      ChampionDetailDto detail = envelope.data().get(championId);
      if (detail == null) {
        throw new IllegalStateException("Missing champion detail for " + championId);
      }
      championDetailCache.put(championId, detail);
      return detail;
    } catch (IOException | InterruptedException e) {
      if (e instanceof InterruptedException) {
        Thread.currentThread().interrupt();
      }
      throw new IllegalStateException("Failed to fetch champion detail for " + championId, e);
    }
  }

  public Map<String, ItemDto> getItems() {
    Map<String, ItemDto> cached = itemCache.get();
    if (cached != null) {
      return cached;
    }
    String version = getLatestVersion();
    try {
      ItemEnvelope envelope = objectMapper.readValue(
          getJson(ITEM_URL.formatted(version)),
          ItemEnvelope.class);
      if (envelope == null || envelope.data() == null || envelope.data().isEmpty()) {
        throw new IllegalStateException("Empty item data from Data Dragon for version " + version);
      }

      Map<String, ItemDto> cleaned = new LinkedHashMap<>();
      for (Map.Entry<String, ItemDto> entry : envelope.data().entrySet()) {
        if (entry.getKey() != null && entry.getValue() != null) {
          cleaned.put(entry.getKey(), entry.getValue());
        }
      }

      Map<String, ItemDto> items = Map.copyOf(cleaned);
      itemCache.set(items);
      return items;
    } catch (IOException | InterruptedException e) {
      if (e instanceof InterruptedException) {
        Thread.currentThread().interrupt();
      }
      throw new IllegalStateException("Failed to fetch Data Dragon items", e);
    }
  }

  private String getJson(String url) throws IOException, InterruptedException {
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
