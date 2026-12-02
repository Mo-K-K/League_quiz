package com.lolquiz.service;

import com.lolquiz.ddragon.DataDragonClient;
import com.lolquiz.ddragon.DataDragonClient.ItemDto;
import com.lolquiz.model.Question;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

public class ItemQuestionGenerator {

  private static final String SUMMONERS_RIFT_MAP_ID = "11";
  private static final int DEFAULT_BASE_POINTS = 10;
  private static final int MIN_DESCRIPTION_LENGTH = 25;

  private final DataDragonClient client;
  private final AtomicReference<List<Question>> questionCache = new AtomicReference<>();

  public ItemQuestionGenerator(DataDragonClient client) {
    if (client == null) {
      throw new IllegalArgumentException("client must not be null");
    }
    this.client = client;
  }

  public List<Question> getOrGenerateQuestions() {
    List<Question> cached = questionCache.get();
    if (cached != null) {
      return cached;
    }

    List<Question> generated = generateQuestions(client.getItems());
    List<Question> immutable = List.copyOf(generated);
    questionCache.set(immutable);
    return immutable;
  }

  public List<Question> generateQuestions(Map<String, ItemDto> items) {
    if (items == null || items.isEmpty()) {
      return List.of();
    }

    List<Question> questions = new ArrayList<>();
    Set<String> seenNormalizedNames = new HashSet<>();
    int index = 1;

    for (Map.Entry<String, ItemDto> entry : items.entrySet()) {
      ItemDto item = entry.getValue();
      if (!isEligibleItem(item)) {
        continue;
      }

      String itemName = item.name().trim();
      String normalizedName = normalizeForMatch(itemName);
      if (normalizedName.isBlank() || !seenNormalizedNames.add(normalizedName)) {
        continue;
      }

      String cleanDescription = stripHtml(item.description());
      if (cleanDescription.length() < MIN_DESCRIPTION_LENGTH) {
        continue;
      }

      String normalizedDescription = normalizeForMatch(cleanDescription);
      if (normalizedDescription.contains(normalizedName)) {
        continue;
      }

      questions.add(new Question(
          "item-" + entry.getKey() + "-" + index++,
          "ITEM",
          cleanDescription,
          itemName,
          null,
          DEFAULT_BASE_POINTS,
          0));
    }

    return questions;
  }

  private boolean isEligibleItem(ItemDto item) {
    if (item == null || item.name() == null || item.name().isBlank()) {
      return false;
    }
    if (item.description() == null || item.description().isBlank()) {
      return false;
    }
    if (item.maps() != null && !item.maps().isEmpty()) {
      Boolean availableOnSummonersRift = item.maps().get(SUMMONERS_RIFT_MAP_ID);
      return Boolean.TRUE.equals(availableOnSummonersRift);
    }
    return true;
  }

  static String stripHtml(String html) {
    if (html == null || html.isBlank()) {
      return "";
    }
    return html
        .replaceAll("<[^>]*>", " ")
        .replaceAll("&nbsp;", " ")
        .replaceAll("&amp;", "&")
        .replaceAll("&lt;", "<")
        .replaceAll("&gt;", ">")
        .replaceAll("\\s+", " ")
        .trim();
  }

  private static String normalizeForMatch(String input) {
    if (input == null || input.isBlank()) {
      return "";
    }
    String decomposed = Normalizer.normalize(input, Normalizer.Form.NFD);
    return decomposed
        .replaceAll("\\p{M}", "")
        .toLowerCase(Locale.ROOT)
        .replaceAll("[^a-z0-9\\s]", "")
        .replaceAll("\\s+", " ")
        .trim();
  }
}
