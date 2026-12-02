package com.lolquiz;

import com.lolquiz.ddragon.DataDragonClient;
import com.lolquiz.model.AnswerResult;
import com.lolquiz.model.Question;
import com.lolquiz.model.QuizSession;
import com.lolquiz.service.ChampionQuestionGenerator;
import com.lolquiz.service.ItemQuestionGenerator;
import com.lolquiz.service.QuizService;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class QuizConsoleRunner {

  public static void main(String[] args) {
    // 1. Fetch & cache Data Dragon data
    DataDragonClient client = new DataDragonClient();
    ChampionQuestionGenerator abilityGenerator = new ChampionQuestionGenerator(client);
    ItemQuestionGenerator itemGenerator = new ItemQuestionGenerator(client);

    // 2. Build the combined question bank
    List<Question> questionBank = new ArrayList<>();
    questionBank.addAll(abilityGenerator.getOrGenerateQuestions());
    questionBank.addAll(itemGenerator.getOrGenerateQuestions());

    // 3. Pass the question bank into QuizService (no DataDragonClient needed inside
    // QuizService)
    QuizService quizService = new QuizService(questionBank);

    // 4. Play a quick round in the terminal
    QuizSession session = quizService.startSession("ALL", 10);
    try (Scanner scanner = new Scanner(System.in)) {
      while (!session.isCompleted()) {
        Question current = session.getCurrentQuestion();
        System.out.println("\n[" + current.category() + "] " + current.prompt());
        System.out.print("Champion or Item name: ");
        String primaryGuess = scanner.nextLine();

        String bonusGuess = null;
        if (current.bonusAnswer() != null && !current.bonusAnswer().isBlank()) {
          System.out.print("Ability slot (PASSIVE, Q, W, E, R - optional): ");
          bonusGuess = scanner.nextLine();
        }

        AnswerResult result = quizService.submitAnswer(
            session.getSessionId(),
            current.id(),
            primaryGuess,
            bonusGuess);

        System.out.println("Primary correct: " + result.primaryCorrect()
            + " (Answer: " + result.primaryAnswer() + ")");
        if (current.bonusAnswer() != null && !current.bonusAnswer().isBlank()) {
          System.out.println("Bonus correct: " + result.bonusCorrect()
              + " (Slot: " + result.bonusAnswer() + ")");
        }
        System.out.println("Points earned: +" + result.pointsEarned()
            + " | Score: " + result.currentScore()
            + " (" + result.answeredCount() + "/" + result.totalQuestions() + ")");
      }
    }
  }
}
