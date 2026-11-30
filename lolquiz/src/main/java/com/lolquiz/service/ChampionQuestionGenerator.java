package com.lolquiz.service;

import com.lolquiz.ddragon.ChampionSummary;
import com.lolquiz.ddragon.DataDragonClient;
import com.lolquiz.model.Question;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

public class ChampionQuestionGenerator {

  private final DataDragonClient client;
  private final Random random;
  private final AtomicReference<List<Question>> questionCache = new AtomicReference<>();

  public ChampionQuestionGenerator(DataDragonClient client) {
    this(client, new Random());
  }

  public ChampionQuestionGenerator(DataDragonClient client, Random random) {
    this.client = client;
    this.random = random;
  }

  public List<Question> getOrGenerateQuestions() {
    List<Question> cached = questionCache.get();
    if (cached != null) {
      return cached;
    }
    List<Question> generated = generateAllQuestions(client.getChampions());
    questionCache.set(List.copyOf(generated));
    return questionCache.get();
  }

  public List<Question> generateAllQuestions(List<ChampionSummary> champions) {
    if (champions == null || champions.size() < 4) {
      throw new IllegalArgumentException("Need at least 4 champions to generate multiple-choice questions");
    }

    List<String> allNames = champions.stream()
        .map(ChampionSummary::name)
        .filter(name -> name != null && !name.isBlank())
        .distinct()
        .toList();

    List<String> allPrimaryTags = champions.stream()
        .filter(c -> c.tags() != null && !c.tags().isEmpty())
        .map(c -> c.tags().get(0))
        .filter(tag -> tag != null && !tag.isBlank())
        .distinct()
        .toList();

    List<Question> questions = new ArrayList<>();
    int index = 1;

    for (ChampionSummary champ : champions) {
      if (champ.name() == null || champ.name().isBlank()) {
        continue;
      }

      if (champ.title() != null && !champ.title().isBlank() && allNames.size() >= 4) {
        List<String> options = buildOptions(champ.name(), allNames, 4);
        if (options.size() == 4) {
          questions.add(new Question(
              "dd-title-" + index++,
              "TITLES",
              "Which champion has the title \"" + champ.title().trim() + "\"?",
              options,
              champ.name()));
        }
      }

      if (champ.tags() != null && !champ.tags().isEmpty() && allPrimaryTags.size() >= 4) {
        String primaryTag = champ.tags().get(0);
        List<String> options = buildOptions(primaryTag, allPrimaryTags, 4);
        if (options.size() == 4) {
          questions.add(new Question(
              "dd-role-" + index++,
              "ROLES",
              "What is " + champ.name() + "'s primary listed role tag?",
              options,
              primaryTag));
        }
      }
    }

    return questions;
  }

  private List<String> buildOptions(String correct, List<String> pool, int optionCount) {
    Set<String> chosen = new LinkedHashSet<>();
    chosen.add(correct);

    List<String> candidates = new ArrayList<>(pool);
    candidates.remove(correct);
    Collections.shuffle(candidates, random);

    for (String candidate : candidates) {
      if (chosen.size() == optionCount) {
        break;
      }
      chosen.add(candidate);
    }

    List<String> shuffled = new ArrayList<>(chosen);
    Collections.shuffle(shuffled, random);
    return shuffled;
  }
}
