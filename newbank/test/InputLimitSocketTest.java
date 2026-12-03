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
import newbank.server.NewBank;
import newbank.server.NewBankClientHandler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import static org.junit.jupiter.api.Assertions.*;

public class InputLimitSocketTest {

    private static final String TOO_LONG = "A".repeat(2_000_000);

    @Test
    @Timeout(15)
    void oversizedCommandFailsAndSessionContinues() throws Exception {
        String username = newCustomer();

        try (ServerSocket listener = new ServerSocket(0);
             Socket client = new Socket("127.0.0.1", listener.getLocalPort());
             Socket server = listener.accept()) {
            client.setSoTimeout(5000);
            NewBankClientHandler handler = startHandler(server);
            BufferedReader in = reader(client);
            PrintWriter out = writer(client);
            logIn(in, out, username);

            out.println("SHOWMYACCOUNTS " + TOO_LONG);
            assertEquals(NewBank.COMMAND_TOO_LONG_RESPONSE, in.readLine());

            out.println("SHOWMYACCOUNTS");
            assertEquals("Main: 10.00", in.readLine());
            assertEquals("", in.readLine());

            out.println("QUIT");
            assertEquals("SUCCESS: Goodbye.", in.readLine());
            handler.join(2000);
            assertFalse(handler.isAlive());
        }
    }

    @Test
    @Timeout(15)
    void oversizedLoginCountsAsFailedAttempt() throws Exception {
        String username = newCustomer();

        try (ServerSocket listener = new ServerSocket(0);
             Socket client = new Socket("127.0.0.1", listener.getLocalPort());
             Socket server = listener.accept()) {
            client.setSoTimeout(5000);
            NewBankClientHandler handler = startHandler(server);
            BufferedReader in = reader(client);
            PrintWriter out = writer(client);

            // Oversized username, then oversized password, then both
            failLogIn(in, out, TOO_LONG, "Password");
            failLogIn(in, out, username, TOO_LONG);
            failLogIn(in, out, TOO_LONG, TOO_LONG);

            assertNull(in.readLine(), "The server should close the connection after 3 failed attempts");
            handler.join(2000);
            assertFalse(handler.isAlive());
        }
    }

    @Test
    @Timeout(15)
    void oversizedInputDoesNotAffectAnotherClient() throws Exception {
        String sender = newCustomer();
        String other = newCustomer();

        try (ServerSocket listener = new ServerSocket(0);
             Socket senderClient = new Socket("127.0.0.1", listener.getLocalPort());
             Socket senderServer = listener.accept();
             Socket otherClient = new Socket("127.0.0.1", listener.getLocalPort());
             Socket otherServer = listener.accept()) {
            senderClient.setSoTimeout(5000);
            otherClient.setSoTimeout(5000);
            startHandler(senderServer);
            startHandler(otherServer);
            BufferedReader senderIn = reader(senderClient);
            PrintWriter senderOut = writer(senderClient);
            BufferedReader otherIn = reader(otherClient);
            PrintWriter otherOut = writer(otherClient);
            logIn(senderIn, senderOut, sender);
            logIn(otherIn, otherOut, other);

            // Start a huge command but don't finish it yet
            senderOut.print(TOO_LONG);
            senderOut.flush();

            otherOut.println("SHOWMYACCOUNTS");
            assertEquals("Main: 10.00", otherIn.readLine());
            assertEquals("", otherIn.readLine());

            senderOut.println();
            assertEquals(NewBank.COMMAND_TOO_LONG_RESPONSE, senderIn.readLine());
            senderOut.println("SHOWMYACCOUNTS");
            assertEquals("Main: 10.00", senderIn.readLine());
        }
    }

    @Test
    @Timeout(15)
    void disconnectDuringOversizedCommandStopsOnlyThatSession() throws Exception {
        String leaving = newCustomer();
        String staying = newCustomer();

        try (ServerSocket listener = new ServerSocket(0);
             Socket leavingClient = new Socket("127.0.0.1", listener.getLocalPort());
             Socket leavingServer = listener.accept();
             Socket stayingClient = new Socket("127.0.0.1", listener.getLocalPort());
             Socket stayingServer = listener.accept()) {
            leavingClient.setSoTimeout(5000);
            stayingClient.setSoTimeout(5000);
            NewBankClientHandler leavingHandler = startHandler(leavingServer);
            NewBankClientHandler stayingHandler = startHandler(stayingServer);
            BufferedReader leavingIn = reader(leavingClient);
            PrintWriter leavingOut = writer(leavingClient);
            BufferedReader stayingIn = reader(stayingClient);
            PrintWriter stayingOut = writer(stayingClient);
            logIn(leavingIn, leavingOut, leaving);
            logIn(stayingIn, stayingOut, staying);

            leavingOut.print(TOO_LONG);
            leavingOut.flush();
            leavingClient.close();

            leavingHandler.join(5000);
            assertFalse(leavingHandler.isAlive(), "The disconnected client's handler should stop");
            assertTrue(stayingHandler.isAlive(), "The other client's handler should keep running");

            stayingOut.println("SHOWMYACCOUNTS");
            assertEquals("Main: 10.00", stayingIn.readLine());
        }
    }

    private String newCustomer() {
        String username = "R06_Limit_" + UUID.randomUUID();
        Customer customer = new Customer();
        customer.addAccount(new Account("Main", 10.0));
        NewBank.getBank().addNewCustomer(username, "Password", customer);
        return username;
    }

    private static NewBankClientHandler startHandler(Socket server) throws Exception {
        NewBankClientHandler handler = new NewBankClientHandler(server);
        handler.setDaemon(true);
        handler.start();
        return handler;
    }

    private static BufferedReader reader(Socket socket) throws Exception {
        return new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
    }

    private static PrintWriter writer(Socket socket) throws Exception {
        return new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
    }

    private static void logIn(BufferedReader in, PrintWriter out, String username) throws Exception {
        assertEquals("Enter Username", in.readLine());
        out.println(username);
        assertEquals("Enter Password", in.readLine());
        out.println("Password");
        assertEquals("Checking Details...", in.readLine());
        assertEquals("Log In Successful. What do you want to do?", in.readLine());
    }

    private static void failLogIn(BufferedReader in, PrintWriter out, String username, String password)
            throws Exception {
        assertEquals("Enter Username", in.readLine());
        out.println(username);
        assertEquals("Enter Password", in.readLine());
        out.println(password);
        assertEquals("Checking Details...", in.readLine());
        assertEquals("FAIL: Invalid username or password", in.readLine());
    }
}
