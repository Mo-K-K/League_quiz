package com.lolquiz.dto;

import com.lolquiz.model.Question;

public record QuestionViewResponse(
    String id,
    String category,
    String prompt,
    boolean hasBonusSlot,
    int basePoints,
    int bonusPoints) {
  public static QuestionViewResponse from(Question q) {
    boolean hasBonus = q.bonusAnswer() != null && !q.bonusAnswer().isBlank();
    return new QuestionViewResponse(
        q.id(),
        q.category(),
        q.prompt(),
        hasBonus,
        q.basePoints(),
        q.bonusPoints());
  }
}
