const API_BASE = "/api/quiz";

const state = {
  sessionId: null,
  currentQuestion: null,
  lastResult: null,
  score: 0,
  answeredCount: 0,
  totalQuestions: 0,
  awaitingNext: false,
};

// DOM elements
const hud = document.getElementById("hud");
const hudProgress = document.getElementById("hud-progress");
const hudScore = document.getElementById("hud-score");

const setupView = document.getElementById("setup-view");
const startForm = document.getElementById("start-form");
const categorySelect = document.getElementById("category-select");
const countSelect = document.getElementById("count-select");
const startBtn = document.getElementById("start-btn");
const setupError = document.getElementById("setup-error");

const quizView = document.getElementById("quiz-view");
const questionCategory = document.getElementById("question-category");
const questionPoints = document.getElementById("question-points");
const questionPrompt = document.getElementById("question-prompt");
const answerForm = document.getElementById("answer-form");
const primaryLabel = document.getElementById("primary-label");
const primaryInput = document.getElementById("primary-input");
const bonusGroup = document.getElementById("bonus-group");
const bonusSelect = document.getElementById("bonus-select");
const submitBtn = document.getElementById("submit-btn");
const restartFromQuizBtn = document.getElementById("restart-from-quiz-btn");
const quizError = document.getElementById("quiz-error");

const feedbackBox = document.getElementById("feedback-box");
const feedbackHeadline = document.getElementById("feedback-headline");
const feedbackDetails = document.getElementById("feedback-details");
const nextBtn = document.getElementById("next-btn");

const summaryView = document.getElementById("summary-view");
const summaryScore = document.getElementById("summary-score");
const summaryBreakdown = document.getElementById("summary-breakdown");
const playAgainBtn = document.getElementById("play-again-btn");

function showView(viewName) {
  setupView.classList.toggle("hidden", viewName !== "setup");
  quizView.classList.toggle("hidden", viewName !== "quiz");
  summaryView.classList.toggle("hidden", viewName !== "summary");
  hud.classList.toggle("hidden", viewName === "setup");
}

function updateHud() {
  const displayQuestionNum = Math.min(state.answeredCount + 1, state.totalQuestions);
  hudProgress.textContent = `Question ${displayQuestionNum} / ${state.totalQuestions}`;
  hudScore.textContent = `Score: ${state.score}`;
}

function showError(el, message) {
  el.textContent = message;
  el.classList.remove("hidden");
}

function hideError(el) {
  el.textContent = "";
  el.classList.add("hidden");
}

function renderQuestion(question) {
  state.currentQuestion = question;
  state.lastResult = null;
  state.awaitingNext = false;

  hideError(quizError);
  feedbackBox.classList.add("hidden");
  feedbackBox.classList.remove("good", "partial", "wrong");

  questionCategory.textContent = question.category;
  if (question.hasBonusSlot) {
    questionPoints.textContent = `+${question.basePoints} pts (+${question.bonusPoints} slot bonus)`;
    primaryLabel.textContent = "Champion Name";
    primaryInput.placeholder = "Enter champion name...";
    bonusGroup.classList.remove("hidden");
    bonusSelect.value = "";
    bonusSelect.disabled = false;
  } else {
    questionPoints.textContent = `+${question.basePoints} pts`;
    primaryLabel.textContent = "Item Name";
    primaryInput.placeholder = "Enter item name...";
    bonusGroup.classList.add("hidden");
    bonusSelect.value = "";
    bonusSelect.disabled = true;
  }

  questionPrompt.textContent = question.prompt;
  primaryInput.value = "";
  primaryInput.disabled = false;
  submitBtn.disabled = false;

  updateHud();
  showView("quiz");
  primaryInput.focus();
}

function renderFeedback(result) {
  state.lastResult = result;
  state.awaitingNext = true;
  state.score = result.currentScore;
  state.answeredCount = result.answeredCount;
  state.totalQuestions = result.totalQuestions;

  primaryInput.disabled = true;
  bonusSelect.disabled = true;
  submitBtn.disabled = true;
  updateHud();

  feedbackBox.classList.remove("hidden", "good", "partial", "wrong");

  const hasBonus = Boolean(result.bonusAnswer);
  if (result.primaryCorrect && (!hasBonus || result.bonusCorrect)) {
    feedbackBox.classList.add("good");
    feedbackHeadline.textContent = `Spot on! +${result.pointsEarned} pts`;
  } else if (result.primaryCorrect) {
    feedbackBox.classList.add("partial");
    feedbackHeadline.textContent = `Champion right, slot missed! +${result.pointsEarned} pts`;
  } else {
    feedbackBox.classList.add("wrong");
    feedbackHeadline.textContent = `Not quite (+${result.pointsEarned} pts)`;
  }

  let details = `Answer: ${result.primaryAnswer}`;
  if (hasBonus) {
    details += ` · Slot: ${result.bonusAnswer} (${result.bonusCorrect ? "bonus earned" : "no bonus"})`;
  }
  feedbackDetails.textContent = details;

  nextBtn.textContent = result.completed ? "View Final Summary" : "Next Question";
  nextBtn.focus();
}

function renderSummary() {
  summaryScore.textContent = `Final Score: ${state.score} pts`;
  summaryBreakdown.textContent =
    `Completed ${state.answeredCount} of ${state.totalQuestions} questions.`;
  showView("summary");
}

async function parseErrorMessage(response) {
  try {
    const body = await response.json();
    if (body && body.message) {
      return body.message;
    }
  } catch (_) {
    // Fallback if response wasn't JSON
  }
  return `Request failed (${response.status})`;
}

startForm.addEventListener("submit", async (event) => {
  event.preventDefault();
  hideError(setupError);
  startBtn.disabled = true;

  try {
    const payload = {
      category: categorySelect.value,
      count: Number(countSelect.value),
    };

    const response = await fetch(`${API_BASE}/sessions`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    });

    if (!response.ok) {
      throw new Error(await parseErrorMessage(response));
    }

    const sessionState = await response.json();
    state.sessionId = sessionState.sessionId;
    state.score = sessionState.score;
    state.answeredCount = sessionState.answeredCount;
    state.totalQuestions = sessionState.totalQuestions;

    if (sessionState.completed || !sessionState.currentQuestion) {
      renderSummary();
    } else {
      renderQuestion(sessionState.currentQuestion);
    }
  } catch (err) {
    showError(setupError, err.message || "Could not start quiz session.");
  } finally {
    startBtn.disabled = false;
  }
});

answerForm.addEventListener("submit", async (event) => {
  event.preventDefault();
  if (state.awaitingNext || !state.currentQuestion) {
    return;
  }

  hideError(quizError);
  submitBtn.disabled = true;

  try {
    const bonusValue = state.currentQuestion.hasBonusSlot && bonusSelect.value !== ""
      ? bonusSelect.value
      : null;

    const payload = {
      questionId: state.currentQuestion.id,
      primaryAnswer: primaryInput.value.trim(),
      bonusSlot: bonusValue,
    };

    const response = await fetch(`${API_BASE}/sessions/${encodeURIComponent(state.sessionId)}/answers`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    });

    if (!response.ok) {
      throw new Error(await parseErrorMessage(response));
    }

    const result = await response.json();
    renderFeedback(result);
  } catch (err) {
    submitBtn.disabled = false;
    showError(quizError, err.message || "Failed to submit answer.");
  }
});

async function advanceAfterFeedback() {
  if (!state.awaitingNext || !state.lastResult) {
    return;
  }

  if (state.lastResult.completed) {
    renderSummary();
    return;
  }

  nextBtn.disabled = true;
  hideError(quizError);

  try {
    const response = await fetch(`${API_BASE}/sessions/${encodeURIComponent(state.sessionId)}`);
    if (!response.ok) {
      throw new Error(await parseErrorMessage(response));
    }

    const sessionState = await response.json();
    state.score = sessionState.score;
    state.answeredCount = sessionState.answeredCount;
    state.totalQuestions = sessionState.totalQuestions;

    if (sessionState.completed || !sessionState.currentQuestion) {
      renderSummary();
    } else {
      renderQuestion(sessionState.currentQuestion);
    }
  } catch (err) {
    showError(quizError, err.message || "Could not load next question.");
  } finally {
    nextBtn.disabled = false;
  }
}

nextBtn.addEventListener("click", advanceAfterFeedback);

feedbackBox.addEventListener("keydown", (event) => {
  if (event.key === "Enter" && state.awaitingNext) {
    event.preventDefault();
    advanceAfterFeedback();
  }
});

restartFromQuizBtn.addEventListener("click", () => {
  state.sessionId = null;
  state.currentQuestion = null;
  state.lastResult = null;
  state.awaitingNext = false;
  showView("setup");
});

playAgainBtn.addEventListener("click", () => {
  showView("setup");
});

showView("setup");
