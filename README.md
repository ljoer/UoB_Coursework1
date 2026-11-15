# NewBank

A Java client-server banking application with a command-line interface.

## Requirements

- JDK 17 or newer ([Eclipse Temurin](https://adoptium.net/temurin/releases/?version=17) or equivalent).
- No external dependencies.

## Build and run

From the repository root:

### 1. Compile

**Git Bash / Bash:**

```bash
javac --release 17 -d out newbank/server/*.java newbank/client/*.java
```

**PowerShell:**

```powershell
$files = Get-ChildItem newbank/server/*.java, newbank/client/*.java
javac --release 17 -d out $files.FullName
```

### 2. Terminal 1 â€” Start the server

```bash
java -cp out newbank.server.NewBankServer
```

### 3. Terminal 2 â€” Start the client

```bash
java -cp out newbank.client.ExampleClient
```

Log in as `Bhagy`, `Christina` or `John` (case-sensitive). Passwords aren't checked yet, so any value works. Then try `SHOWMYACCOUNTS`.

Stop the client, then the server, with `Ctrl+C`. Recompile and restart both after code changes. Data is held in memory, so it resets when the server restarts.

## Project structure

| Path              | Purpose                                                             |
| ----------------- | ------------------------------------------------------------------- |
| `newbank/server/` | Server code. Add commands in `processRequest()` in `NewBank.java`.  |
| `newbank/client/` | Command-line client.                                                |
| `protocol.txt`    | Protocol reference. Update it whenever you add or change a command. |

## Troubleshooting

| Problem                              | Fix                                                 |
| ------------------------------------ | --------------------------------------------------- |
| `Connection refused`                 | Start the server first.                             |
| `Address already in use`             | A server is already running on port 14002. Stop it. |
| `Could not find or load main class`  | Run from the repo root, after compiling.            |
| `FAIL`                               | Unknown command. Commands are case-sensitive.       |
| Endless `null` after `Log In Failed` | Known bug. Press `Ctrl+C` and restart the client.   |


## Running Tests

Download: [https://repo.maven.apache.org/maven2/org/junit/platform/junit-platform-console-standalone/1.11.4/junit-platform-console-standalone-1.11.4.jar]

Rename it junit.jar and put it in the project root

**PowerShell or Bash:**
```
java -jar junit.jar execute --class-path out --scan-class-path
```

## Acknowledgments

GenAI has been used to assist in the review of provided code and coding.

## Running Unit Tests (JUnit 5)
Compile and run from the project root (NewBank/):
- Compile: javac --release 17 -cp junit.jar -d out newbank/server/*.java newbank/client/*.java newbank/test/*.java
- Run: java -jar junit.jar execute --class-path out --scan-class-path --fail-if-no-tests
