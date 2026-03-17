package quizapp;

import java.util.List;

public class Question {
    private final String prompt;
    private final List<String> options;
    private final int correctOption;
    private final String category;
    private final String difficulty;
    private final String explanation;

    public Question(String prompt, List<String> options, int correctOption, String category, String difficulty, String explanation) {
        this.prompt = prompt;
        this.options = options;
        this.correctOption = correctOption;
        this.category = category;
        this.difficulty = difficulty;
        this.explanation = explanation;
    }

    public String getPrompt() {
        return prompt;
    }

    public List<String> getOptions() {
        return options;
    }

    public int getCorrectOption() {
        return correctOption;
    }

    public String getCategory() {
        return category;
    }

    public String getDifficulty() {
        return difficulty;
    }

    public String getExplanation() {
        return explanation;
    }

    public boolean isCorrect(int selectedOption) {
        return selectedOption == correctOption;
    }
}
