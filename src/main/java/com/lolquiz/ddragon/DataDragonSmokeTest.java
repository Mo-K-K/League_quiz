package com.lolquiz.ddragon;

import java.util.List;
import java.util.Map;

public class DataDragonSmokeTest {

  public static void main(String[] args) {
    DataDragonClient client = new DataDragonClient();

    // 1. Fetch latest patch version (first call hits network, second uses cache)
    String version = client.getLatestVersion();
    String cachedVersion = client.getLatestVersion();
    System.out.println("Patch version: " + version + " (cached match: " + version.equals(cachedVersion) + ")");

    // 2. Fetch champion IDs
    List<String> championIds = client.getChampionIds();
    System.out.println("Total champions: " + championIds.size());
    System.out.println("Sample champion IDs: " + championIds.subList(0, Math.min(5, championIds.size())));

    // 3. Fetch detailed ability data for one champion (e.g., Aatrox)
    String sampleChampionId = championIds.contains("Aatrox") ? "Aatrox" : championIds.get(0);
    DataDragonClient.ChampionDetailDto detail = client.getChampionDetail(sampleChampionId);
    System.out.println("\nChampion: " + detail.name() + " (" + detail.id() + ")");
    if (detail.passive() != null) {
      System.out.println("  PASSIVE -> " + detail.passive().name() + ": " + stripHtml(detail.passive().description()));
    }

    String[] slots = { "Q", "W", "E", "R" };
    if (detail.spells() != null) {
      for (int i = 0; i < detail.spells().size() && i < slots.length; i++) {
        DataDragonClient.SpellDto spell = detail.spells().get(i);
        System.out.println("  " + slots[i] + " -> " + spell.name() + ": " + stripHtml(spell.description()));
      }
    }

    // 4. Fetch items and print a couple of non-empty entries
    Map<String, DataDragonClient.ItemDto> items = client.getItems();
    System.out.println("\nTotal item entries: " + items.size());
    items.entrySet().stream()
        .filter(e -> e.getValue().name() != null && !e.getValue().name().isBlank())
        .filter(e -> e.getValue().description() != null && !e.getValue().description().isBlank())
        .limit(3)
        .forEach(e -> System.out.println(
            "  [" + e.getKey() + "] " + e.getValue().name() + " -> " + stripHtml(e.getValue().description())));
  }

  private static String stripHtml(String html) {
    if (html == null) {
      return "";
    }
    return html.replaceAll("<[^>]*>", " ")
        .replaceAll("\\s+", " ")
        .trim();
  }
}
