@echo off
setlocal

call build.bat
if errorlevel 1 exit /b 1

java -jar lib\junit-platform-console-standalone-1.14.4.jar execute --class-path "out;lib\password4j-1.8.4.jar;lib\slf4j-api-2.0.12.jar" --scan-class-path --fail-if-no-tests
if errorlevel 1 (
    echo Tests failed.
    exit /b 1
)
