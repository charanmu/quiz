package quizapp;

import java.util.List;
import java.util.Scanner;

public class Quiz {
    private final List<Question> questions;
    private int score;

    public Quiz(List<Question> questions) {
        this.questions = questions;
        this.score = 0;
    }

    public void start() {
        Scanner scanner = new Scanner(System.in);

        System.out.println("====================================");
        System.out.println("      Welcome to the Quiz App       ");
        System.out.println("====================================");

        for (int i = 0; i < questions.size(); i++) {
            askQuestion(scanner, questions.get(i), i + 1);
        }

        showResult();
    }

    private void askQuestion(Scanner scanner, Question question, int questionNumber) {
        System.out.println();
        System.out.println("Question " + questionNumber + ": " + question.getPrompt());

        List<String> options = question.getOptions();
        for (int i = 0; i < options.size(); i++) {
            System.out.println((i + 1) + ". " + options.get(i));
        }

        int answer = readAnswer(scanner, options.size());
        if (question.isCorrect(answer)) {
            score++;
            System.out.println("Correct!");
        } else {
            System.out.println("Wrong! Correct answer: " + question.getOptions().get(question.getCorrectOption() - 1));
        }
    }

    private int readAnswer(Scanner scanner, int optionCount) {
        while (true) {
            System.out.print("Enter your answer (1-" + optionCount + "): ");

            if (scanner.hasNextInt()) {
                int answer = scanner.nextInt();
                if (answer >= 1 && answer <= optionCount) {
                    return answer;
                }
            } else {
                scanner.next();
            }

            System.out.println("Invalid input. Please enter a valid option number.");
        }
    }

    private void showResult() {
        System.out.println();
        System.out.println("====================================");
        System.out.println("Quiz completed!");
        System.out.println("Your score: " + score + " / " + questions.size());

        double percentage = (score * 100.0) / questions.size();
        System.out.printf("Percentage: %.2f%%%n", percentage);

        if (percentage >= 80) {
            System.out.println("Performance: Excellent");
        } else if (percentage >= 60) {
            System.out.println("Performance: Good");
        } else if (percentage >= 40) {
            System.out.println("Performance: Average");
        } else {
            System.out.println("Performance: Needs Improvement");
        }
        System.out.println("====================================");
    }
}
