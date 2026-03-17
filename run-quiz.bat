@echo off
setlocal

set "SCRIPT_DIR=%~dp0"
cd /d "%SCRIPT_DIR%"

set "BUILD_DIR=%TEMP%\quizapp_build"
set "PORT=18110"

echo.
echo Building Java Quiz Portal...
javac -d "%BUILD_DIR%" src\quizapp\*.java
if errorlevel 1 (
    echo.
    echo Build failed. Please check Java installation and source errors.
    pause
    exit /b 1
)

echo Copying web assets...
if exist "%BUILD_DIR%\web" rmdir /s /q "%BUILD_DIR%\web"
xcopy /e /i /y src\web "%BUILD_DIR%\web" >nul
if errorlevel 1 (
    echo.
    echo Failed to copy web files.
    pause
    exit /b 1
)

echo.
echo Starting Java Quiz Portal on http://localhost:%PORT%
echo Keep this window open while using the quiz.
echo.
start "" cmd /c "timeout /t 2 /nobreak >nul && start http://localhost:%PORT%"
java -cp "%BUILD_DIR%" quizapp.QuizApplication %PORT%

echo.
echo Server stopped.
pause
