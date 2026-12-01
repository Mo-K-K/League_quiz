package com.lolquiz.service;

import com.lolquiz.model.AnswerResult;
import com.lolquiz.model.Question;
import com.lolquiz.model.QuizSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuizServiceTest {

  private QuizService quizService;
  private Question abilityQuestion;
  private Question itemQuestion;

  @BeforeEach
  void setUp() {
    abilityQuestion = new Question(
        "ability-w-1",
        "ABILITY",
        "Dashes forward and slams the ground, dealing physical damage and knocking enemies up.",
        "Aatrox",
        "W",
        10,
        5);

    itemQuestion = new Question(
        "item-1",
        "ITEM",
        "Grants stasis for 2.5 seconds, rendering the champion invulnerable and untargetable.",
        "Zhonya's Hourglass",
        null,
        10,
        0);

    quizService = new QuizService(List.of(abilityQuestion, itemQuestion));
  }

  @Test
  void primaryAndBonusCorrectAwardsBothBaseAndBonusPoints() {
    QuizSession session = quizService.startSession("ABILITY", 1);
    assertEquals(1, session.getQuestions().size());
    assertFalse(session.isCompleted());

    AnswerResult result = quizService.submitAnswer(
        session.getSessionId(),
        abilityQuestion.id(),
        "  aatrox ",
        "w");

    assertTrue(result.primaryCorrect());
    assertTrue(result.bonusCorrect());
    assertEquals(15, result.pointsEarned());
    assertEquals(15, result.currentScore());
    assertEquals(1, result.answeredCount());
    assertEquals(1, result.totalQuestions());
    assertEquals("Aatrox", result.primaryAnswer());
    assertEquals("W", result.bonusAnswer());
    assertTrue(result.completed());
    assertTrue(session.isCompleted());
  }

  @Test
  void primaryCorrectWithWrongOrBlankBonusAwardsOnlyBasePoints() {
    QuizSession session = quizService.startSession("ABILITY", 1);

    AnswerResult result = quizService.submitAnswer(
        session.getSessionId(),
        abilityQuestion.id(),
        "AATROX",
        "Q");

    assertTrue(result.primaryCorrect());
    assertFalse(result.bonusCorrect());
    assertEquals(10, result.pointsEarned());
    assertEquals(10, result.currentScore());
    assertTrue(result.completed());
  }

  @Test
  void wrongPrimaryAnswerScoresZeroEvenIfBonusMatches() {
    QuizSession session = quizService.startSession("ABILITY", 1);

    AnswerResult result = quizService.submitAnswer(
        session.getSessionId(),
        abilityQuestion.id(),
        "Riven",
        "W");

    assertFalse(result.primaryCorrect());
    assertTrue(result.bonusCorrect());
    assertEquals(5, result.pointsEarned());
    assertEquals(5, result.currentScore());
    assertTrue(result.completed());
  }

  @Test
  void itemQuestionIgnoresBonusSlotAndNormalizesPunctuation() {
    QuizSession session = quizService.startSession("ITEM", 1);

    AnswerResult result = quizService.submitAnswer(
        session.getSessionId(),
        itemQuestion.id(),
        "zhonyas hourglass",
        "R");

    assertTrue(result.primaryCorrect());
    assertFalse(result.bonusCorrect());
    assertEquals(10, result.pointsEarned());
    assertEquals(10, result.currentScore());
    assertTrue(result.completed());
  }

  @Test
  void allCategoryIncludesBothAbilityAndItemQuestions() {
    QuizSession session = quizService.startSession("ALL", 10);

    assertNotNull(session.getSessionId());
    assertEquals(2, session.getQuestions().size());
  }

  @Test
  void wrongQuestionOrderThrowsIllegalArgumentException() {
    QuizSession allSession = quizService.startSession("ALL", 2);
    Question first = allSession.getCurrentQuestion();
    Question second = allSession.getQuestions().get(1);

    assertThrows(
        IllegalArgumentException.class,
        () -> quizService.submitAnswer(allSession.getSessionId(), second.id(), "Test", null));
    assertEquals(first.id(), allSession.getCurrentQuestion().id());
    assertEquals(0, allSession.getScore());
  }

  @Test
  void submittingAfterCompletionThrowsIllegalStateException() {
    QuizSession session = quizService.startSession("ITEM", 1);
    quizService.submitAnswer(session.getSessionId(), itemQuestion.id(), "Zhonya's Hourglass", null);

    assertThrows(
        IllegalStateException.class,
        () -> quizService.submitAnswer(session.getSessionId(), itemQuestion.id(), "Zhonya's Hourglass", null));
  }

  @ParameterizedTest
  @ValueSource(ints = { 0, -1, -10 })
  void nonPositiveCountThrowsIllegalArgumentException(int invalidCount) {
    assertThrows(
        IllegalArgumentException.class,
        () -> quizService.startSession("ALL", invalidCount));
  }

  @Test
  void unknownSessionIdThrowsIllegalArgumentException() {
    assertThrows(
        IllegalArgumentException.class,
        () -> quizService.submitAnswer("missing-session", "item-1", "Zhonya's Hourglass", null));
  }
}
