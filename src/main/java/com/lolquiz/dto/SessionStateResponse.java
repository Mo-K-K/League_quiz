package com.lolquiz.dto;

import com.lolquiz.model.QuizSession;

public record SessionStateResponse(
    String sessionId,
    int score,
    int answeredCount,
    int totalQuestions,
    boolean completed,
    QuestionViewResponse currentQuestion) {
  public static SessionStateResponse from(QuizSession session) {
    QuestionViewResponse nextQuestion = session.isCompleted()
        ? null
        : QuestionViewResponse.from(session.getCurrentQuestion());

    return new SessionStateResponse(
        session.getSessionId(),
        session.getScore(),
        session.getCurrentIndex(),
        session.getQuestions().size(),
        session.isCompleted(),
        nextQuestion);
  }
}
