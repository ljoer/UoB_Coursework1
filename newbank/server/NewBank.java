package newbank.server;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.regex.Pattern;

public class NewBank {

    private static final NewBank bank = new NewBank();
    private HashMap<String,Customer> customers;

    // R06 & R07 Constraints
    private static final int MAX_COMMAND_BYTES = 1024;
    private static final Pattern VALID_NAME_PATTERN = Pattern.compile("^[a-zA-Z0-9_]{1,30}$");

    private NewBank() {
        customers = new HashMap<>();
        addTestData();
    }

    private void addTestData() {
        Customer bhagy = new Customer();
        bhagy.addAccount(new Account("Main", 1000.0));
        customers.put("Bhagy", bhagy);

        Customer christina = new Customer();
        christina.addAccount(new Account("Savings", 1500.0));
        customers.put("Christina", christina);

        Customer john = new Customer();
        john.addAccount(new Account("Checking", 250.0));
        customers.put("John", john);
    }

    // RO2
    // Add a new customer to the customers database
    public void addNewCustomer(String customerID, Customer customer){
        customers.put(customerID, customer);
    }

    public static NewBank getBank() {
        return bank;
    }

    public synchronized CustomerID checkLogInDetails(String userName, String password) {
        if(customers.containsKey(userName)) {
            return new CustomerID(userName);
        }
        return null;
    }

    // commands from the NewBank customer are processed in this method
    public synchronized String processRequest(CustomerID customer, String request) {
        // 1. Guard against null or over-length input (1024-byte ceiling)
        if (request == null) {
            return "FAIL: Empty command received.";
        }
        if (request.getBytes(StandardCharsets.UTF_8).length > MAX_COMMAND_BYTES) {
            return "FAIL: Command exceeds maximum allowed length of 1024 bytes.";
        }

        String trimmed = request.trim();
        if (trimmed.isEmpty()) {
            return "FAIL: Blank input. Please enter a valid command.";
        }

        // 2. Authenticate customer session
        if (customer == null || !customers.containsKey(customer.getKey())) {
            return "FAIL: Customer not found.";
        }

        // 3. Tokenise command and arguments by whitespace
        String[] tokens = trimmed.split("\\s+");
        String command = tokens[0];

        // 4. Command Routing & Exact Argument Count Validation
        switch (command) {
            case "SHOWMYACCOUNTS":
                if (tokens.length != 1) {
                    return "FAIL: SHOWMYACCOUNTS does not accept arguments.";
                }
                else if (customers.get(customer.getKey()).totalAccounts() == 0){
                    return "No Account Exists";
                }

                return showMyAccounts(customer);

            case "NEWACCOUNT":
                if (tokens.length != 2) {
                    return "FAIL: Incorrect syntax. Expected: NEWACCOUNT <Name>";
                }
                String accountName = tokens[1];
                if (!VALID_NAME_PATTERN.matcher(accountName).matches()) {
                    return "FAIL: Invalid account name. Name must be 1-30 ASCII letters, numbers, or underscores.";
                }
                return createAccount(customer, accountName);

            default:
                if (command.equalsIgnoreCase("SHOWMYACCOUNTS") || command.equalsIgnoreCase("NEWACCOUNT")) {
                    return "FAIL: Commands must be in uppercase.";
                }
                return "FAIL: Unknown command '" + command + "'.";
        }
    }

    private String showMyAccounts(CustomerID customer) {
        return (customers.get(customer.getKey())).accountsToString();
    }

    private String createAccount(CustomerID customer, String accountName) {
        Customer c = customers.get(customer.getKey());
        if (c != null) {
            if (c.hasAccount(accountName)) {
                return "FAIL: Account " + accountName + " already exists.";
            }
            c.addAccount(new Account(accountName, 0.0));
            return "SUCCESS: Account " + accountName + " created.";
        }
        return "FAIL: Customer not found.";
    }
}
