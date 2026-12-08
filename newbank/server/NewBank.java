package newbank.server;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.Map;

public class NewBank {

    private static final NewBank bank = new NewBank();
    private HashMap<String,Customer> customers;
    private Map<String, String> passwordHashes;

    // R06 & R07 Constraints
    public static final int MAX_COMMAND_BYTES = 1024;
    private static final Pattern VALID_NAME_PATTERN = Pattern.compile("^[a-zA-Z0-9_]{1,30}$");

    public static final String QUIT_RESPONSE = "SUCCESS: Goodbye.";
    public static final String COMMAND_TOO_LONG_RESPONSE =
            "FAIL: Command exceeds maximum allowed length of " + MAX_COMMAND_BYTES + " bytes.";

    private NewBank() {
        customers = new HashMap<>();
        passwordHashes = new HashMap<>();
        addTestData();
    }

    private void addTestData() {
        Customer bhagy = new Customer();
        bhagy.addAccount(new Account("Main", 1000.0));
        customers.put("Bhagy", bhagy);
        passwordHashes.put("Bhagy", PasswordHasher.hash("Password"));

        Customer christina = new Customer();
        christina.addAccount(new Account("Savings", 1500.0));
        customers.put("Christina", christina);
        passwordHashes.put("Christina", PasswordHasher.hash("Password"));

        Customer john = new Customer();
        john.addAccount(new Account("Checking", 250.0));
        customers.put("John", john);
        passwordHashes.put("John", PasswordHasher.hash("Password"));
    }

    // RO2: Add a new customer to the customers database
    public void addNewCustomer(String customerID, Customer customer){
        customers.put(customerID, customer);
    }

    public void addNewCustomer(String customerID, String password, Customer customer) {
        if (customerID == null || password == null || password.isEmpty() || customer == null) {
            throw new IllegalArgumentException("Customer ID, password and customer are required.");
        }

        customers.put(customerID, customer);
        passwordHashes.put(customerID, PasswordHasher.hash(password));
    }

    public static NewBank getBank() {
        return bank;
    }

    public synchronized CustomerID checkLogInDetails(String userName, String password) {
        String storedHash = passwordHashes.get(userName);
        if (!PasswordHasher.verify(password, storedHash)) {
            return null;
        }

        return new CustomerID(userName);
    }

    //R05: Required for getting a payeeID
    public synchronized CustomerID getLogInDetails(String userName) {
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
            return COMMAND_TOO_LONG_RESPONSE;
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

             case "MOVE":
                if (tokens.length != 4) {
                    return "FAIL: Incorrect syntax. Expected: MOVE <Amount> <From> <To>";
                }
                String amount = tokens[1];

                String moveFrom = tokens[2];
                if (!VALID_NAME_PATTERN.matcher(moveFrom).matches()) {
                    return "FAIL: Invalid from account name. Name must be 1-30 ASCII letters, numbers, or underscores.";
                }
                String moveToo = tokens[3];
                if (!VALID_NAME_PATTERN.matcher(moveToo).matches()) {
                    return "FAIL: Invalid to account name. Name must be 1-30 ASCII letters, numbers, or underscores.";
                }
                return moveBetweenAccounts(customers.get(customer.getKey()), amount, moveFrom, moveToo);

            case "HISTORY":
                if (tokens.length != 2) {
                    return "FAIL: Incorrect syntax. Expected: HISTORY <Account>";
                }
                if (!VALID_NAME_PATTERN.matcher(tokens[1]).matches()) {
                    return "FAIL: Invalid account name. Name must be 1-30 ASCII letters, numbers, or underscores.";
                }
                return showHistory(customer, tokens[1]);

            case "STATEMENT":
                if (tokens.length != 4) {
                    return "FAIL: Incorrect syntax. Expected: STATEMENT <Account> <FromDate> <ToDate>";
                }
                if (!VALID_NAME_PATTERN.matcher(tokens[1]).matches()) {
                    return "FAIL: Invalid account name. Name must be 1-30 ASCII letters, numbers, or underscores.";
                }
                return showStatement(customer, tokens[1], tokens[2], tokens[3]);

            case "QUIT":
                if (tokens.length != 1) {
                    return "FAIL: QUIT does not accept arguments.";
                }
                return QUIT_RESPONSE;

            case "HELP":
                if (tokens.length != 1) {
                    return "FAIL: HELP does not accept arguments.";
                }
                return helpText();

            case "PAY":
                if (tokens.length != 5) {
                    return "FAIL: Incorrect syntax. Expected: PAY <Recipient> <Amount> <From> <To>";
                }
                return payCustomer(customer, tokens[1], tokens[2], tokens[3], tokens[4]);

            default:
                if (command.equalsIgnoreCase("SHOWMYACCOUNTS") || command.equalsIgnoreCase("NEWACCOUNT")
                        || command.equalsIgnoreCase("MOVE") || command.equalsIgnoreCase("HISTORY")
                        || command.equalsIgnoreCase("HELP") || command.equalsIgnoreCase("QUIT")
                        || command.equalsIgnoreCase("PAY") || command.equalsIgnoreCase("STATEMENT")) {
                    return "FAIL: Commands must be in uppercase.";
                }

                return "FAIL: UNKNOWN_COMMAND '" + command + "'. Type HELP to see available commands.";
        }

        }


    // R07: lists the available commands and what each one needs.
    // PAY, HISTORY and QUIT use the syntax agreed in the Sprint 3 backlog;
    // update their lines here if the syntax changes.
    private String helpText() {
        return String.join("\n",
                "Available commands:",
                "SHOWMYACCOUNTS - Show your accounts and balances.",
                "NEWACCOUNT <Name> - Create a new account. Name: 1-30 letters, numbers or underscores.",
                "MOVE <Amount> <From> <To> - Move money between two of your accounts. Amount: more than 0, up to 1000000.00, max 2 decimal places.",
                "PAY <Recipient> <Amount> <From> <To> - Pay another NewBank customer from your <From> account into their <To> account.",
                "HISTORY <Account> - Show recent transactions on one of your accounts.",
                "STATEMENT <Account> <FromDate> <ToDate> - Show transactions and incoming/outgoing totals. Dates: YYYY-MM-DD, both included, UTC.",
                "HELP - Show this list.",
                "QUIT - End your session.",
                "Commands must be in uppercase.");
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

    private String showHistory(CustomerID customer, String accountName) {
        Account account = customers.get(customer.getKey()).getAccount(accountName);
        if (account == null) {
            return "FAIL: Account not found.";
        }
        List<Transaction> history = account.getHistory();
        if (history.isEmpty()) {
            return "No transactions for account " + accountName + ".";
        }
        StringBuilder response = new StringBuilder("History for account " + accountName + ":\n");
        response.append("ID | Time (UTC) | Type | Amount | Other party\n");
        for (Transaction transaction : history) {
            response.append(transaction).append('\n');
        }
        return response.toString();
    }

    private String showStatement(CustomerID customer, String accountName, String fromDate, String toDate) {
        Account account = customers.get(customer.getKey()).getAccount(accountName);
        if (account == null) {
            return "FAIL: Account not found.";
        }
        try {
            return AccountStatement.format(account.getAccountName(), account.getHistory(), fromDate, toDate);
        } catch (IllegalArgumentException e) {
            return "FAIL: " + e.getMessage();
        }
    }

    // Called under processRequest's bank lock, so the transfer and its two history
    // entries cannot interleave with another customer's command.
    private String payCustomer(CustomerID customer, String recipient, String amount,
                               String fromName, String toName) {
        BigDecimal payAmount;
        try {
            payAmount = AmountValidator.parseAmount(amount);
        } catch (IllegalArgumentException e) {
            return "FAIL: " + e.getMessage();
        }
        if (!VALID_NAME_PATTERN.matcher(fromName).matches()) {
            return "FAIL: Invalid from account name. Name must be 1-30 ASCII letters, numbers, or underscores.";
        }
        if (!VALID_NAME_PATTERN.matcher(toName).matches()) {
            return "FAIL: Invalid to account name. Name must be 1-30 ASCII letters, numbers, or underscores.";
        }
        Customer payee = customers.get(recipient);
        if (payee == null) {
            return "FAIL: " + recipient + " does not have a registered bank account.";
        }
        Account from = customers.get(customer.getKey()).getAccount(fromName);
        Account to = payee.getAccount(toName);
        if (from == null) {
            return "FAIL: No Account Exists";
        }
        if (to == null) {
            return "FAIL: The account you are trying to pay in to does not exist";
        }
        if (from == to) {
            return "FAIL: You cannot pay into the same account.";
        }

        // Adding a rejection. If the account has over 1000000.00 in it once it has been paid then reject

        BigDecimal AmountToBePaid = AmountValidator.parseAmount(amount);
        BigDecimal toBalance = to.getBalance();
        BigDecimal totalAmount = AmountToBePaid.add(toBalance);
        BigDecimal maximum = new BigDecimal("1000000.00");
        if (totalAmount.compareTo(maximum) > 0) {
            return "FAIL: Cannot PAY into this account. Choose another.";
        }

        // Validate both entries before touching balances. Failed payments never
        // publish the prepared entries, including failures during rollback.
        TransferEntries entries;
        try {
            entries = prepareTransfer(payAmount, Transaction.Type.PAY_OUT,
                    Transaction.Type.PAY_IN, customer.getKey(), recipient);
        } catch (IllegalArgumentException e) {
            return "FAIL: " + e.getMessage();
        }
        BigDecimal originalFrom = from.getBalance();
        BigDecimal originalTo = to.getBalance();
        try {
            if (!from.withdraw(payAmount)) {
                return "FAIL: You cannot pay more than is in your account.";
            }
            to.deposit(payAmount);
            if (from.getBalance().compareTo(originalFrom.subtract(payAmount)) != 0
                    || to.getBalance().compareTo(originalTo.add(payAmount)) != 0) {
                throw new IllegalStateException("Payment balances did not match the expected amounts.");
            }
        } catch (RuntimeException e) {
            // Check both balances even if restoring the first account fails.
            boolean fromRestored = restoreBalance(from, originalFrom);
            boolean toRestored = restoreBalance(to, originalTo);
            if (fromRestored && toRestored) {
                return "FAIL: Payment failed. Please try again.";
            }
            return "FAIL: Payment failed and account balances could not be restored. Please seek guidance from bank staff.";
        }
        recordSuccessfulTransfer(from, to, entries);
        return "You have paid " + recipient + " " + payAmount.toPlainString();
    }

    private boolean restoreBalance(Account account, BigDecimal original) {
        try {
            BigDecimal difference = original.subtract(account.getBalance());
            if (difference.signum() > 0) {
                account.deposit(difference);
            } else if (difference.signum() < 0 && !account.withdraw(difference.negate())) {
                return false;
            }
            return account.getBalance().compareTo(original) == 0;
        } catch (RuntimeException e) {
            return false;
        }
    }

    private record TransferEntries(Transaction debit, Transaction credit) { }

    private TransferEntries prepareTransfer(BigDecimal amount, Transaction.Type outgoing,
                                            Transaction.Type incoming, String sender, String recipient) {
        UUID id = UUID.randomUUID();
        Instant timestamp = Instant.now();
        return new TransferEntries(new Transaction(id, timestamp, outgoing, amount, recipient),
                new Transaction(id, timestamp, incoming, amount, sender));
    }

    // MOVE and PAY publish exactly one pair only after both balance updates succeed.
    private void recordSuccessfulTransfer(Account from, Account to, BigDecimal amount,
                                          Transaction.Type outgoing, Transaction.Type incoming,
                                          String sender, String recipient) {
        recordSuccessfulTransfer(from, to, prepareTransfer(amount, outgoing, incoming, sender, recipient));
    }

    private void recordSuccessfulTransfer(Account from, Account to, TransferEntries entries) {
        from.addTransaction(entries.debit());
        to.addTransaction(entries.credit());
    }

    // Method to move money between accounts. Validates that both accounts recieve the right amount of money otherwise
    // it tried to restore both accounts back to the original amount and raises an error.
    public synchronized String moveBetweenAccounts(
            Customer customer, String amount, String moveFrom, String moveTo) {

        BigDecimal moveAmount;
        try {
            moveAmount = AmountValidator.parseAmount(amount);
        } catch (IllegalArgumentException e) {
            return "FAIL: " + e.getMessage();
        }

        if (!verifyMoveAccounts(customer, moveFrom, moveTo)) {
            return "FAIL: Cannot find customers accounts.";
        }

        if (!verifyMoveDifferentAccounts(customer, moveFrom, moveTo)) {
            return "FAIL: You cannot move money into the same account. Please try again and select different accounts.";
        }

        if (!verifyMoveAmount(customer, moveFrom, amount)) {
            return "FAIL: You cannot move more than is in your account.";
        }

        if (!verifyMoveAccountMax(customer, moveTo, amount)) {
            return "FAIL: Your account can not have more than 1,000,000.00 within it. Please try again and select less money to move.";
        }

        Account fromAccount = customer.getAccount(moveFrom);
        Account toAccount = customer.getAccount(moveTo);

        BigDecimal originalFromBalance = fromAccount.getBalance();
        BigDecimal originalToBalance = toAccount.getBalance();

        TransferEntries entries;
        try {
            entries = prepareTransfer(
                    moveAmount,
                    Transaction.Type.MOVE_OUT,
                    Transaction.Type.MOVE_IN,
                    moveFrom,
                    moveTo);
        } catch (IllegalArgumentException e) {
            return "FAIL: " + e.getMessage();
        }

        BigDecimal expectedFromBalance = originalFromBalance.subtract(moveAmount);
        BigDecimal expectedToBalance = originalToBalance.add(moveAmount);

        try {
            if (!fromAccount.withdraw(moveAmount)) {
                return "FAIL: You cannot move more than is in your account.";
            }

            toAccount.deposit(moveAmount);

            if (fromAccount.getBalance().compareTo(expectedFromBalance) != 0
                    || toAccount.getBalance().compareTo(expectedToBalance) != 0) {
                throw new IllegalStateException("MOVE balances did not match the expected amounts.");
            }
        } catch (RuntimeException e) {
            // Try to restore both accounts, even if restoring the first one fails.
            boolean fromRestored = restoreBalance(fromAccount, originalFromBalance);
            boolean toRestored = restoreBalance(toAccount, originalToBalance);

            if (fromRestored && toRestored) {
                return "FAIL: Transaction failed. Please try again.";
            }

            return "FAIL: Transaction failed and account balances could not be restored. Please seek guidance from bank staff.";
        }

        // Record history only after both balance updates have succeeded.
        recordSuccessfulTransfer(fromAccount, toAccount, entries);

        return "SUCCESS: " + amount + " moved successfully from "
                + moveFrom + " to " + moveTo + ".";
    }

    // Making sure that both accounts belong to the customer. If they both belong to the customer then returns true
    private synchronized boolean verifyMoveAccounts(Customer customer, String moveFrom, String moveTo){
        if(customer.getAccount(moveFrom) == null || customer.getAccount(moveTo) == null){
            return false;
        } else {
            return true;
        }
    }

    // Making sure that the amount from "from" account has enough money without going into credit. If the "from"
    // account has enough money in it then returns true
    private synchronized boolean verifyMoveAmount(Customer customer, String moveFrom, String amount){
        Account account = customer.getAccount(moveFrom);
        if(account == null){
            return false;
        }
        BigDecimal inputAmount = AmountValidator.parseAmount(amount);
        BigDecimal fromBalance = account.getBalance();
        if(fromBalance.compareTo(inputAmount) < 0){
            return false;
        }
        return true;
    }

    // Making sure the "from" account and "too" account are different account. If they are different it returns true
    private synchronized boolean verifyMoveDifferentAccounts(Customer customer, String moveFrom, String moveTo){
        Account fromAccount = customer.getAccount(moveFrom);
        if(fromAccount == null){
            return false;
        }
        Account toAccount = customer.getAccount(moveTo);
        if(toAccount == null){
            return false;
        }
        if(fromAccount == toAccount){
            return false;
        }
        return true;
    }

    // Making sure that the amount moved + the "too" account < 1,000,000.00. If account after transfer is < 1,000,000.00
    // the method will return true
    private synchronized boolean verifyMoveAccountMax(Customer customer, String moveTo, String amount){
        Account toAccount = customer.getAccount(moveTo);
        if(toAccount == null){
            return false;
        }
        BigDecimal moveAmount = AmountValidator.parseAmount(amount);
        BigDecimal toBalance = toAccount.getBalance();
        BigDecimal combinedAmount = moveAmount.add(toBalance);
        BigDecimal accountMax = new BigDecimal("1000000.00");
        if(combinedAmount.compareTo(accountMax) > 0){
            return false;
        }
        return true;
    }
}
