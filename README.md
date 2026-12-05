# NewBank

A Java 17 client-server banking application with a command-line interface and JUnit 5 automated test suite.

## Requirements

- **JDK 17 or newer** ([Eclipse Temurin 17](https://adoptium.net/temurin/releases/?version=17) or equivalent).
- All required third-party JARs are already included in `lib/` (no manual downloads needed):
  - `lib/junit-platform-console-standalone-1.14.4.jar`
  - `lib/password4j-1.8.4.jar`
  - `lib/slf4j-api-2.0.12.jar`

## Quick Start (Fresh Checkout)

Run all commands from the repository root (`UoB_Coursework1/`).

### 1. Build & Run Automated Tests

**Windows (Command Prompt / PowerShell):**
```bat
build.bat
test.bat
```

**Linux / macOS / Git Bash:**
```bash
chmod +x build.sh test.sh
./build.sh
./test.sh
```

**Manual CLI Commands (without scripts):**
```bash
# Compile
javac --release 17 -cp "lib/*" -d out newbank/server/*.java newbank/client/*.java newbank/test/*.java

# Run JUnit 5 suite (Linux/macOS/Git Bash)
java -jar lib/junit-platform-console-standalone-1.14.4.jar execute --class-path "out:lib/password4j-1.8.4.jar:lib/slf4j-api-2.0.12.jar" --scan-class-path --fail-if-no-tests

# Run JUnit 5 suite (Windows)
java -jar lib/junit-platform-console-standalone-1.14.4.jar execute --class-path "out;lib/password4j-1.8.4.jar;lib/slf4j-api-2.0.12.jar" --scan-class-path --fail-if-no-tests
```

### 2. Terminal 1 - Start the Server

**Windows:**
```bat
java -cp "out;lib\*" newbank.server.NewBankServer
```

**Linux / macOS / Git Bash:**
```bash
java -cp "out:lib/*" newbank.server.NewBankServer
```

### 3. Terminal 2 - Start the Client

**Windows:**
```bat
java -cp "out;lib\*" newbank.client.ExampleClient
```

**Linux / macOS / Git Bash:**
```bash
java -cp "out:lib/*" newbank.client.ExampleClient
```

### Demo Credentials & Sample Session

- **Usernames (case-sensitive):** `Bhagy`, `Christina`, or `John`
- **Password (case-sensitive):** `Password` (up to 3 login attempts are allowed before the server closes the connection)
- Once logged in, try `HELP`, `SHOWMYACCOUNTS`, `NEWACCOUNT Savings`, `MOVE 100.00 Main Savings`, `PAY John 50.00 Main Checking`, `HISTORY Main`, and `QUIT`.
- Stop the server with `Ctrl+C`. Data is stored in memory and resets when the server restarts.

## Project Structure

| Path | Purpose |
| :--- | :--- |
| `newbank/server/` | Server-side banking domain, authentication (`PasswordHasher`), socket server (`NewBankServer`), and command handler (`NewBank.java`). |
| `newbank/client/` | Command-line socket client (`ExampleClient.java`). |
| `newbank/test/` | JUnit 5 unit and socket integration tests. |
| `lib/` | Bundled dependencies (`password4j`, `slf4j-api`, and `junit-platform-console-standalone`). |
| `build.sh` / `build.bat` | Cross-platform JDK 17 compilation scripts outputting classes to `out/`. |
| `test.sh` / `test.bat` | Cross-platform scripts that build the project and run the full JUnit 5 suite. |
| `.github/workflows/ci.yml` | GitHub Actions workflow running `./test.sh` on JDK 17 for pushes and PRs to `main`. |
| `protocol.txt` | Client-server protocol specification. Update whenever commands or responses change. |

## Troubleshooting

| Problem | Fix |
| :--- | :--- |
| `package com.password4j does not exist` | Include `lib/*` on the classpath (`-cp "lib/*"`), or run `build.bat` / `./build.sh`. |
| `NoClassDefFoundError: com/password4j/...` | Include `lib/*` when running `NewBankServer` (`-cp "out;lib/*"` on Windows, `-cp "out:lib/*"` on Unix). |
| `FAIL: Invalid username or password` | Usernames (`Bhagy`, `Christina`, `John`) and password (`Password`) are case-sensitive. |
| `Connection refused` | Start `NewBankServer` first before starting `ExampleClient`. |
| `Address already in use` | Another server instance is already listening on port `14002`; stop it first. |
| `FAIL: UNKNOWN_COMMAND` | Check command spelling or type `HELP` to list supported commands. |

## Acknowledgments

GenAI has been used to assist in the review of provided code and coding.
