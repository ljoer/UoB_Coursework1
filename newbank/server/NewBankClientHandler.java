package newbank.server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class NewBankClientHandler extends Thread {

    private NewBank bank;
    private BufferedReader in;
    private PrintWriter out;

    public NewBankClientHandler(Socket s) throws IOException {
        bank = NewBank.getBank();
        in = new BufferedReader(new InputStreamReader(s.getInputStream()));
        out = new PrintWriter(s.getOutputStream(), true);
    }

    public void run() {
        try {
            CustomerID customer = null;
            int failedAttempts = 0;
            final int MAX_ATTEMPTS = 3;

            while (customer == null && failedAttempts < MAX_ATTEMPTS) {
                out.println("Enter Username");
                String userName = in.readLine();
                if (userName == null) {
                    return;
                }

                out.println("Enter Password");
                String password = in.readLine();
                if (password == null) {
                    return;
                }

                out.println("Checking Details...");
                customer = bank.checkLogInDetails(userName, password);

                if (customer == null) {
                    failedAttempts++;
                    out.println("FAIL: Invalid username or password");
                }
            }

            if (customer != null) {
                out.println("Log In Successful. What do you want to do?");

                while (true) {
                    String request = in.readLine();
                    if (request == null) {
                        break;
                    }

                    System.out.println("Request from " + customer.getKey());
                    String response = bank.processRequest(customer, request);
                    out.println(response);

                    // Leaving the loop lets the finally block close the connection
                    if (NewBank.QUIT_RESPONSE.equals(response)) {
                        break;
                    }
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            try {
                in.close();
                out.close();
            } catch (IOException e) {
                e.printStackTrace();
                Thread.currentThread().interrupt();
            }
        }
    }
}