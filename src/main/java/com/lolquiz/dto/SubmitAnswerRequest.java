package com.lolquiz.dto;

public record SubmitAnswerRequest(
    String questionId,
    String primaryAnswer,
    String bonusSlot) {
}
