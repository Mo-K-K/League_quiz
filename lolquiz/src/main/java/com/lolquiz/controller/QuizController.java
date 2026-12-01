package com.lolquiz.controller;

import com.lolquiz.dto.SessionStateResponse;
import com.lolquiz.dto.StartQuizRequest;
import com.lolquiz.dto.SubmitAnswerRequest;
import com.lolquiz.model.AnswerResult;
import com.lolquiz.model.QuizSession;
import com.lolquiz.service.QuizService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/quiz")
@CrossOrigin(origins = "*") // helpful while developing a separate frontend
public class QuizController {

  private final QuizService quizService;

  public QuizController(QuizService quizService) {
    this.quizService = quizService;
  }

  @PostMapping("/sessions")
  @ResponseStatus(HttpStatus.CREATED)
  public SessionStateResponse startSession(@RequestBody(required = false) StartQuizRequest request) {
    StartQuizRequest safeRequest = (request == null) ? new StartQuizRequest("ALL", 10) : request;
    QuizSession session = quizService.startSession(
        safeRequest.resolvedCategory(),
        safeRequest.resolvedCount());
    return SessionStateResponse.from(session);
  }

  @GetMapping("/sessions/{sessionId}")
  public SessionStateResponse getSession(@PathVariable String sessionId) {
    QuizSession session = quizService.getSession(sessionId);
    return SessionStateResponse.from(session);
  }

  @PostMapping("/sessions/{sessionId}/answers")
  public AnswerResult submitAnswer(
      @PathVariable String sessionId,
      @RequestBody SubmitAnswerRequest request) {
    if (request == null || request.questionId() == null || request.questionId().isBlank()) {
      throw new IllegalArgumentException("questionId is required");
    }
    return quizService.submitAnswer(
        sessionId,
        request.questionId(),
        request.primaryAnswer(),
        request.bonusSlot());
  }
}
