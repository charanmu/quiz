package quizapp;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.awt.Desktop;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class QuizWebServer {
    private static final String ADMIN_KEY = "JAVA-ADMIN-2026";
    private static final int QUIZ_DURATION_SECONDS = 900;
    private static final Pattern ANSWERS_PATTERN = Pattern.compile("\"answers\"\\s*:\\s*\\[(.*?)]", Pattern.DOTALL);
    private static final Pattern NUMBER_PATTERN = Pattern.compile("-?\\d+");
    private static final Pattern STRING_PATTERN_TEMPLATE = Pattern.compile("\"%s\"\\s*:\\s*\"(.*?)\"", Pattern.DOTALL);

    private final int port;
    private final QuizRepository repository;

    public QuizWebServer(int port, QuizRepository repository) {
        this.port = port;
        this.repository = repository;
    }

    public void start() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
            server.createContext("/", new StaticFileHandler());
            server.createContext("/api/health", this::handleHealth);
            server.createContext("/api/questions", this::handleQuestions);
            server.createContext("/api/submit", this::handleSubmit);
            server.createContext("/api/leaderboard", this::handleLeaderboard);
            server.createContext("/api/admin/question", this::handleAddQuestion);
            server.setExecutor(Executors.newFixedThreadPool(4));
            server.start();

            int actualPort = server.getAddress().getPort();
            String url = "http://localhost:" + actualPort;
            System.out.println("Quiz website started at " + url);
            openBrowser(url);
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to start the quiz web server.", exception);
        }
    }

    private void handleQuestions(HttpExchange exchange) throws IOException {
        try {
            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendMethodNotAllowed(exchange);
                return;
            }

            List<Question> questions = repository.getQuestions();
            Set<String> categories = new LinkedHashSet<>();
            Map<String, Integer> difficultyCounts = new LinkedHashMap<>();

            for (Question question : questions) {
                categories.add(question.getCategory());
                difficultyCounts.merge(question.getDifficulty(), 1, Integer::sum);
            }

            StringBuilder builder = new StringBuilder();
            builder.append("{")
                    .append("\"title\":\"Java Quiz Portal\",")
                    .append("\"description\":\"Test your Java fundamentals, OOP, collections, control flow, and exception handling skills.\",")
                    .append("\"durationSeconds\":").append(QUIZ_DURATION_SECONDS).append(',')
                    .append("\"totalQuestions\":").append(questions.size()).append(',')
                    .append("\"categories\":[");

            int categoryCounter = 0;
            for (String category : categories) {
                if (categoryCounter > 0) {
                    builder.append(',');
                }
                builder.append("\"").append(escapeJson(category)).append("\"");
                categoryCounter++;
            }

            builder.append("],\"difficultySummary\":[");

            int difficultyCounter = 0;
            for (Map.Entry<String, Integer> difficultyEntry : difficultyCounts.entrySet()) {
                if (difficultyCounter > 0) {
                    builder.append(',');
                }
                builder.append("{")
                        .append("\"difficulty\":\"").append(escapeJson(difficultyEntry.getKey())).append("\",")
                        .append("\"count\":").append(difficultyEntry.getValue())
                        .append("}");
                difficultyCounter++;
            }

            builder.append("],")
                    .append("\"questions\":[");

            for (int i = 0; i < questions.size(); i++) {
                Question question = questions.get(i);
                if (i > 0) {
                    builder.append(',');
                }

                builder.append("{\"id\":").append(i + 1)
                        .append(",\"prompt\":\"").append(escapeJson(question.getPrompt())).append('"')
                        .append(",\"category\":\"").append(escapeJson(question.getCategory())).append('"')
                        .append(",\"difficulty\":\"").append(escapeJson(question.getDifficulty())).append('"')
                        .append(",\"explanation\":\"").append(escapeJson(question.getExplanation())).append('"')
                        .append(",\"options\":[");

                List<String> options = question.getOptions();
                for (int j = 0; j < options.size(); j++) {
                    if (j > 0) {
                        builder.append(',');
                    }
                    builder.append('"').append(escapeJson(options.get(j))).append('"');
                }

                builder.append("]}");
            }

            builder.append("]}");
            sendJson(exchange, 200, builder.toString());
        } catch (Exception exception) {
            sendJson(exchange, 500, "{\"message\":\"Failed to load quiz data.\"}");
        }
    }

    private void handleHealth(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendMethodNotAllowed(exchange);
            return;
        }
        sendJson(exchange, 200, "{\"status\":\"ok\"}");
    }

    private void handleSubmit(HttpExchange exchange) throws IOException {
        try {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendMethodNotAllowed(exchange);
                return;
            }

            String requestBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            String studentName = sanitizeStudentName(extractStringField(requestBody, "studentName"));
            List<Integer> submittedAnswers = extractAnswers(requestBody);
            List<Question> questions = repository.getQuestions();
            int score = 0;
            Map<String, int[]> categorySummary = new LinkedHashMap<>();

            for (int i = 0; i < questions.size() && i < submittedAnswers.size(); i++) {
                if (questions.get(i).isCorrect(submittedAnswers.get(i))) {
                    score++;
                }
            }

            for (int i = 0; i < questions.size(); i++) {
                Question question = questions.get(i);
                int submittedAnswer = i < submittedAnswers.size() ? submittedAnswers.get(i) : -1;
                int[] stats = categorySummary.computeIfAbsent(question.getCategory(), ignored -> new int[] {0, 0});
                stats[0]++;
                if (question.isCorrect(submittedAnswer)) {
                    stats[1]++;
                }
            }

            double percentage = questions.isEmpty() ? 0 : (score * 100.0) / questions.size();
            String submittedAt = repository.nowString();
            LeaderboardEntry leaderboardEntry = new LeaderboardEntry(studentName, score, questions.size(), percentage, submittedAt);
            repository.addLeaderboardEntry(leaderboardEntry);
            StringBuilder response = new StringBuilder("{"
                    + "\"studentName\":\"" + escapeJson(studentName) + "\","
                    + "\"score\":" + score + ","
                    + "\"total\":" + questions.size() + ","
                    + "\"percentage\":" + String.format(java.util.Locale.US, "%.2f", percentage) + ","
                    + "\"performance\":\"" + getPerformanceLabel(percentage) + "\","
                    + "\"submittedAt\":\"" + escapeJson(submittedAt) + "\","
                    + "\"certificateId\":\"CERT-" + Math.abs((studentName + submittedAt).hashCode()) + "\","
                    + "\"categorySummary\":[");

            int categoryIndex = 0;
            for (Map.Entry<String, int[]> categoryEntry : categorySummary.entrySet()) {
                if (categoryIndex > 0) {
                    response.append(',');
                }
                response.append("{")
                        .append("\"category\":\"").append(escapeJson(categoryEntry.getKey())).append("\",")
                        .append("\"total\":").append(categoryEntry.getValue()[0]).append(',')
                        .append("\"correct\":").append(categoryEntry.getValue()[1])
                        .append("}");
                categoryIndex++;
            }

            response.append("],\"review\":[");

            for (int i = 0; i < questions.size(); i++) {
                Question question = questions.get(i);
                int submittedAnswer = i < submittedAnswers.size() ? submittedAnswers.get(i) : -1;

                if (i > 0) {
                    response.append(',');
                }

                response.append("{")
                        .append("\"id\":").append(i + 1).append(',')
                        .append("\"prompt\":\"").append(escapeJson(question.getPrompt())).append("\",")
                        .append("\"category\":\"").append(escapeJson(question.getCategory())).append("\",")
                        .append("\"difficulty\":\"").append(escapeJson(question.getDifficulty())).append("\",")
                        .append("\"explanation\":\"").append(escapeJson(question.getExplanation())).append("\",")
                        .append("\"selected\":").append(submittedAnswer).append(',')
                        .append("\"correct\":").append(question.getCorrectOption()).append(',')
                        .append("\"selectedText\":\"").append(escapeJson(getOptionText(question, submittedAnswer))).append("\",")
                        .append("\"correctText\":\"").append(escapeJson(getOptionText(question, question.getCorrectOption()))).append("\",")
                        .append("\"isCorrect\":").append(question.isCorrect(submittedAnswer))
                        .append("}");
            }

            response.append("]}");

            sendJson(exchange, 200, response.toString());
        } catch (Exception exception) {
            sendJson(exchange, 500, "{\"message\":\"Failed to submit quiz result.\"}");
        }
    }

    private void handleLeaderboard(HttpExchange exchange) throws IOException {
        try {
            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendMethodNotAllowed(exchange);
                return;
            }

            List<LeaderboardEntry> entries = repository.getLeaderboard();
            StringBuilder response = new StringBuilder("{\"entries\":[");

            for (int i = 0; i < entries.size(); i++) {
                LeaderboardEntry entry = entries.get(i);
                if (i > 0) {
                    response.append(',');
                }
                response.append("{")
                        .append("\"rank\":").append(i + 1).append(',')
                        .append("\"studentName\":\"").append(escapeJson(entry.getStudentName())).append("\",")
                        .append("\"score\":").append(entry.getScore()).append(',')
                        .append("\"total\":").append(entry.getTotal()).append(',')
                        .append("\"percentage\":").append(String.format(java.util.Locale.US, "%.2f", entry.getPercentage())).append(',')
                        .append("\"submittedAt\":\"").append(escapeJson(entry.getSubmittedAt())).append("\"")
                        .append("}");
            }

            response.append("]}");
            sendJson(exchange, 200, response.toString());
        } catch (Exception exception) {
            sendJson(exchange, 500, "{\"message\":\"Failed to load leaderboard.\"}");
        }
    }

    private void handleAddQuestion(HttpExchange exchange) throws IOException {
        try {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendMethodNotAllowed(exchange);
                return;
            }

            String requestBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            String adminKey = extractStringField(requestBody, "adminKey");
            if (!ADMIN_KEY.equals(adminKey)) {
                sendJson(exchange, 403, "{\"message\":\"Invalid admin key.\"}");
                return;
            }

            String prompt = extractStringField(requestBody, "prompt");
            String category = extractStringField(requestBody, "category");
            String difficulty = extractStringField(requestBody, "difficulty");
            String explanation = extractStringField(requestBody, "explanation");
            List<String> options = extractStringArray(requestBody, "options");
            int correctOption = extractNumberField(requestBody, "correctOption");

            if (prompt.isBlank() || category.isBlank() || difficulty.isBlank() || explanation.isBlank() || options.size() != 4 || correctOption < 1 || correctOption > 4) {
                sendJson(exchange, 400, "{\"message\":\"Please provide all question fields correctly.\"}");
                return;
            }

            Question question = new Question(prompt, options, correctOption, category, difficulty, explanation);
            repository.addQuestion(question);
            sendJson(exchange, 200, "{\"message\":\"Question added successfully.\"}");
        } catch (Exception exception) {
            sendJson(exchange, 500, "{\"message\":\"Failed to add question.\"}");
        }
    }

    private List<Integer> extractAnswers(String requestBody) {
        Matcher matcher = ANSWERS_PATTERN.matcher(requestBody);
        List<Integer> answers = new ArrayList<>();

        if (matcher.find()) {
            Matcher numberMatcher = NUMBER_PATTERN.matcher(matcher.group(1));
            while (numberMatcher.find()) {
                answers.add(Integer.parseInt(numberMatcher.group()));
            }
        }

        return answers;
    }

    private List<String> extractStringArray(String requestBody, String fieldName) {
        Pattern arrayPattern = Pattern.compile("\"" + Pattern.quote(fieldName) + "\"\\s*:\\s*\\[(.*?)]", Pattern.DOTALL);
        Matcher matcher = arrayPattern.matcher(requestBody);
        List<String> values = new ArrayList<>();

        if (!matcher.find()) {
            return values;
        }

        Matcher itemMatcher = Pattern.compile("\"(.*?)\"").matcher(matcher.group(1));
        while (itemMatcher.find()) {
            values.add(unescapeJson(itemMatcher.group(1)));
        }
        return values;
    }

    private String extractStringField(String requestBody, String fieldName) {
        Pattern pattern = Pattern.compile(String.format(STRING_PATTERN_TEMPLATE.pattern(), Pattern.quote(fieldName)), Pattern.DOTALL);
        Matcher matcher = pattern.matcher(requestBody);
        if (matcher.find()) {
            return unescapeJson(matcher.group(1));
        }
        return "";
    }

    private int extractNumberField(String requestBody, String fieldName) {
        Pattern pattern = Pattern.compile("\"" + Pattern.quote(fieldName) + "\"\\s*:\\s*(-?\\d+)");
        Matcher matcher = pattern.matcher(requestBody);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }
        return -1;
    }

    private String getPerformanceLabel(double percentage) {
        if (percentage >= 80) {
            return "Excellent";
        }
        if (percentage >= 60) {
            return "Good";
        }
        if (percentage >= 40) {
            return "Average";
        }
        return "Needs Improvement";
    }

    private String getOptionText(Question question, int optionNumber) {
        if (optionNumber < 1 || optionNumber > question.getOptions().size()) {
            return "Not Answered";
        }
        return question.getOptions().get(optionNumber - 1);
    }

    private String sanitizeStudentName(String rawName) {
        String cleaned = rawName == null ? "" : rawName.trim();
        if (cleaned.isBlank()) {
            return "Student";
        }
        return cleaned.length() > 40 ? cleaned.substring(0, 40) : cleaned;
    }

    private void sendJson(HttpExchange exchange, int statusCode, String responseBody) throws IOException {
        byte[] responseBytes = responseBody.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store, no-cache, must-revalidate");
        exchange.sendResponseHeaders(statusCode, responseBytes.length);
        try (OutputStream outputStream = exchange.getResponseBody()) {
            outputStream.write(responseBytes);
        }
    }

    private void sendText(HttpExchange exchange, int statusCode, String contentType, byte[] responseBytes) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(statusCode, responseBytes.length);
        try (OutputStream outputStream = exchange.getResponseBody()) {
            outputStream.write(responseBytes);
        }
    }

    private void sendMethodNotAllowed(HttpExchange exchange) throws IOException {
        sendText(exchange, 405, "text/plain; charset=UTF-8", "Method Not Allowed".getBytes(StandardCharsets.UTF_8));
    }

    private void openBrowser(String url) {
        try {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().browse(URI.create(url));
            }
        } catch (Exception ignored) {
            System.out.println("Open the browser manually at " + url);
        }
    }

    private String escapeJson(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n");
    }

    private String unescapeJson(String value) {
        return value
                .replace("\\n", "\n")
                .replace("\\\"", "\"")
                .replace("\\\\", "\\");
    }

    private static class StaticFileHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();

            if ("/".equals(path)) {
                path = "/web/index.html";
            } else if (path.startsWith("/assets/")) {
                path = "/web" + path;
            } else {
                sendNotFound(exchange);
                return;
            }

            try (InputStream inputStream = QuizWebServer.class.getResourceAsStream(path)) {
                if (inputStream == null) {
                    sendNotFound(exchange);
                    return;
                }

                byte[] bytes = inputStream.readAllBytes();
                sendStatic(exchange, path, bytes);
            }
        }

        private void sendStatic(HttpExchange exchange, String path, byte[] bytes) throws IOException {
            String contentType;

            if (path.endsWith(".html")) {
                contentType = "text/html; charset=UTF-8";
            } else if (path.endsWith(".css")) {
                contentType = "text/css; charset=UTF-8";
            } else if (path.endsWith(".js")) {
                contentType = "application/javascript; charset=UTF-8";
            } else {
                contentType = "application/octet-stream";
            }

            exchange.getResponseHeaders().set("Content-Type", contentType);
            exchange.getResponseHeaders().set("Cache-Control", "no-store, no-cache, must-revalidate");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream outputStream = exchange.getResponseBody()) {
                outputStream.write(bytes);
            }
        }

        private void sendNotFound(HttpExchange exchange) throws IOException {
            byte[] bytes = "Not Found".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
            exchange.sendResponseHeaders(404, bytes.length);
            try (OutputStream outputStream = exchange.getResponseBody()) {
                outputStream.write(bytes);
            }
        }
    }
}
