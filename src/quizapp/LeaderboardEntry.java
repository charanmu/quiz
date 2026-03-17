package quizapp;

public class LeaderboardEntry {
    private final String studentName;
    private final int score;
    private final int total;
    private final double percentage;
    private final String submittedAt;

    public LeaderboardEntry(String studentName, int score, int total, double percentage, String submittedAt) {
        this.studentName = studentName;
        this.score = score;
        this.total = total;
        this.percentage = percentage;
        this.submittedAt = submittedAt;
    }

    public String getStudentName() {
        return studentName;
    }

    public int getScore() {
        return score;
    }

    public int getTotal() {
        return total;
    }

    public double getPercentage() {
        return percentage;
    }

    public String getSubmittedAt() {
        return submittedAt;
    }
}
