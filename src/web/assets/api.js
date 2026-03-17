window.quizApi = {
    async getQuestions() {
        return requestJson("/api/questions");
    },

    async submitAnswers(answers) {
        return requestJson("/api/submit", {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify({
                studentName: window.quizState.studentName,
                answers
            })
        });
    },

    async getLeaderboard() {
        return requestJson("/api/leaderboard");
    },

    async addQuestion(payload) {
        return requestJson("/api/admin/question", {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify(payload)
        });
    },

    async healthCheck() {
        return requestJson("/api/health", {}, 1);
    }
};

async function requestJson(url, options = {}, retries = 2) {
    let lastError;

    for (let attempt = 0; attempt <= retries; attempt++) {
        try {
            const response = await fetch(url, {
                cache: "no-store",
                ...options
            });

            if (!response.ok) {
                throw new Error(await readApiError(response, "Request failed."));
            }

            return response.json();
        } catch (error) {
            lastError = error;
            if (attempt < retries) {
                await delay(400);
                continue;
            }
        }
    }

    if (lastError instanceof TypeError) {
        throw new Error("Connection to the Java server was lost. Keep run-quiz.bat open and refresh the page.");
    }

    throw lastError;
}

async function readApiError(response, fallback) {
    try {
        const data = await response.json();
        return data.message || fallback;
    } catch (error) {
        return fallback;
    }
}

function delay(ms) {
    return new Promise(resolve => window.setTimeout(resolve, ms));
}
