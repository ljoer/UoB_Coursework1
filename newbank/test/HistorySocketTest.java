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

public class HistorySocketTest {

    @Test
    @Timeout(15)
    void multiLineHistoryIsCompleteAndTheSameSessionCanContinue() throws Exception {
        String username = "R09_Socket_" + UUID.randomUUID();
        Customer customer = new Customer();
        customer.addAccount(new Account("Main", 100.0));
        customer.addAccount(new Account("Savings", 0.0));
        NewBank.getBank().addNewCustomer(username, "Password", customer);

        try (ServerSocket listener = new ServerSocket(0);
             Socket client = new Socket("127.0.0.1", listener.getLocalPort());
             Socket server = listener.accept()) {
            client.setSoTimeout(2000);
            NewBankClientHandler handler = new NewBankClientHandler(server);
            handler.setDaemon(true);
            handler.start();
            try {
                BufferedReader in = new BufferedReader(new InputStreamReader(
                        client.getInputStream(), StandardCharsets.UTF_8));
                PrintWriter out = new PrintWriter(client.getOutputStream(), true, StandardCharsets.UTF_8);
                assertEquals("Enter Username", in.readLine());
                out.println(username);
                assertEquals("Enter Password", in.readLine());
                out.println("Password");
                assertEquals("Checking Details...", in.readLine());
                assertEquals("Log In Successful. What do you want to do?", in.readLine());

                out.println("MOVE 10 Main Savings");
                assertEquals("SUCCESS: 10 moved successfully from Main to Savings.", in.readLine());
                out.println("MOVE 0.25 Main Savings");
                assertEquals("SUCCESS: 0.25 moved successfully from Main to Savings.", in.readLine());
                out.println("HISTORY Main");
                assertEquals("History for account Main:", in.readLine());
                assertEquals("ID | Time (UTC) | Type | Amount | Other party", in.readLine());
                assertEquals(customer.getAccount("Main").getHistory().get(0).toString(), in.readLine());
                assertEquals(customer.getAccount("Main").getHistory().get(1).toString(), in.readLine());
                assertEquals("", in.readLine());

                out.println("HISTORY Missing");
                assertEquals("FAIL: Account not found.", in.readLine());
                out.println("NEWACCOUNT Emergency");
                assertEquals("SUCCESS: Account Emergency created.", in.readLine());
                out.println("HISTORY Emergency");
                assertEquals("No transactions for account Emergency.", in.readLine());
            } finally {
                client.close();
                handler.join(2000);
                assertFalse(handler.isAlive());
            }
        }
    }
}
