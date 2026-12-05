@echo off
setlocal

if exist out rmdir /s /q out
mkdir out

javac --release 17 -cp "lib/*" -d out newbank/server/*.java newbank/client/*.java newbank/test/*.java
if errorlevel 1 (
    echo Build failed.
    exit /b 1
)

echo Build succeeded (JDK 17). Classes written to out\
