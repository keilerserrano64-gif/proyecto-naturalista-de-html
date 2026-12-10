@echo off
REM Compila y arranca el servidor de Naturalnet (doble clic en este archivo).
chcp 65001 >nul
cd /d "%~dp0"

set "JAVA_BIN="
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javac.exe" set "JAVA_BIN=%JAVA_HOME%\bin\"
if not defined JAVA_BIN (
    where javac >nul 2>nul && set "JAVA_BIN= "
)
if not defined JAVA_BIN (
    for /d %%D in ("%USERPROFILE%\.jdks\*") do if exist "%%D\bin\javac.exe" set "JAVA_BIN=%%D\bin\"
)
if not defined JAVA_BIN (
    echo No encontre Java. Instala un JDK 17 o superior, o abre el proyecto en IntelliJ.
    pause
    exit /b 1
)
if "%JAVA_BIN%"==" " set "JAVA_BIN="

echo Compilando...
"%JAVA_BIN%javac" -encoding UTF-8 -d out src\naturalnet\*.java
if errorlevel 1 (
    echo Hubo un error al compilar.
    pause
    exit /b 1
)

start "" http://localhost:8080
"%JAVA_BIN%java" -cp out naturalnet.Main
pause
