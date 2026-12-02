package com.lolquiz.service;

import com.lolquiz.ddragon.DataDragonClient;
import com.lolquiz.ddragon.DataDragonClient.ChampionDetailDto;
import com.lolquiz.ddragon.DataDragonClient.SpellDto;
import com.lolquiz.model.Question;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicReference;

public class ChampionQuestionGenerator {

    private static final String[] SPELL_SLOTS = {"Q", "W", "E", "R"};
    private static final int DEFAULT_BASE_POINTS = 10;
    private static final int DEFAULT_BONUS_POINTS = 5;

    private final DataDragonClient client;
    private final AtomicReference<List<Question>> questionCache = new AtomicReference<>();

    public ChampionQuestionGenerator(DataDragonClient client) {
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

        List<Question> generated = new ArrayList<>();
        int index = 1;

        for (String championId : client.getChampionIds()) {
            ChampionDetailDto detail = client.getChampionDetail(championId);
            if (detail == null || detail.name() == null || detail.name().isBlank()) {
                continue;
            }

            String champName = detail.name().trim();

            if (detail.passive() != null) {
                String cleanDesc = stripHtml(detail.passive().description());
                if (!cleanDesc.isBlank() && !containsIgnoreCase(cleanDesc, champName)) {
                    generated.add(new Question(
                            "ability-passive-" + index++,
                            "ABILITY",
                            cleanDesc,
                            champName,
                            "PASSIVE",
                            DEFAULT_BASE_POINTS,
                            DEFAULT_BONUS_POINTS
                    ));
                }
            }

            if (detail.spells() != null) {
                for (int i = 0; i < detail.spells().size() && i < SPELL_SLOTS.length; i++) {
                    SpellDto spell = detail.spells().get(i);
                    if (spell == null) {
                        continue;
                    }
                    String cleanDesc = stripHtml(spell.description());
                    if (!cleanDesc.isBlank() && !containsIgnoreCase(cleanDesc, champName)) {
                        generated.add(new Question(
                                "ability-" + SPELL_SLOTS[i].toLowerCase(Locale.ROOT) + "-" + index++,
                                "ABILITY",
                                cleanDesc,
                                champName,
                                SPELL_SLOTS[i],
                                DEFAULT_BASE_POINTS,
                                DEFAULT_BONUS_POINTS
                        ));
                    }
                }
            }
        }

        List<Question> immutable = List.copyOf(generated);
        questionCache.set(immutable);
        return immutable;
    }

    private static String stripHtml(String html) {
        if (html == null) {
            return "";
        }
        return html.replaceAll("<[^>]*>", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private static boolean containsIgnoreCase(String text, String target) {
        return text.toLowerCase(Locale.ROOT).contains(target.toLowerCase(Locale.ROOT));
    }
}
