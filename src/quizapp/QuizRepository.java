package quizapp;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class QuizRepository {
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final List<Question> questions;
    private final List<LeaderboardEntry> leaderboard;
    private final Path customQuestionsFile;
    private final Path leaderboardFile;

    public QuizRepository() {
        Path storageDir = Paths.get(System.getProperty("java.io.tmpdir"), "java-quiz-portal");
        this.customQuestionsFile = storageDir.resolve("custom-questions.txt");
        this.leaderboardFile = storageDir.resolve("leaderboard.txt");
        this.questions = new ArrayList<>(QuestionBank.getQuestions());
        this.leaderboard = new ArrayList<>();

        try {
            Files.createDirectories(storageDir);
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to create quiz storage directory.", exception);
        }

        loadCustomQuestions();
        loadLeaderboard();
    }

    public synchronized List<Question> getQuestions() {
        return new ArrayList<>(questions);
    }

    public synchronized void addQuestion(Question question) {
        questions.add(question);
        appendLine(customQuestionsFile, encodeQuestion(question));
    }

    public synchronized void addLeaderboardEntry(LeaderboardEntry entry) {
        leaderboard.add(entry);
        leaderboard.sort(Comparator
                .comparingInt(LeaderboardEntry::getScore).reversed()
                .thenComparingDouble(LeaderboardEntry::getPercentage).reversed()
                .thenComparing(LeaderboardEntry::getSubmittedAt));
        appendLine(leaderboardFile, encodeLeaderboardEntry(entry));
    }

    public synchronized List<LeaderboardEntry> getLeaderboard() {
        return new ArrayList<>(leaderboard);
    }

    private void loadCustomQuestions() {
        if (!Files.exists(customQuestionsFile)) {
            return;
        }

        try {
            for (String line : Files.readAllLines(customQuestionsFile, StandardCharsets.UTF_8)) {
                if (!line.isBlank()) {
                    questions.add(decodeQuestion(line));
                }
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to load custom questions.", exception);
        }
    }

    private void loadLeaderboard() {
        if (!Files.exists(leaderboardFile)) {
            return;
        }

        try {
            for (String line : Files.readAllLines(leaderboardFile, StandardCharsets.UTF_8)) {
                if (!line.isBlank()) {
                    leaderboard.add(decodeLeaderboardEntry(line));
                }
            }
            leaderboard.sort(Comparator
                    .comparingInt(LeaderboardEntry::getScore).reversed()
                    .thenComparingDouble(LeaderboardEntry::getPercentage).reversed()
                    .thenComparing(LeaderboardEntry::getSubmittedAt));
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to load leaderboard.", exception);
        }
    }

    private void appendLine(Path file, String line) {
        try {
            Files.writeString(file, line + System.lineSeparator(), StandardCharsets.UTF_8,
                    Files.exists(file) ? java.nio.file.StandardOpenOption.APPEND : java.nio.file.StandardOpenOption.CREATE);
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to persist quiz data.", exception);
        }
    }

    private String encodeQuestion(Question question) {
        List<String> parts = List.of(
                escape(question.getPrompt()),
                escape(question.getOptions().get(0)),
                escape(question.getOptions().get(1)),
                escape(question.getOptions().get(2)),
                escape(question.getOptions().get(3)),
                String.valueOf(question.getCorrectOption()),
                escape(question.getCategory()),
                escape(question.getDifficulty()),
                escape(question.getExplanation())
        );
        return String.join("\t", parts);
    }

    private Question decodeQuestion(String line) {
        String[] parts = line.split("\t", -1);
        if (parts.length < 9) {
            throw new IllegalStateException("Invalid custom question format.");
        }
        return new Question(
                unescape(parts[0]),
                List.of(unescape(parts[1]), unescape(parts[2]), unescape(parts[3]), unescape(parts[4])),
                Integer.parseInt(parts[5]),
                unescape(parts[6]),
                unescape(parts[7]),
                unescape(parts[8])
        );
    }

    private String encodeLeaderboardEntry(LeaderboardEntry entry) {
        return String.join("\t",
                escape(entry.getStudentName()),
                String.valueOf(entry.getScore()),
                String.valueOf(entry.getTotal()),
                String.format(java.util.Locale.US, "%.2f", entry.getPercentage()),
                escape(entry.getSubmittedAt())
        );
    }

    private LeaderboardEntry decodeLeaderboardEntry(String line) {
        String[] parts = line.split("\t", -1);
        if (parts.length < 5) {
            throw new IllegalStateException("Invalid leaderboard format.");
        }
        return new LeaderboardEntry(
                unescape(parts[0]),
                Integer.parseInt(parts[1]),
                Integer.parseInt(parts[2]),
                Double.parseDouble(parts[3]),
                unescape(parts[4])
        );
    }

    private String escape(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("\t", "\\t")
                .replace("\n", "\\n")
                .replace("\r", "");
    }

    private String unescape(String value) {
        return value
                .replace("\\t", "\t")
                .replace("\\n", "\n")
                .replace("\\\\", "\\");
    }

    public String nowString() {
        return LocalDateTime.now().format(DATE_FORMATTER);
    }
}
