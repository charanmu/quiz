package quizapp;

public class QuizApplication {
    public static void main(String[] args) {
        int port = 0;
        if (args.length > 0) {
            port = Integer.parseInt(args[0]);
        }

        QuizRepository repository = new QuizRepository();
        QuizWebServer server = new QuizWebServer(port, repository);
        server.start();
    }
}
