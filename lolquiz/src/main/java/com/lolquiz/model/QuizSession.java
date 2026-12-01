package com.lolquiz.model;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class QuizSession {

  private final String sessionId;
  private final List<Question> questions;
  private int currentIndex;
  private int score;
  private boolean completed;

  public QuizSession(List<Question> questions) {
    if (questions == null || questions.isEmpty()) {
      throw new IllegalArgumentException("QuizSession requires at least one question");
    }
    this.sessionId = UUID.randomUUID().toString();
    this.questions = List.copyOf(questions);
    this.currentIndex = 0;
    this.score = 0;
    this.completed = false;
  }

  public String getSessionId() {
    return sessionId;
  }

  public List<Question> getQuestions() {
    return questions;
  }

  public int getCurrentIndex() {
    return currentIndex;
  }

  public int getScore() {
    return score;
  }

  public boolean isCompleted() {
    return completed;
  }

  public Question getCurrentQuestion() {
    if (completed) {
      throw new IllegalStateException("Quiz session is already completed");
    }
    return questions.get(currentIndex);
  }

  public AnswerResult submitAnswer(String questionId, String typedPrimary, String typedBonusSlot) {
    if (completed) {
      throw new IllegalStateException("Cannot answer questions in a completed session");
    }

    Question current = getCurrentQuestion();
    if (!current.id().equals(questionId)) {
      throw new IllegalArgumentException(
          "Expected question '" + current.id() + "' but received '" + questionId + "'");
    }

    String normalizedExpectedPrimary = normalize(current.primaryAnswer());
    String normalizedTypedPrimary = normalize(typedPrimary);
    boolean primaryCorrect = !normalizedTypedPrimary.isEmpty()
        && normalizedExpectedPrimary.equals(normalizedTypedPrimary);

    boolean hasBonus = current.bonusAnswer() != null && !current.bonusAnswer().isBlank();
    boolean bonusCorrect = false;
    if (hasBonus) {
      String normalizedExpectedBonus = normalize(current.bonusAnswer());
      String normalizedTypedBonus = normalize(typedBonusSlot);
      bonusCorrect = !normalizedTypedBonus.isEmpty()
          && normalizedExpectedBonus.equals(normalizedTypedBonus);
    }

    int pointsEarned = 0;
    if (primaryCorrect) {
      pointsEarned += current.basePoints();
    }
    if (bonusCorrect) {
      pointsEarned += current.bonusPoints();
    }

    score += pointsEarned;
    currentIndex++;
    if (currentIndex >= questions.size()) {
      completed = true;
    }

    return new AnswerResult(
        primaryCorrect,
        bonusCorrect,
        pointsEarned,
        current.primaryAnswer(),
        current.bonusAnswer(),
        score,
        currentIndex,
        questions.size(),
        completed);
  }

  static String normalize(String input) {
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
