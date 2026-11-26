package newbank.test;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import newbank.server.Account;
import newbank.server.Customer;
import newbank.server.CustomerID;
import newbank.server.NewBank;
import newbank.server.NewBankClientHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import static org.junit.jupiter.api.Assertions.*;

public class QuitTest {

    private NewBank bank;
    private CustomerID john;

    @BeforeEach
    void setUp() {
        bank = NewBank.getBank();
        john = new CustomerID("John");
    }

    @Test
    void quitReturnsFinalResponse() {
        assertEquals("SUCCESS: Goodbye.", bank.processRequest(john, "QUIT"));
        assertEquals("SUCCESS: Goodbye.", bank.processRequest(john, "  QUIT  "));
    }

    @Test
    void quitRejectsArguments() {
        assertEquals("FAIL: QUIT does not accept arguments.",
                bank.processRequest(john, "QUIT now"));
    }

    @Test
    void lowercaseQuitAsksForUppercase() {
        assertEquals("FAIL: Commands must be in uppercase.",
                bank.processRequest(john, "quit"));
    }

    @Test
    @Timeout(15)
    void quitSendsFinalResponseAndClosesConnection() throws Exception {
        String username = newCustomer();

        try (ServerSocket listener = new ServerSocket(0);
             Socket client = new Socket("127.0.0.1", listener.getLocalPort());
             Socket server = listener.accept()) {
            client.setSoTimeout(2000);
            NewBankClientHandler handler = new NewBankClientHandler(server);
            handler.setDaemon(true);
            handler.start();

            BufferedReader in = new BufferedReader(new InputStreamReader(
                    client.getInputStream(), StandardCharsets.UTF_8));
            PrintWriter out = new PrintWriter(client.getOutputStream(), true, StandardCharsets.UTF_8);
            logIn(in, out, username);

            out.println("QUIT");
            assertEquals("SUCCESS: Goodbye.", in.readLine());
            assertNull(in.readLine(), "The server should close the connection after QUIT");

            handler.join(2000);
            assertFalse(handler.isAlive());
        }
    }

    @Test
    @Timeout(15)
    void invalidQuitKeepsSessionOpen() throws Exception {
        String username = newCustomer();

        try (ServerSocket listener = new ServerSocket(0);
             Socket client = new Socket("127.0.0.1", listener.getLocalPort());
             Socket server = listener.accept()) {
            client.setSoTimeout(2000);
            NewBankClientHandler handler = new NewBankClientHandler(server);
            handler.setDaemon(true);
            handler.start();

            BufferedReader in = new BufferedReader(new InputStreamReader(
                    client.getInputStream(), StandardCharsets.UTF_8));
            PrintWriter out = new PrintWriter(client.getOutputStream(), true, StandardCharsets.UTF_8);
            logIn(in, out, username);

            out.println("QUIT now");
            assertEquals("FAIL: QUIT does not accept arguments.", in.readLine());
            out.println("quit");
            assertEquals("FAIL: Commands must be in uppercase.", in.readLine());
            out.println("SHOWMYACCOUNTS");
            assertEquals("Main: 10.00", in.readLine());
            assertEquals("", in.readLine());

            out.println("QUIT");
            assertEquals("SUCCESS: Goodbye.", in.readLine());
            assertNull(in.readLine());

            handler.join(2000);
            assertFalse(handler.isAlive());
        }
    }

    private String newCustomer() {
        String username = "R07_Quit_" + UUID.randomUUID();
        Customer customer = new Customer();
        customer.addAccount(new Account("Main", 10.0));
        bank.addNewCustomer(username, "Password", customer);
        return username;
    }

    private void logIn(BufferedReader in, PrintWriter out, String username) throws Exception {
        assertEquals("Enter Username", in.readLine());
        out.println(username);
        assertEquals("Enter Password", in.readLine());
        out.println("Password");
        assertEquals("Checking Details...", in.readLine());
        assertEquals("Log In Successful. What do you want to do?", in.readLine());
    }
}
