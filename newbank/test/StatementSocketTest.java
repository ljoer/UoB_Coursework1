package newbank.test;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import newbank.server.Account;
import newbank.server.Customer;
import newbank.server.NewBank;
import newbank.server.NewBankClientHandler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import static org.junit.jupiter.api.Assertions.*;

public class StatementSocketTest {

    @Test
    @Timeout(15)
    void authenticatedCustomersCanReadStatementsAndContinueAfterDateAndOwnershipErrors() throws Exception {
        NewBank bank = NewBank.getBank();
        String suffix = UUID.randomUUID().toString();
        String ownerName = "StatementSocketOwner_" + suffix;
        String recipientName = "StatementSocketRecipient_" + suffix;
        Customer owner = new Customer();
        Account main = new Account("Main", 50.0);
        owner.addAccount(main);
        owner.addAccount(new Account("Savings", 10.0));
        Customer recipient = new Customer();
        Account checking = new Account("Checking", 20.0);
        recipient.addAccount(checking);
        bank.addNewCustomer(ownerName, "Password", owner);
        bank.addNewCustomer(recipientName, "Password", recipient);

        try (ServerSocket listener = new ServerSocket(0);
             Socket ownerClient = new Socket("127.0.0.1", listener.getLocalPort());
             Socket ownerServer = listener.accept();
             Socket recipientClient = new Socket("127.0.0.1", listener.getLocalPort());
             Socket recipientServer = listener.accept()) {
            ownerClient.setSoTimeout(3000);
            recipientClient.setSoTimeout(3000);
            NewBankClientHandler ownerHandler = new NewBankClientHandler(ownerServer);
            NewBankClientHandler recipientHandler = new NewBankClientHandler(recipientServer);
            ownerHandler.setDaemon(true);
            recipientHandler.setDaemon(true);
            ownerHandler.start();
            recipientHandler.start();
            try {
                BufferedReader ownerIn = reader(ownerClient);
                PrintWriter ownerOut = writer(ownerClient);
                BufferedReader recipientIn = reader(recipientClient);
                PrintWriter recipientOut = writer(recipientClient);
                logIn(ownerIn, ownerOut, ownerName);
                logIn(recipientIn, recipientOut, recipientName);

                ownerOut.println("MOVE 5 Main Savings");
                assertEquals("SUCCESS: 5 moved successfully from Main to Savings.", ownerIn.readLine());
                ownerOut.println("PAY " + recipientName + " 7 Main Checking");
                assertEquals("You have paid " + recipientName + " 7.00", ownerIn.readLine());
                recipientOut.println("PAY " + ownerName + " 2 Checking Main");
                assertEquals("You have paid " + ownerName + " 2.00", recipientIn.readLine());

                ownerOut.println("STATEMENT Main 0001-01-01 9999-12-31");
                String statement = readMultiline(ownerIn);
                assertTrue(statement.startsWith("Statement for account Main from 0001-01-01 to 9999-12-31 (UTC):\n"));
                assertTrue(statement.endsWith("Total incoming: 2.00\nTotal outgoing: 12.00\n"));
                assertEquals(7, statement.lines().count());
                for (var entry : main.getHistory()) {
                    assertTrue(statement.contains(entry.toString()));
                }
                recipientOut.println("STATEMENT Checking 0001-01-01 9999-12-31");
                String recipientStatement = readMultiline(recipientIn);
                assertTrue(recipientStatement.endsWith("Total incoming: 7.00\nTotal outgoing: 2.00\n"));
                assertEquals(6, recipientStatement.lines().count());

                ownerOut.println("STATEMENT Main 2026-02-29 2026-12-03");
                assertEquals("FAIL: Dates must be valid calendar dates in YYYY-MM-DD format (years 0001-9999).",
                        ownerIn.readLine());
                ownerOut.println("STATEMENT Main 2026-12-03 2026-12-01");
                assertEquals("FAIL: FromDate must not be after ToDate.", ownerIn.readLine());
                ownerOut.println("STATEMENT Checking 0001-01-01 9999-12-31");
                assertEquals("FAIL: Account not found.", ownerIn.readLine());
                ownerOut.println("STATEMENT Main 0001-01-01 0001-01-01");
                assertTrue(readMultiline(ownerIn).endsWith("No transactions in this period.\n"
                        + "Total incoming: 0.00\nTotal outgoing: 0.00\n"));
                ownerOut.println("STATEMENT Main 0001-01-01 9999-12-31");
                assertEquals(statement, readMultiline(ownerIn));
                assertEquals(new BigDecimal("40.00"), main.getBalance());
                assertEquals(new BigDecimal("25.00"), checking.getBalance());
                assertEquals(3, main.getHistory().size());
                assertEquals(2, checking.getHistory().size());

                ownerOut.println("QUIT");
                assertEquals(NewBank.QUIT_RESPONSE, ownerIn.readLine());
                assertNull(ownerIn.readLine());
                recipientOut.println("QUIT");
                assertEquals(NewBank.QUIT_RESPONSE, recipientIn.readLine());
                assertNull(recipientIn.readLine());
            } finally {
                ownerClient.close();
                recipientClient.close();
                ownerHandler.join(3000);
                recipientHandler.join(3000);
                assertFalse(ownerHandler.isAlive());
                assertFalse(recipientHandler.isAlive());
            }
        }
    }

    private static String readMultiline(BufferedReader in) throws Exception {
        StringBuilder response = new StringBuilder();
        for (int i = 0; i < 20; i++) {
            String line = in.readLine();
            assertNotNull(line, "Connection closed before the response ended");
            if (line.isEmpty()) {
                return response.toString();
            }
            response.append(line).append('\n');
        }
        fail("Expected a blank line after the statement response");
        return "";
    }

    private static void logIn(BufferedReader in, PrintWriter out, String username) throws Exception {
        assertEquals("Enter Username", in.readLine());
        out.println(username);
        assertEquals("Enter Password", in.readLine());
        out.println("Password");
        assertEquals("Checking Details...", in.readLine());
        assertEquals("Log In Successful. What do you want to do?", in.readLine());
    }

    private static BufferedReader reader(Socket socket) throws Exception {
        return new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
    }

    private static PrintWriter writer(Socket socket) throws Exception {
        return new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
    }
}
