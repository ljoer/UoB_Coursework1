package newbank.test;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import newbank.server.Account;
import newbank.server.Customer;
import newbank.server.NewBank;
import newbank.server.NewBankClientHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import static org.junit.jupiter.api.Assertions.*;

public class NewBankSessionIsolationTest {

	@Test
	@Timeout(15)
	@DisplayName("R14: disconnecting one client leaves another client's session usable")
	void disconnectingOneClientDoesNotAffectAnotherSession() throws Exception {
		// Separate fixtures avoid depending on accounts changed by other tests.
		Customer firstCustomer = new Customer();
		firstCustomer.addAccount(new Account("Main", 1000.0));
		Customer secondCustomer = new Customer();
		secondCustomer.addAccount(new Account("Savings", 1500.0));
		secondCustomer.addAccount(new Account("Reserve", 25.0));
		NewBank.getBank().addNewCustomer("R14_DisconnectingCustomer","Password", firstCustomer);
		NewBank.getBank().addNewCustomer("R14_ActiveCustomer","Password", secondCustomer);

		try (ServerSocket listener = new ServerSocket(0);
			 Socket firstClient = new Socket("127.0.0.1", listener.getLocalPort());
			 Socket firstServerSocket = listener.accept();
			 Socket secondClient = new Socket("127.0.0.1", listener.getLocalPort());
			 Socket secondServerSocket = listener.accept()) {
			firstClient.setSoTimeout(2000);
			secondClient.setSoTimeout(2000);
			NewBankClientHandler firstHandler = new NewBankClientHandler(firstServerSocket);
			NewBankClientHandler secondHandler = new NewBankClientHandler(secondServerSocket);
			// A broken handler must not keep the test JVM running after a failure.
			firstHandler.setDaemon(true);
			secondHandler.setDaemon(true);
			firstHandler.start();
			secondHandler.start();

			try {
				BufferedReader firstIn = reader(firstClient);
				BufferedReader secondIn = reader(secondClient);
				PrintWriter firstOut = writer(firstClient);
				PrintWriter secondOut = writer(secondClient);
				logIn(firstIn, firstOut, "R14_DisconnectingCustomer");
				logIn(secondIn, secondOut, "R14_ActiveCustomer");

				firstOut.println("SHOWMYACCOUNTS");
				assertEquals("Main: 1000.00\n", readAccounts(firstIn));
				secondOut.println("SHOWMYACCOUNTS");
				String secondAccounts = "Savings: 1500.00\nReserve: 25.00\n";
				assertEquals(secondAccounts, readAccounts(secondIn));

				firstClient.close();
				firstHandler.join(2000);
				assertFalse(firstHandler.isAlive(), "Disconnected client's handler must stop");
				assertTrue(secondHandler.isAlive(), "Other client's handler must remain active");

				// Reuse the same socket without logging in again after EOF was handled.
				secondOut.println("SHOWMYACCOUNTS");
				assertEquals(secondAccounts, readAccounts(secondIn),
						"The remaining session must retain its customer and balances");
				secondOut.println("NEWACCOUNT Emergency");
				assertEquals("SUCCESS: Account Emergency created.", secondIn.readLine());
				secondOut.println("SHOWMYACCOUNTS");
				assertEquals(secondAccounts + "Emergency: 0.00\n", readAccounts(secondIn));
			} finally {
				// Also release handlers when a login or response assertion fails.
				firstClient.close();
				secondClient.close();
				firstHandler.join(2000);
				secondHandler.join(2000);
			}
		}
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

	private static String readAccounts(BufferedReader in) throws Exception {
		StringBuilder accounts = new StringBuilder();
		// Account listings end with a blank line added by the handler's println.
		while (true) {
			String line = in.readLine();
			assertNotNull(line, "Client disconnected before the account response finished");
			if (line.isEmpty()) {
				return accounts.toString();
			}
			accounts.append(line).append('\n');
		}
	}
}
