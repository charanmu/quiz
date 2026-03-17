# Java Quiz Application

This is a Java mini project with an advanced website-style frontend. A small Java HTTP server serves modular HTML, CSS, and JavaScript assets in the browser, and the backend now provides richer quiz metadata.

## Features

- Advanced website-style frontend in the browser
- Java-powered HTTP server
- Modular frontend files
- Longer countdown timer
- Student login with name-based submission
- Leaderboard section
- Admin page to add questions
- Certificate preview, print, and result download
- Question palette navigation
- Save and restore progress
- Category and difficulty badges
- Category-wise result summary
- Detailed answer review dashboard
- Category filter and question search
- Pause and resume timer
- Live visible-question insights
- Result charts for accuracy and category performance
- Dark mode toggle
- Shuffle questions option
- Practice mode toggle
- Multiple-choice quiz questions
- Expanded question bank
- Input validation
- Score calculation
- Percentage and performance summary
- Restart quiz option

## Project Structure

```text
src/
  quizapp/
    Question.java
    Quiz.java
    QuizApplication.java
    QuestionBank.java
    QuizWebServer.java
  web/
    index.html
    assets/
      theme.css
      styles.css
      config.js
      api.js
      ui.js
      app.js
```

## Compile

```powershell
javac -d $env:TEMP\quizapp_build (Get-ChildItem src\quizapp\*.java | ForEach-Object { $_.FullName })
Copy-Item -Recurse -Force src\web $env:TEMP\quizapp_build
```

## Run

```powershell
java -cp $env:TEMP\quizapp_build quizapp.QuizApplication
```

The app will print a localhost URL with a free port and try to open it automatically in your browser.

## One-Click Run

You can also start the app by double-clicking:

```text
run-quiz.bat
```

It builds the project, copies the web files, opens the browser at `http://localhost:18110`, and keeps the server running in that terminal window.

## Admin Key

Use this key in the admin panel:

```text
JAVA-ADMIN-2026
```
