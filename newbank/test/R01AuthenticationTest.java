
package newbank.test;

import newbank.server.CustomerID;
import newbank.server.NewBank;
import newbank.server.NewBankClientHandler;
import newbank.server.PasswordHasher;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;

import static org.junit.jupiter.api.Assertions.*;

    public class R01AuthenticationTest {

        @Test
        public void passwordHashesUseDifferentSalts() {
            String firstHash = PasswordHasher.hash("Pass1234");
            String secondHash = PasswordHasher.hash("Pass1234");

            assertNotEquals(firstHash, secondHash);
            assertTrue(PasswordHasher.verify("Pass1234", firstHash));
            assertTrue(PasswordHasher.verify("Pass1234", secondHash));
        }

        @Test
        public void passwordVerificationRejectsWrongPassword() {
            String hash = PasswordHasher.hash("Pass1234");

            assertFalse(PasswordHasher.verify("WrongPassword", hash));
        }

        @Test
        public void correctSeededCredentialsAllowLogin() {
            NewBank bank = NewBank.getBank();

            CustomerID customer = bank.checkLogInDetails("Bhagy", "Password");

            assertNotNull(customer);
            assertEquals("Bhagy", customer.getKey());
        }

        @Test
        public void wrongPasswordIsRejectedWithStandardResponse() throws IOException {
            LoginResult result = attemptLogin("Bhagy", "WrongPassword");

            assertEquals("FAIL: Invalid username or password", result.response());
            assertNull(result.accountLine());
        }

        @Test
        public void unknownUsernameIsRejectedWithSameStandardResponse() throws IOException {
            LoginResult result = attemptLogin("UnknownUser", "Password");

            assertEquals("FAIL: Invalid username or password", result.response());
            assertNull(result.accountLine());
        }

        @Test
        public void successfulLoginCanRequestAccounts() throws IOException {
            LoginResult result = attemptLogin("Bhagy", "Password");

            assertEquals("Log In Successful. What do you want to do?", result.response());
            assertEquals("Main: 1000.00", result.accountLine());
        }
        @Test
        public void allowsRetryAfterIncorrectPassword() throws IOException {
            try (ServerSocket listener = new ServerSocket(0)) {
                listener.setSoTimeout(3000);

                try (Socket client = new Socket("127.0.0.1", listener.getLocalPort())) {
                    Socket accepted = listener.accept();
                    client.setSoTimeout(3000);
                    accepted.setSoTimeout(3000);

                    BufferedReader in = new BufferedReader(
                            new InputStreamReader(client.getInputStream()));
                    PrintWriter out = new PrintWriter(client.getOutputStream(), true);

                    new NewBankClientHandler(accepted).start();

                    assertEquals("Enter Username", in.readLine());
                    out.println("Bhagy");
                    assertEquals("Enter Password", in.readLine());
                    out.println("WrongPassword");
                    assertEquals("Checking Details...", in.readLine());
                    assertEquals("FAIL: Invalid username or password", in.readLine());

                    assertEquals("Enter Username", in.readLine());
                    out.println("Bhagy");
                    assertEquals("Enter Password", in.readLine());
                    out.println("Password");
                    assertEquals("Checking Details...", in.readLine());
                    assertEquals("Log In Successful. What do you want to do?", in.readLine());

                    out.println("SHOWMYACCOUNTS");
                    assertEquals("Main: 1000.00", in.readLine());
                }
            }
        }

        @Test
        public void closesConnectionAfterThreeFailedAttempts() throws IOException {
            try (ServerSocket listener = new ServerSocket(0)) {
                listener.setSoTimeout(3000);

                try (Socket client = new Socket("127.0.0.1", listener.getLocalPort())) {
                    Socket accepted = listener.accept();
                    client.setSoTimeout(3000);
                    accepted.setSoTimeout(3000);

                    BufferedReader in = new BufferedReader(
                            new InputStreamReader(client.getInputStream()));
                    PrintWriter out = new PrintWriter(client.getOutputStream(), true);

                    new NewBankClientHandler(accepted).start();

                    for (int attempt = 1; attempt <= 3; attempt++) {
                        assertEquals("Enter Username", in.readLine());
                        out.println("Bhagy");
                        assertEquals("Enter Password", in.readLine());
                        out.println("WrongPassword");
                        assertEquals("Checking Details...", in.readLine());
                        assertEquals("FAIL: Invalid username or password", in.readLine());
                    }

                    assertNull(in.readLine());
                }
            }
        }

        private LoginResult attemptLogin(String username, String password) throws IOException {
            try (ServerSocket listener = new ServerSocket(0)) {
                listener.setSoTimeout(3000);

                try (Socket client = new Socket("127.0.0.1", listener.getLocalPort())){
                     Socket accepted = listener.accept();

                    client.setSoTimeout(3000);
                    accepted.setSoTimeout(3000);

                    BufferedReader in = new BufferedReader(
                            new InputStreamReader(client.getInputStream()));
                    PrintWriter out = new PrintWriter(client.getOutputStream(), true);

                    new NewBankClientHandler(accepted).start();

                    assertEquals("Enter Username", in.readLine());
                    out.println(username);

                    assertEquals("Enter Password", in.readLine());
                    out.println(password);

                    assertEquals("Checking Details...", in.readLine());
                    String response = in.readLine();

                    String accountLine = null;
                    if ("Log In Successful. What do you want to do?".equals(response)) {
                        out.println("SHOWMYACCOUNTS");
                        accountLine = in.readLine();
                    }

                    return new LoginResult(response, accountLine);
                }
            }
        }

        private static class LoginResult {
            private final String response;
            private final String accountLine;

            private LoginResult(String response, String accountLine) {
                this.response = response;
                this.accountLine = accountLine;
            }

            private String response() {
                return response;
            }

            private String accountLine() {
                return accountLine;
            }
        }
    }
