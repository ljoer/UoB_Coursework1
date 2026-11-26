package newbank.client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.net.UnknownHostException;

public class ExampleClient extends Thread{

    private Socket server;
	private PrintWriter bankServerOut;
	private BufferedReader userInput;
	private Thread bankServerResponceThread;

	public ExampleClient(String ip, int port) throws UnknownHostException, IOException {
		server = new Socket(ip,port);
		userInput = new BufferedReader(new InputStreamReader(System.in));
		bankServerOut = new PrintWriter(server.getOutputStream(), true);

		bankServerResponceThread = new Thread() {
			public void run() {
				try (BufferedReader bankServerIn = new BufferedReader(new InputStreamReader(server.getInputStream()))) {
					String response;
					while ((response = bankServerIn.readLine()) != null) {
						System.out.println(response);
					}
					System.out.println("Server disconnected.");
				} catch (IOException e) {
					System.out.println("Connection to server lost: " + e.getMessage());
				}
				// The keyboard loop is blocked waiting for input and can't be interrupted, so exit here
				System.exit(0);
			}
		};
		bankServerResponceThread.start();
	}


	public void run() {
		try {
			String command;
			while ((command = userInput.readLine()) != null) {
				bankServerOut.println(command);
			}
			// Input has ended: tell the server we're done, so it closes the session
			server.shutdownOutput();
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}

	public static void main(String[] args) throws UnknownHostException, IOException, InterruptedException {
		new ExampleClient("localhost",14002).start();
	}
}

