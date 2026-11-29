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

public class PayHistorySocketTest {

    @Test
    @Timeout(15)
    void bothAuthenticatedClientsSeeTheirPaymentAndCanContinueAfterFailures() throws Exception {
        NewBank bank = NewBank.getBank();
        String suffix = UUID.randomUUID().toString();
        String senderName = "PaySocketSender_" + suffix;
        String recipientName = "PaySocketRecipient_" + suffix;
        Customer sender = new Customer();
        sender.addAccount(new Account("Main", 50.0));
        sender.addAccount(new Account("Reserve", 10.0));
        Customer recipient = new Customer();
        recipient.addAccount(new Account("Checking", 20.0));
        recipient.addAccount(new Account("Reserve", 30.0));
        bank.addNewCustomer(senderName, "Password", sender);
        bank.addNewCustomer(recipientName, "Password", recipient);

        try (ServerSocket listener = new ServerSocket(0);
             Socket senderClient = new Socket("127.0.0.1", listener.getLocalPort());
             Socket senderServer = listener.accept();
             Socket recipientClient = new Socket("127.0.0.1", listener.getLocalPort());
             Socket recipientServer = listener.accept()) {
            senderClient.setSoTimeout(3000);
            recipientClient.setSoTimeout(3000);
            NewBankClientHandler senderHandler = new NewBankClientHandler(senderServer);
            NewBankClientHandler recipientHandler = new NewBankClientHandler(recipientServer);
            senderHandler.setDaemon(true);
            recipientHandler.setDaemon(true);
            senderHandler.start();
            recipientHandler.start();
            try {
                BufferedReader senderIn = reader(senderClient);
                PrintWriter senderOut = writer(senderClient);
                BufferedReader recipientIn = reader(recipientClient);
                PrintWriter recipientOut = writer(recipientClient);
                logIn(senderIn, senderOut, senderName);
                logIn(recipientIn, recipientOut, recipientName);

                senderOut.println("PAY " + recipientName + " 25.00 Main Checking");
                assertEquals("You have paid " + recipientName + " 25.00", senderIn.readLine());
                senderOut.println("HISTORY Main");
                assertHistory(senderIn, sender.getAccount("Main"));
                recipientOut.println("HISTORY Checking");
                assertHistory(recipientIn, recipient.getAccount("Checking"));
                assertEquals(sender.getAccount("Main").getHistory().get(0).id(),
                        recipient.getAccount("Checking").getHistory().get(0).id());

                senderOut.println("PAY " + recipientName + " abc Main Checking");
                assertEquals("FAIL: Amount must contain digits with at most two decimal places.", senderIn.readLine());
                senderOut.println("PAY " + recipientName + " 26 Main Checking");
                assertEquals("FAIL: You cannot pay more than is in your account.", senderIn.readLine());
                senderOut.println("HISTORY Main");
                assertHistory(senderIn, sender.getAccount("Main"));
                recipientOut.println("HISTORY Checking");
                assertHistory(recipientIn, recipient.getAccount("Checking"));

                senderOut.println("HISTORY Checking");
                assertEquals("FAIL: Account not found.", senderIn.readLine());
                recipientOut.println("HISTORY Reserve");
                assertEquals("No transactions for account Reserve.", recipientIn.readLine());
                assertEquals(new BigDecimal("25.00"), sender.getAccount("Main").getBalance());
                assertEquals(new BigDecimal("45.00"), recipient.getAccount("Checking").getBalance());
                senderOut.println("QUIT");
                assertEquals(NewBank.QUIT_RESPONSE, senderIn.readLine());
                assertNull(senderIn.readLine());
                recipientOut.println("QUIT");
                assertEquals(NewBank.QUIT_RESPONSE, recipientIn.readLine());
                assertNull(recipientIn.readLine());
            } finally {
                senderClient.close();
                recipientClient.close();
                senderHandler.join(3000);
                recipientHandler.join(3000);
                assertFalse(senderHandler.isAlive());
                assertFalse(recipientHandler.isAlive());
            }
        }
    }

    private static void assertHistory(BufferedReader in, Account account) throws Exception {
        assertEquals("History for account " + account.getAccountName() + ":", in.readLine());
        assertEquals("ID | Time (UTC) | Type | Amount | Other party", in.readLine());
        assertEquals(1, account.getHistory().size());
        assertEquals(account.getHistory().get(0).toString(), in.readLine());
        assertEquals("", in.readLine());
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
