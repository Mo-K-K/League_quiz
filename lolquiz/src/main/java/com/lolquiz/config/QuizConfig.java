package com.lolquiz.config;

import com.lolquiz.ddragon.DataDragonClient;
import com.lolquiz.model.Question;
import com.lolquiz.service.ChampionQuestionGenerator;
import com.lolquiz.service.ItemQuestionGenerator;
import com.lolquiz.service.QuizService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

@Configuration
public class QuizConfig {

  @Bean
  public DataDragonClient dataDragonClient() {
    return new DataDragonClient();
  }

  @Bean
  public ChampionQuestionGenerator championQuestionGenerator(DataDragonClient client) {
    return new ChampionQuestionGenerator(client);
  }

  @Bean
  public ItemQuestionGenerator itemQuestionGenerator(DataDragonClient client) {
    return new ItemQuestionGenerator(client);
  }

  @Bean
  public QuizService quizService(
      ChampionQuestionGenerator championGenerator,
      ItemQuestionGenerator itemGenerator) {
    List<Question> questionBank = new ArrayList<>();
    questionBank.addAll(championGenerator.getOrGenerateQuestions());
    questionBank.addAll(itemGenerator.getOrGenerateQuestions());
    return new QuizService(questionBank);
  }
}
