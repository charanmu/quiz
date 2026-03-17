const state = {
    questions: [],
    currentIndex: 0,
    answers: [],
    visibleIndexes: [],
    timerSeconds: window.quizConfig.quizDurationSeconds,
    durationSeconds: window.quizConfig.quizDurationSeconds,
    timerId: null,
    completed: false,
    result: null,
    isPaused: false,
    isPracticeMode: false,
    shuffled: false,
    filters: {
        category: "All",
        status: "All",
        search: ""
    }
};

window.quizState = {
    studentName: ""
};

const questionContainer = document.getElementById("question-container");
const quizTitle = document.getElementById("quiz-title");
const progressPill = document.getElementById("progress-pill");
const progressBar = document.getElementById("progress-bar");
const prevButton = document.getElementById("prev-btn");
const nextButton = document.getElementById("next-btn");
const timerText = document.getElementById("timer-text");
const timePill = document.getElementById("time-pill");
const heroTotal = document.getElementById("hero-total");
const heroAnswered = document.getElementById("hero-answered");
const heroCategories = document.getElementById("hero-categories");
const heroDescription = document.getElementById("hero-description");
const palette = document.getElementById("palette");
const questionMeta = document.getElementById("question-meta");
const completionRate = document.getElementById("completion-rate");
const currentCategory = document.getElementById("current-category");
const saveButton = document.getElementById("save-btn");
const clearButton = document.getElementById("clear-btn");
const pauseButton = document.getElementById("pause-btn");
const loginForm = document.getElementById("login-form");
const loginPanel = document.getElementById("login-panel");
const portalContent = document.getElementById("portal-content");
const studentNameInput = document.getElementById("student-name");
const leaderboardPanel = document.getElementById("leaderboard-panel");
const adminForm = document.getElementById("admin-form");
const adminMessage = document.getElementById("admin-message");
const certificatePreview = document.getElementById("certificate-preview");
const printCertificateButton = document.getElementById("print-certificate-btn");
const downloadResultButton = document.getElementById("download-result-btn");
const categoryFilter = document.getElementById("category-filter");
const statusFilter = document.getElementById("status-filter");
const questionSearch = document.getElementById("question-search");
const answeredInsight = document.getElementById("answered-insight");
const pendingInsight = document.getElementById("pending-insight");
const accuracyInsight = document.getElementById("accuracy-insight");
const visibleInsight = document.getElementById("visible-insight");
const themeToggleButton = document.getElementById("theme-toggle-btn");
const shuffleButton = document.getElementById("shuffle-btn");
const practiceButton = document.getElementById("practice-btn");

async function initializeQuiz() {
    try {
        clearInterval(state.timerId);
        const data = await window.quizApi.getQuestions();
        state.questions = data.questions;
        state.durationSeconds = data.durationSeconds ?? window.quizConfig.quizDurationSeconds;
        state.timerSeconds = state.durationSeconds;
        state.answers = new Array(state.questions.length).fill(null);
        restorePreferences();
        restoreSession();
        populateCategoryFilter(data.categories || [...new Set(state.questions.map(question => question.category))]);
        heroTotal.textContent = data.totalQuestions ?? state.questions.length;
        heroCategories.textContent = new Set(state.questions.map(question => question.category)).size;
        heroDescription.textContent = data.description;
        startTimer();
        renderQuiz();
    } catch (error) {
        showError(error.message || "Unable to load the quiz. Please restart the Java server and try again.");
        return;
    }

    try {
        await loadLeaderboard();
    } catch (error) {
        leaderboardPanel.innerHTML = `<p class="helper-text">Leaderboard is temporarily unavailable.</p>`;
    }
}

function startTimer() {
    updateTimerDisplay();
    state.timerId = window.setInterval(() => {
        if (state.completed) {
            clearInterval(state.timerId);
            return;
        }

        if (state.isPaused) {
            return;
        }

        state.timerSeconds -= 1;
        updateTimerDisplay();

        if (state.timerSeconds <= 0) {
            clearInterval(state.timerId);
            submitQuiz();
        }
    }, 1000);
}

function updateTimerDisplay() {
    const formatted = window.quizUi.formatTime(Math.max(state.timerSeconds, 0));
    timerText.textContent = formatted;
    timePill.textContent = formatted;
}

function renderQuiz() {
    applyFilters();
    syncCurrentIndexWithVisibleQuestions();
    if (!state.visibleIndexes.length) {
        renderEmptyFilteredState();
        return;
    }

    const question = state.questions[state.currentIndex];
    const answeredCount = state.answers.filter(answer => answer !== null).length;
    const currentVisiblePosition = state.visibleIndexes.indexOf(state.currentIndex);
    const isLastQuestion = currentVisiblePosition === state.visibleIndexes.length - 1;
    const completion = Math.round((answeredCount / state.questions.length) * 100);
    const visibleCount = state.visibleIndexes.length;

    heroAnswered.textContent = answeredCount;
    quizTitle.textContent = `Question ${state.currentIndex + 1}`;
    progressPill.textContent = `${answeredCount} / ${state.questions.length}`;
    progressBar.style.width = `${(answeredCount / state.questions.length) * 100}%`;
    completionRate.textContent = `${completion}%`;
    currentCategory.textContent = question.category;
    questionMeta.innerHTML = window.quizUi.renderMeta(question);
    answeredInsight.textContent = answeredCount;
    pendingInsight.textContent = state.questions.length - answeredCount;
    accuracyInsight.textContent = state.result ? `${state.result.percentage}%` : "-";
    visibleInsight.textContent = visibleCount;

    questionContainer.innerHTML = window.quizUi.renderQuestion(
        question,
        state.currentIndex,
        state.questions.length,
        state.answers[state.currentIndex],
        state.isPaused
    );

    palette.innerHTML = window.quizUi.renderPalette(state.questions, state.answers, state.currentIndex, state.visibleIndexes);

    document.querySelectorAll(".option-card").forEach((card, index) => {
        card.addEventListener("click", () => selectOption(index + 1));
    });

    document.querySelectorAll("[data-jump]").forEach(button => {
        button.addEventListener("click", event => {
            state.currentIndex = Number(event.currentTarget.dataset.jump);
            renderQuiz();
        });
    });

    prevButton.disabled = state.currentIndex === 0;
    nextButton.textContent = isLastQuestion ? "Submit Quiz" : "Next";
    pauseButton.textContent = state.isPaused ? "Resume Timer" : "Pause Timer";
    practiceButton.textContent = state.isPracticeMode ? "Exit Practice" : "Practice Mode";
    themeToggleButton.textContent = document.body.classList.contains("dark-theme") ? "Light Mode" : "Dark Mode";
    shuffleButton.textContent = state.shuffled ? "Shuffle On" : "Shuffle Questions";
    persistSession();
}

function selectOption(optionNumber) {
    state.answers[state.currentIndex] = optionNumber;
    renderQuiz();
}

function goToPrevious() {
    const currentVisiblePosition = state.visibleIndexes.indexOf(state.currentIndex);
    if (currentVisiblePosition > 0) {
        state.currentIndex = state.visibleIndexes[currentVisiblePosition - 1];
        renderQuiz();
    }
}

async function goToNext() {
    if (state.answers[state.currentIndex] === null) {
        alert("Please select an answer before continuing.");
        return;
    }

    const currentVisiblePosition = state.visibleIndexes.indexOf(state.currentIndex);
    if (currentVisiblePosition < state.visibleIndexes.length - 1) {
        state.currentIndex = state.visibleIndexes[currentVisiblePosition + 1];
        renderQuiz();
        return;
    }

    await submitQuiz();
}

async function submitQuiz() {
    if (state.completed) {
        return;
    }

    try {
        state.completed = true;
        clearInterval(state.timerId);
        const result = await window.quizApi.submitAnswers(state.answers);
        state.result = result;
        localStorage.removeItem(window.quizConfig.storageKey);
        renderResult(result);
        renderCertificate(result);
    } catch (error) {
        state.completed = false;
        showError(error.message || "The quiz could not be submitted. Please try again.");
        return;
    }

    try {
        await loadLeaderboard();
    } catch (error) {
        leaderboardPanel.innerHTML = `<p class="helper-text">Result saved, but leaderboard refresh failed.</p>`;
    }
}

function renderResult(result) {
    const answeredCount = state.answers.filter(answer => answer !== null).length;

    heroAnswered.textContent = answeredCount;
    quizTitle.textContent = "Result Dashboard";
    progressPill.textContent = `${result.total} / ${result.total}`;
    progressBar.style.width = "100%";
    questionContainer.innerHTML = window.quizUi.renderResult(result);
    palette.innerHTML = "";
    timePill.textContent = "Finished";
    timerText.textContent = "Done";
    completionRate.textContent = "100%";
    currentCategory.textContent = "Completed";
    questionMeta.innerHTML = "";

    prevButton.textContent = "Restart";
    nextButton.style.display = "none";
    prevButton.disabled = false;
    prevButton.onclick = restartQuiz;
}

function restartQuiz() {
    state.currentIndex = 0;
    state.answers = new Array(state.questions.length).fill(null);
    state.visibleIndexes = [];
    state.timerSeconds = state.durationSeconds;
    state.completed = false;
    state.result = null;
    state.isPaused = false;
    state.isPracticeMode = false;
    state.filters.category = "All";
    state.filters.status = "All";
    state.filters.search = "";
    categoryFilter.value = "All";
    statusFilter.value = "All";
    questionSearch.value = "";
    prevButton.textContent = "Previous";
    prevButton.onclick = goToPrevious;
    nextButton.style.display = "inline-flex";
    clearInterval(state.timerId);
    localStorage.removeItem(window.quizConfig.storageKey);
    startTimer();
    renderQuiz();
    certificatePreview.innerHTML = `<p class="helper-text">Finish the quiz to unlock the certificate preview.</p>`;
}

function persistSession() {
    const payload = {
        currentIndex: state.currentIndex,
        answers: state.answers,
        timerSeconds: state.timerSeconds,
        isPaused: state.isPaused,
        isPracticeMode: state.isPracticeMode,
        shuffled: state.shuffled,
        filters: state.filters
    };
    localStorage.setItem(window.quizConfig.storageKey, JSON.stringify(payload));
}

function restoreSession() {
    const saved = localStorage.getItem(window.quizConfig.storageKey);
    if (!saved) {
        return;
    }

    try {
        const parsed = JSON.parse(saved);
        if (Array.isArray(parsed.answers) && parsed.answers.length === state.questions.length) {
            state.answers = parsed.answers;
        }
        if (typeof parsed.currentIndex === "number") {
            state.currentIndex = Math.min(Math.max(parsed.currentIndex, 0), state.questions.length - 1);
        }
        if (typeof parsed.timerSeconds === "number" && parsed.timerSeconds > 0) {
            state.timerSeconds = parsed.timerSeconds;
        }
        if (typeof parsed.isPaused === "boolean") {
            state.isPaused = parsed.isPaused;
        }
        if (typeof parsed.isPracticeMode === "boolean") {
            state.isPracticeMode = parsed.isPracticeMode;
        }
        if (typeof parsed.shuffled === "boolean") {
            state.shuffled = parsed.shuffled;
        }
        if (parsed.filters) {
            state.filters = {
                category: parsed.filters.category || "All",
                status: parsed.filters.status || "All",
                search: parsed.filters.search || ""
            };
        }
    } catch (error) {
        localStorage.removeItem(window.quizConfig.storageKey);
    }
}

function persistPreferences() {
    const payload = {
        darkMode: document.body.classList.contains("dark-theme")
    };
    localStorage.setItem(window.quizConfig.preferenceKey, JSON.stringify(payload));
}

function restorePreferences() {
    const saved = localStorage.getItem(window.quizConfig.preferenceKey);
    if (!saved) {
        return;
    }
    try {
        const parsed = JSON.parse(saved);
        document.body.classList.toggle("dark-theme", Boolean(parsed.darkMode));
    } catch (error) {
        localStorage.removeItem(window.quizConfig.preferenceKey);
    }
}

function saveProgress() {
    if (!window.quizState.studentName) {
        alert("Enter your student name first.");
        return;
    }
    persistSession();
    saveButton.textContent = "Saved";
    window.setTimeout(() => {
        saveButton.textContent = "Save Progress";
    }, 1200);
}

function clearSavedProgress() {
    localStorage.removeItem(window.quizConfig.storageKey);
    clearButton.textContent = "Cleared";
    window.setTimeout(() => {
        clearButton.textContent = "Clear Saved";
    }, 1200);
}

function showError(message) {
    quizTitle.textContent = "Quiz Unavailable";
    questionContainer.innerHTML = `<div class="error-message">${message}</div>`;
    palette.innerHTML = "";
    prevButton.style.display = "none";
    nextButton.style.display = "none";
    pauseButton.style.display = "none";
    questionMeta.innerHTML = "";
}

function renderCertificate(result) {
    certificatePreview.innerHTML = window.quizUi.renderCertificate(result);
}

async function loadLeaderboard() {
    const data = await window.quizApi.getLeaderboard();
    leaderboardPanel.innerHTML = window.quizUi.renderLeaderboard(data.entries, window.quizState.studentName);
}

function handleLogin(event) {
    event.preventDefault();
    const value = studentNameInput.value.trim();
    if (!value) {
        return;
    }
    window.quizState.studentName = value;
    loginPanel.classList.add("hidden-panel");
    portalContent.classList.remove("locked");
}

function populateCategoryFilter(categories) {
    categoryFilter.innerHTML = `<option value="All">All Categories</option>` +
        categories.map(category => `<option value="${category}">${category}</option>`).join("");
    categoryFilter.value = state.filters.category;
    statusFilter.value = state.filters.status;
    questionSearch.value = state.filters.search;
}

function applyFilters() {
    state.visibleIndexes = state.questions
        .map((question, index) => ({ question, index }))
        .filter(({ question, index }) => {
            const effectiveCategory = state.isPracticeMode && state.filters.category !== "All" ? state.filters.category : state.filters.category;
            const matchesCategory = effectiveCategory === "All" || question.category === effectiveCategory;
            const answer = state.answers[index];
            const matchesStatus = state.filters.status === "All"
                || (state.filters.status === "Answered" && answer !== null)
                || (state.filters.status === "Pending" && answer === null);
            const search = state.filters.search.trim().toLowerCase();
            const matchesSearch = !search
                || question.prompt.toLowerCase().includes(search)
                || question.category.toLowerCase().includes(search)
                || question.difficulty.toLowerCase().includes(search);
            return matchesCategory && matchesStatus && matchesSearch;
        })
        .map(item => item.index);
}

function syncCurrentIndexWithVisibleQuestions() {
    if (!state.visibleIndexes.length) {
        return;
    }
    if (!state.visibleIndexes.includes(state.currentIndex)) {
        state.currentIndex = state.visibleIndexes[0];
    }
}

function renderEmptyFilteredState() {
    heroAnswered.textContent = state.answers.filter(answer => answer !== null).length;
    visibleInsight.textContent = "0";
    questionContainer.innerHTML = window.quizUi.renderEmptyState();
    palette.innerHTML = window.quizUi.renderPalette(state.questions, state.answers, -1, state.visibleIndexes);
    prevButton.disabled = true;
    nextButton.disabled = true;
    pauseButton.textContent = state.isPaused ? "Resume Timer" : "Pause Timer";
    questionMeta.innerHTML = "";
}

function togglePauseTimer() {
    if (state.completed) {
        return;
    }
    state.isPaused = !state.isPaused;
    if (!state.isPaused) {
        startTimer();
    }
    renderQuiz();
}

function updateFilters() {
    state.filters.category = categoryFilter.value;
    state.filters.status = statusFilter.value;
    state.filters.search = questionSearch.value;
    nextButton.disabled = false;
    renderQuiz();
}

function toggleTheme() {
    const isDark = document.body.classList.toggle("dark-theme");
    themeToggleButton.textContent = isDark ? "Light Mode" : "Dark Mode";
    persistPreferences();
}

function shuffleQuestions() {
    const pairs = state.questions.map((question, index) => ({
        question,
        answer: state.answers[index]
    }));

    for (let i = pairs.length - 1; i > 0; i--) {
        const j = Math.floor(Math.random() * (i + 1));
        [pairs[i], pairs[j]] = [pairs[j], pairs[i]];
    }

    state.questions = pairs.map(pair => pair.question);
    state.answers = pairs.map(pair => pair.answer);
    state.currentIndex = 0;
    state.shuffled = true;
    renderQuiz();
}

function togglePracticeMode() {
    state.isPracticeMode = !state.isPracticeMode;
    if (state.isPracticeMode && state.filters.category === "All") {
        const firstCategory = state.questions[0]?.category ?? "All";
        state.filters.category = firstCategory;
        categoryFilter.value = firstCategory;
    }
    if (!state.isPracticeMode && state.filters.category !== "All") {
        state.filters.category = "All";
        categoryFilter.value = "All";
    }
    renderQuiz();
}

async function handleAdminSubmit(event) {
    event.preventDefault();

    const payload = {
        adminKey: document.getElementById("admin-key").value.trim(),
        prompt: document.getElementById("admin-prompt").value.trim(),
        category: document.getElementById("admin-category").value.trim(),
        difficulty: document.getElementById("admin-difficulty").value,
        options: [
            document.getElementById("admin-option-1").value.trim(),
            document.getElementById("admin-option-2").value.trim(),
            document.getElementById("admin-option-3").value.trim(),
            document.getElementById("admin-option-4").value.trim()
        ],
        correctOption: Number(document.getElementById("admin-correct").value),
        explanation: document.getElementById("admin-explanation").value.trim()
    };

    try {
        const result = await window.quizApi.addQuestion(payload);
        adminMessage.textContent = result.message + " Refreshing quiz data.";
        adminForm.reset();
        await initializeQuiz();
    } catch (error) {
        adminMessage.textContent = error.message;
    }
}

function printCertificate() {
    const sheet = document.getElementById("certificate-sheet");
    if (!sheet) {
        alert("Complete the quiz first to generate the certificate.");
        return;
    }
    const printWindow = window.open("", "_blank");
    printWindow.document.write(`
        <html>
        <head><title>Certificate</title><style>body{font-family:Georgia,serif;padding:40px} .certificate-sheet{border:4px solid #0d7c66;padding:32px;border-radius:20px;text-align:center} .certificate-meta{display:grid;gap:10px;margin-top:20px}</style></head>
        <body>${sheet.outerHTML}</body>
        </html>
    `);
    printWindow.document.close();
    printWindow.print();
}

function downloadResult() {
    if (!state.result) {
        alert("Complete the quiz first to download the result.");
        return;
    }
    const content = [
        `Student Name: ${state.result.studentName}`,
        `Score: ${state.result.score}/${state.result.total}`,
        `Percentage: ${state.result.percentage}%`,
        `Performance: ${state.result.performance}`,
        `Certificate ID: ${state.result.certificateId}`,
        `Submitted At: ${state.result.submittedAt}`
    ].join("\n");
    const blob = new Blob([content], { type: "text/plain" });
    const url = URL.createObjectURL(blob);
    const anchor = document.createElement("a");
    anchor.href = url;
    anchor.download = `${state.result.studentName.replace(/\s+/g, "_")}_result.txt`;
    anchor.click();
    URL.revokeObjectURL(url);
}

prevButton.addEventListener("click", goToPrevious);
nextButton.addEventListener("click", goToNext);
saveButton.addEventListener("click", saveProgress);
clearButton.addEventListener("click", clearSavedProgress);
pauseButton.addEventListener("click", togglePauseTimer);
loginForm.addEventListener("submit", handleLogin);
adminForm.addEventListener("submit", handleAdminSubmit);
printCertificateButton.addEventListener("click", printCertificate);
downloadResultButton.addEventListener("click", downloadResult);
categoryFilter.addEventListener("change", updateFilters);
statusFilter.addEventListener("change", updateFilters);
questionSearch.addEventListener("input", updateFilters);
themeToggleButton.addEventListener("click", toggleTheme);
shuffleButton.addEventListener("click", shuffleQuestions);
practiceButton.addEventListener("click", togglePracticeMode);

initializeQuiz();
portalContent.classList.add("locked");
