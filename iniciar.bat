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

where mvn.cmd >nul 2>nul
if errorlevel 1 (
    echo Instala Maven y agrega su carpeta bin al PATH.
    pause
    exit /b 1
)
if defined JAVA_BIN for %%D in ("%JAVA_BIN%..") do set "JAVA_HOME=%%~fD"

echo Compilando...
call mvn.cmd -q package
if errorlevel 1 (
    echo Hubo un error al compilar.
    pause
    exit /b 1
)

"%JAVA_BIN%java" -jar target\naturalnet.jar --abrir
pause
