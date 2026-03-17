window.quizUi = {
    formatTime(totalSeconds) {
        const minutes = String(Math.floor(totalSeconds / 60)).padStart(2, "0");
        const seconds = String(totalSeconds % 60).padStart(2, "0");
        return `${minutes}:${seconds}`;
    },

    renderPalette(questions, answers, currentIndex, visibleIndexes = null) {
        const visibleSet = visibleIndexes ? new Set(visibleIndexes) : null;
        return questions.map((question, index) => {
            const states = ["palette-button"];
            if (index === currentIndex) {
                states.push("current");
            } else if (answers[index] !== null) {
                states.push("answered");
            }
            if (visibleSet && !visibleSet.has(index)) {
                states.push("muted-palette");
            }

            return `
                <button class="${states.join(" ")}" type="button" data-jump="${index}">
                    ${index + 1}
                </button>
            `;
        }).join("");
    },

    renderQuestion(question, index, total, selectedAnswer, isPaused = false) {
        return `
            <article class="question-card">
                <div class="question-topline">
                    <span class="question-index">Question ${index + 1} of ${total}</span>
                    <span class="answered-state">${selectedAnswer ? "Answer selected" : "Waiting for answer"}</span>
                </div>
                <div class="meta-chip-row">
                    <span class="meta-chip">${question.category}</span>
                    <span class="meta-chip subtle-chip">${question.difficulty}</span>
                    ${isPaused ? '<span class="meta-chip warning-chip">Timer Paused</span>' : ''}
                </div>
                <p class="question-text">${question.prompt}</p>
            </article>
            <div class="option-grid">
                ${question.options.map((option, optionIndex) => `
                    <label class="option-card ${selectedAnswer === optionIndex + 1 ? "selected" : ""}">
                        <input type="radio" name="quiz-option" value="${optionIndex + 1}" ${selectedAnswer === optionIndex + 1 ? "checked" : ""} hidden>
                        <span class="option-badge">${String.fromCharCode(65 + optionIndex)}</span>
                        <span class="option-text">${option}</span>
                        <span class="option-check"></span>
                    </label>
                `).join("")}
            </div>
        `;
    },

    renderMeta(question) {
        return `
            <span class="info-badge">${question.category}</span>
            <span class="info-badge muted-badge">${question.difficulty}</span>
        `;
    },

    renderResult(result) {
        const correctPercentage = result.total === 0 ? 0 : Math.round((result.score / result.total) * 100);
        const wrongPercentage = 100 - correctPercentage;

        return `
            <section class="result-panel">
                <article class="result-hero">
                    <p class="section-label">Quiz Completed</p>
                    <h2 class="result-title">Performance Summary</h2>
                    <div class="result-score">${result.score} / ${result.total}</div>
                    <p class="result-copy">
                        Percentage: <strong>${result.percentage}%</strong><br>
                        Rating: <strong>${result.performance}</strong>
                    </p>
                </article>

                <section class="result-stats">
                    <article class="stat-card">
                        <h3>Correct</h3>
                        <p>${result.score}</p>
                    </article>
                    <article class="stat-card">
                        <h3>Wrong</h3>
                        <p>${result.total - result.score}</p>
                    </article>
                    <article class="stat-card">
                        <h3>Completion</h3>
                        <p>100%</p>
                    </article>
                </section>

                <section class="chart-grid">
                    <article class="chart-card">
                        <div class="chart-card-header">
                            <p class="section-label">Score Chart</p>
                            <h3>Overall Accuracy</h3>
                        </div>
                        <div class="donut-wrap">
                            <div class="donut-chart" style="--score:${correctPercentage};">
                                <div class="donut-center">
                                    <strong>${correctPercentage}%</strong>
                                    <span>Correct</span>
                                </div>
                            </div>
                            <div class="chart-legend">
                                <span><i class="legend-swatch correct-swatch"></i> Correct: ${correctPercentage}%</span>
                                <span><i class="legend-swatch wrong-swatch"></i> Wrong: ${wrongPercentage}%</span>
                            </div>
                        </div>
                    </article>

                    <article class="chart-card">
                        <div class="chart-card-header">
                            <p class="section-label">Category Chart</p>
                            <h3>Category Performance</h3>
                        </div>
                        <div class="bar-chart">
                            ${result.categorySummary.map((item) => {
                                const percent = item.total === 0 ? 0 : Math.round((item.correct / item.total) * 100);
                                return `
                                    <div class="bar-row">
                                        <div class="bar-label-row">
                                            <span>${item.category}</span>
                                            <strong>${item.correct}/${item.total}</strong>
                                        </div>
                                        <div class="bar-track">
                                            <div class="bar-fill" style="width:${percent}%"></div>
                                        </div>
                                    </div>
                                `;
                            }).join("")}
                        </div>
                    </article>
                </section>

                <section class="category-summary-grid">
                    ${result.categorySummary.map((item) => `
                        <article class="stat-card">
                            <h3>${item.category}</h3>
                            <p>${item.correct} / ${item.total}</p>
                        </article>
                    `).join("")}
                </section>

                <section class="review-list">
                    ${result.review.map((item) => `
                        <article class="review-card ${item.isCorrect ? "correct-review" : "wrong-review"}">
                            <p class="section-label">Question ${item.id} | ${item.category}</p>
                            <h3>${item.prompt}</h3>
                            <p class="review-meta">
                                Difficulty: <strong>${item.difficulty}</strong><br>
                                Your answer: <strong>${item.selectedText}</strong><br>
                                Correct answer: <strong>${item.correctText}</strong><br>
                                Result: <strong>${item.isCorrect ? "Correct" : "Incorrect"}</strong><br>
                                Explanation: <strong>${item.explanation}</strong>
                            </p>
                        </article>
                    `).join("")}
                </section>
            </section>
        `;
    },

    renderLeaderboard(entries, studentName) {
        if (!entries.length) {
            return `<p class="helper-text">No leaderboard entries yet.</p>`;
        }

        return entries.slice(0, 10).map(entry => `
            <article class="leaderboard-item ${entry.studentName === studentName ? "active-leader" : ""}">
                <div>
                    <strong>#${entry.rank} ${entry.studentName}</strong>
                    <p>${entry.score}/${entry.total} | ${entry.percentage}%</p>
                </div>
                <span>${entry.submittedAt}</span>
            </article>
        `).join("");
    },

    renderCertificate(result) {
        return `
            <article class="certificate-sheet" id="certificate-sheet">
                <p class="section-label">Certificate Of Achievement</p>
                <h3>${result.studentName}</h3>
                <p class="certificate-copy">
                    This certifies that the student successfully completed the Java Quiz Portal assessment.
                </p>
                <div class="certificate-meta">
                    <span>Score: ${result.score} / ${result.total}</span>
                    <span>Percentage: ${result.percentage}%</span>
                    <span>Grade: ${result.performance}</span>
                    <span>Certificate ID: ${result.certificateId}</span>
                    <span>Date: ${result.submittedAt}</span>
                </div>
            </article>
        `;
    },

    renderEmptyState() {
        return `
            <div class="empty-state">
                <h3>No matching questions</h3>
                <p class="helper-text">Try changing the category, status, or search text.</p>
            </div>
        `;
    }
};
