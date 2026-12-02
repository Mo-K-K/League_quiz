package com.lolquiz.model;

public record AnswerResult(
    boolean primaryCorrect,
    boolean bonusCorrect,
    int pointsEarned,
    String primaryAnswer,
    String bonusAnswer,
    int currentScore,
    int answeredCount,
    int totalQuestions,
    boolean completed) {
  public AnswerResult {
    if (pointsEarned < 0) {
      throw new IllegalArgumentException("pointsEarned cannot be negative");
    }
    if (currentScore < 0) {
      throw new IllegalArgumentException("currentScore cannot be negative");
    }
    if (answeredCount < 0 || answeredCount > totalQuestions) {
      throw new IllegalArgumentException("answeredCount must be between 0 and totalQuestions");
    }
  }
}
