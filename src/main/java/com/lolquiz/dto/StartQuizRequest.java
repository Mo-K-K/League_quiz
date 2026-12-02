package com.lolquiz.dto;

public record StartQuizRequest(
    String category,
    Integer count) {
  public String resolvedCategory() {
    return (category == null || category.isBlank()) ? "ALL" : category.trim();
  }

  public int resolvedCount() {
    return (count == null) ? 10 : count;
  }
}
