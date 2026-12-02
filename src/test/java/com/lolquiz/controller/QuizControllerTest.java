package com.lolquiz.controller;

import tools.jackson.databind.ObjectMapper;
import com.lolquiz.model.AnswerResult;
import com.lolquiz.model.Question;
import com.lolquiz.model.QuizSession;
import com.lolquiz.service.QuizService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(QuizController.class)
@Import(ApiExceptionHandler.class)
class QuizControllerTest {

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private ObjectMapper objectMapper;

  @MockitoBean
  private QuizService quizService;

  @Test
  void startSessionReturnsCreatedWithFirstQuestionWithoutLeakingAnswers() throws Exception {
    Question abilityQuestion = new Question(
        "ability-q-1",
        "ABILITY",
        "Slams the ground in a line, dealing physical damage and slowing enemies.",
        "Aatrox",
        "Q",
        10,
        5);
    QuizSession session = new QuizSession(List.of(abilityQuestion));

    when(quizService.startSession("ABILITY", 5)).thenReturn(session);

    String requestBody = """
        {
          "category": "ABILITY",
          "count": 5
        }
        """;

    mockMvc.perform(post("/api/quiz/sessions")
        .contentType(MediaType.APPLICATION_JSON)
        .content(requestBody))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.sessionId").value(session.getSessionId()))
        .andExpect(jsonPath("$.score").value(0))
        .andExpect(jsonPath("$.answeredCount").value(0))
        .andExpect(jsonPath("$.totalQuestions").value(1))
        .andExpect(jsonPath("$.completed").value(false))
        .andExpect(jsonPath("$.currentQuestion.id").value("ability-q-1"))
        .andExpect(jsonPath("$.currentQuestion.category").value("ABILITY"))
        .andExpect(jsonPath("$.currentQuestion.hasBonusSlot").value(true))
        .andExpect(jsonPath("$.currentQuestion.basePoints").value(10))
        .andExpect(jsonPath("$.currentQuestion.bonusPoints").value(5))
        .andExpect(jsonPath("$.currentQuestion.primaryAnswer").doesNotExist())
        .andExpect(jsonPath("$.currentQuestion.bonusAnswer").doesNotExist());

    verify(quizService).startSession("ABILITY", 5);
  }

  @Test
  void getSessionReturnsCurrentSessionState() throws Exception {
    Question itemQuestion = new Question(
        "item-1",
        "ITEM",
        "Grants stasis for 2.5 seconds.",
        "Zhonya's Hourglass",
        null,
        10,
        0);
    QuizSession session = new QuizSession(List.of(itemQuestion));

    when(quizService.getSession(session.getSessionId())).thenReturn(session);

    mockMvc.perform(get("/api/quiz/sessions/{sessionId}", session.getSessionId()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.sessionId").value(session.getSessionId()))
        .andExpect(jsonPath("$.currentQuestion.id").value("item-1"))
        .andExpect(jsonPath("$.currentQuestion.hasBonusSlot").value(false));
  }

  @Test
  void submitAnswerGradesTypedPrimaryAndBonusSlot() throws Exception {
    AnswerResult expectedResult = new AnswerResult(
        true,
        true,
        15,
        "Aatrox",
        "Q",
        15,
        1,
        1,
        true);

    when(quizService.submitAnswer("sess-123", "ability-q-1", "aatrox", "q"))
        .thenReturn(expectedResult);

    String requestBody = objectMapper.writeValueAsString(
        new SubmitAnswerPayload("ability-q-1", "aatrox", "q"));

    mockMvc.perform(post("/api/quiz/sessions/{sessionId}/answers", "sess-123")
        .contentType(MediaType.APPLICATION_JSON)
        .content(requestBody))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.primaryCorrect").value(true))
        .andExpect(jsonPath("$.bonusCorrect").value(true))
        .andExpect(jsonPath("$.pointsEarned").value(15))
        .andExpect(jsonPath("$.primaryAnswer").value("Aatrox"))
        .andExpect(jsonPath("$.bonusAnswer").value("Q"))
        .andExpect(jsonPath("$.currentScore").value(15))
        .andExpect(jsonPath("$.answeredCount").value(1))
        .andExpect(jsonPath("$.totalQuestions").value(1))
        .andExpect(jsonPath("$.completed").value(true));

    verify(quizService).submitAnswer("sess-123", "ability-q-1", "aatrox", "q");
  }

  @Test
  void submitAnswerWithMissingQuestionIdReturnsBadRequest400() throws Exception {
    String requestBody = """
        {
          "questionId": "ability-q-1",
          "primaryAnswer": "aatrox",
          "bonusSlot": "q"
        }
        """;

    mockMvc.perform(post("/api/quiz/sessions/{sessionId}/answers", "sess-123")
        .contentType(MediaType.APPLICATION_JSON)
        .content(requestBody))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.error").value("Bad Request"))
        .andExpect(jsonPath("$.message").value("questionId is required"))
        .andExpect(jsonPath("$.timestamp").isNotEmpty());
  }

  @Test
  void unknownSessionIdReturnsBadRequest400() throws Exception {
    when(quizService.getSession("unknown-id"))
        .thenThrow(new IllegalArgumentException("Session not found: unknown-id"));

    mockMvc.perform(get("/api/quiz/sessions/{sessionId}", "unknown-id"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.message").value("Session not found: unknown-id"));
  }

  @Test
  void submittingToCompletedSessionReturnsConflict409() throws Exception {
    when(quizService.submitAnswer("sess-done", "item-1", "Zhonya's Hourglass", null))
        .thenThrow(new IllegalStateException("Quiz session is already completed"));

    String requestBody = """
        {
          "questionId": "item-1",
          "primaryAnswer": "Zhonya's Hourglass",
          "bonusSlot": null
        }
        """;

    mockMvc.perform(post("/api/quiz/sessions/{sessionId}/answers", "sess-done")
        .contentType(MediaType.APPLICATION_JSON)
        .content(requestBody))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.status").value(409))
        .andExpect(jsonPath("$.error").value("Conflict"))
        .andExpect(jsonPath("$.message").value("Quiz session is already completed"))
        .andExpect(jsonPath("$.timestamp").isNotEmpty());
  }

  private record SubmitAnswerPayload(String questionId, String primaryAnswer, String bonusSlot) {
  }
}
