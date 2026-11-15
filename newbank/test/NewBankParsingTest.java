package newbank.test;

import newbank.server.CustomerID;
import newbank.server.NewBank;
import newbank.server.NewBankClientHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;

import static org.junit.jupiter.api.Assertions.*;

public class NewBankParsingTest {

    private NewBank bank;
    private CustomerID testCustomer;

    @BeforeEach
    void setUp() {
        bank = NewBank.getBank();
        testCustomer = new CustomerID("Bhagy");
    }

    @Test
    void testBlankAndNullInput() {
        assertEquals("FAIL: Empty command received.", bank.processRequest(testCustomer, null));
        assertEquals("FAIL: Blank input. Please enter a valid command.", bank.processRequest(testCustomer, "   "));
    }

    @Test
    void testBoundaryInputCeiling() {
        // Exact 1024-byte boundary
        String exactBoundary = "SHOWMYACCOUNTS" + " ".repeat(1024 - "SHOWMYACCOUNTS".length());
        assertNotEquals("FAIL: Command exceeds maximum allowed length of 1024 bytes.",
                bank.processRequest(testCustomer, exactBoundary));

        // 1025-byte overflow rejection
        String overlongInput = "A".repeat(1025);
        assertEquals("FAIL: Command exceeds maximum allowed length of 1024 bytes.",
                bank.processRequest(testCustomer, overlongInput));
    }

    @Test
    void testStrictUppercaseEnforcement() {
        assertTrue(bank.processRequest(testCustomer, "showmyaccounts").contains("FAIL: Commands must be in uppercase."));
        assertTrue(bank.processRequest(testCustomer, "newaccount Main").contains("FAIL: Commands must be in uppercase."));
    }

    @Test
    void testArgumentCountValidation() {
        assertEquals("FAIL: SHOWMYACCOUNTS does not accept arguments.",
                bank.processRequest(testCustomer, "SHOWMYACCOUNTS extraArg"));
        assertEquals("FAIL: Incorrect syntax. Expected: NEWACCOUNT <Name>",
                bank.processRequest(testCustomer, "NEWACCOUNT"));
        assertEquals("FAIL: Incorrect syntax. Expected: NEWACCOUNT <Name>",
                bank.processRequest(testCustomer, "NEWACCOUNT Acc1 Acc2"));
    }

    @Test
    void testAccountNameFormat() {
        assertTrue(bank.processRequest(testCustomer, "NEWACCOUNT Valid_Name1").startsWith("SUCCESS"));
        assertEquals("FAIL: Invalid account name. Name must be 1-30 ASCII letters, numbers, or underscores.",
                bank.processRequest(testCustomer, "NEWACCOUNT Invalid!Name"));
        assertEquals("FAIL: Invalid account name. Name must be 1-30 ASCII letters, numbers, or underscores.",
                bank.processRequest(testCustomer, "NEWACCOUNT " + "A".repeat(31)));
    }

    @Test
    void testClientDisconnectStopsHandler() throws Exception {
        try (ServerSocket serverSocket = new ServerSocket(0);
             Socket clientSocket = new Socket("127.0.0.1", serverSocket.getLocalPort());
             Socket serverSideSocket = serverSocket.accept()) {

            NewBankClientHandler handler = new NewBankClientHandler(serverSideSocket);
            handler.start();

            BufferedReader clientIn = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
            PrintWriter clientOut = new PrintWriter(clientSocket.getOutputStream(), true);

            // Complete login handshake
            assertEquals("Enter Username", clientIn.readLine());
            clientOut.println("Bhagy");
            assertEquals("Enter Password", clientIn.readLine());
            clientOut.println("password");
            assertEquals("Checking Details...", clientIn.readLine());
            assertEquals("Log In Successful. What do you want to do?", clientIn.readLine());

            // Verify error recovery followed by valid command before disconnecting
            clientOut.println("invalid_cmd");
            assertTrue(clientIn.readLine().startsWith("FAIL:"));
            clientOut.println("SHOWMYACCOUNTS");
            assertNotNull(clientIn.readLine());

            // Simulate client disconnect (EOF -> readLine() returns null)
            clientSocket.close();
            handler.join(2000);
            assertFalse(handler.isAlive(), "Handler thread must terminate when client disconnects");
        }
    }
}