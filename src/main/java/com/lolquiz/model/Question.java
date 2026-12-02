package com.lolquiz.model;

public record Question(
    String id,
    String category, // "ITEM" or "ABILITY"
    String prompt, // Cleaned item or ability description
    String primaryAnswer, // Item name (for ITEM) or Champion name (for ABILITY)
    String bonusAnswer, // "PASSIVE", "Q", "W", "E", or "R" (null for ITEM)
    int basePoints,
    int bonusPoints) {
  public Question {
    if (id == null || id.isBlank()) {
      throw new IllegalArgumentException("Question id must not be blank");
    }
    if (prompt == null || prompt.isBlank()) {
      throw new IllegalArgumentException("Question prompt must not be blank");
    }
    if (primaryAnswer == null || primaryAnswer.isBlank()) {
      throw new IllegalArgumentException("Primary answer must not be blank");
    }
    if (basePoints <= 0) {
      throw new IllegalArgumentException("Base points must be positive");
    }
    if (bonusPoints < 0) {
      throw new IllegalArgumentException("Bonus points cannot be negative");
    }
  }
}
