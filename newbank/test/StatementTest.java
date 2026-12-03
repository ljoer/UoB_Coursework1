package newbank.test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import newbank.server.Account;
import newbank.server.Customer;
import newbank.server.CustomerID;
import newbank.server.NewBank;
import newbank.server.Transaction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

public class StatementTest {
    private static final String RANGE = "0001-01-01 9999-12-31";
    private final NewBank bank = NewBank.getBank();
    private CustomerID ownerId;
    private CustomerID recipientId;
    private String recipientName;
    private Account main;
    private Account savings;
    private Account checking;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString();
        ownerId = new CustomerID("StatementOwner_" + suffix);
        recipientName = "StatementRecipient_" + suffix;
        recipientId = new CustomerID(recipientName);
        Customer owner = new Customer();
        main = new Account("Main", new BigDecimal("100.00"));
        savings = new Account("Savings", new BigDecimal("50.00"));
        owner.addAccount(main);
        owner.addAccount(savings);
        Customer recipient = new Customer();
        checking = new Account("Checking", new BigDecimal("20.00"));
        recipient.addAccount(checking);
        recipient.addAccount(new Account("Main", BigDecimal.ZERO));
        bank.addNewCustomer(ownerId.getKey(), owner);
        bank.addNewCustomer(recipientName, recipient);
    }

    @Test
    void statementContainsSuccessfulMoveAndPayWithTheCorrectDirectionalTotals() {
        assertTrue(request("MOVE 1.10 Savings Main").startsWith("SUCCESS:"));
        assertTrue(request("MOVE 2.20 Main Savings").startsWith("SUCCESS:"));
        assertEquals("You have paid " + recipientName + " 3.30",
                request("PAY " + recipientName + " 3.30 Main Checking"));
        assertEquals("You have paid " + ownerId.getKey() + " 4.40", bank.processRequest(recipientId,
                "PAY " + ownerId.getKey() + " 4.40 Checking Main"));
        List<Transaction> entries = main.getHistory();
        assertEquals(4, entries.size());
        String statement = request("STATEMENT Main " + RANGE);
        assertTrue(statement.startsWith("Statement for account Main from 0001-01-01 to 9999-12-31 (UTC):\n"));
        for (Transaction entry : entries) {
            assertTrue(statement.contains(entry.toString()));
        }
        assertTrue(statement.endsWith("Total incoming: 5.50\nTotal outgoing: 5.50\n"));
        assertEquals(8, statement.lines().count());
        assertTrue(request("STATEMENT Savings " + RANGE)
                .endsWith("Total incoming: 2.20\nTotal outgoing: 1.10\n"));
        assertTrue(bank.processRequest(recipientId, "STATEMENT Checking " + RANGE)
                .endsWith("Total incoming: 3.30\nTotal outgoing: 4.40\n"));
    }

    @Test
    void ownerOnlyLookupIsCaseSensitiveAndDoesNotRevealOtherCustomersHistory() {
        request("MOVE 1 Main Savings");
        String otherStatement = bank.processRequest(recipientId, "STATEMENT Main " + RANGE);
        assertTrue(otherStatement.contains("No transactions in this period."));
        assertFalse(otherStatement.contains(main.getHistory().get(0).id().toString()));
        assertEquals("FAIL: Account not found.", request("STATEMENT Checking " + RANGE));
        assertEquals("FAIL: Account not found.", request("STATEMENT Missing " + RANGE));
        assertEquals("FAIL: Account not found.", request("STATEMENT main " + RANGE));
    }

    @Test
    void failedTransfersAreAbsentAndViewingStatementsIsReadOnly() {
        request("MOVE 1 Main Savings");
        List<Transaction> mainHistory = main.getHistory();
        List<Transaction> savingsHistory = savings.getHistory();
        String accountsBefore = request("SHOWMYACCOUNTS");
        assertTrue(request("MOVE 1000 Main Savings").startsWith("FAIL:"));
        assertTrue(request("PAY " + recipientName + " 1000 Main Checking").startsWith("FAIL:"));
        String first = request("STATEMENT Main " + RANGE);
        assertEquals(first, request("STATEMENT Main " + RANGE));
        assertTrue(first.endsWith("Total incoming: 0.00\nTotal outgoing: 1.00\n"));
        assertEquals(accountsBefore, request("SHOWMYACCOUNTS"));
        assertEquals(mainHistory, main.getHistory());
        assertEquals(savingsHistory, savings.getHistory());
        assertTrue(checking.getHistory().isEmpty());
        assertEquals(new BigDecimal("20.00"), checking.getBalance());
    }

    @Test
    void emptyAccountsAndPeriodsWithoutTransactionsShowZeroTotals() {
        String empty = request("STATEMENT Main 2026-12-01 2026-12-03");
        assertEquals("Statement for account Main from 2026-12-01 to 2026-12-03 (UTC):\n"
                + "No transactions in this period.\nTotal incoming: 0.00\nTotal outgoing: 0.00\n", empty);
        request("MOVE 1 Main Savings");
        String outside = request("STATEMENT Main 0001-01-01 0001-01-01");
        assertTrue(outside.contains("No transactions in this period."));
        assertTrue(outside.endsWith("Total incoming: 0.00\nTotal outgoing: 0.00\n"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"STATEMENT", "STATEMENT Main", "STATEMENT Main 2026-12-01",
            "STATEMENT Main 2026-12-01 2026-12-03 extra"})
    void rejectsIncorrectArgumentCounts(String command) {
        assertEquals("FAIL: Incorrect syntax. Expected: STATEMENT <Account> <FromDate> <ToDate>", request(command));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Main!", "Main|Savings", "abcdefghijklmnopqrstuvwxyz12345", "M\u00e4in"})
    void rejectsInvalidAccountNames(String accountName) {
        assertEquals("FAIL: Invalid account name. Name must be 1-30 ASCII letters, numbers, or underscores.",
                request("STATEMENT " + accountName + " " + RANGE));
    }

    @ParameterizedTest
    @ValueSource(strings = {"statement", "Statement", "sTaTeMeNt"})
    void requiresAnUppercaseCommand(String command) {
        assertEquals("FAIL: Commands must be in uppercase.", request(command + " Main " + RANGE));
    }

    @ParameterizedTest
    @ValueSource(strings = {"2026-02-29 2026-12-03", "2026-12-01 2026-13-01",
            "2026-2-01 2026-12-03", "0000-01-01 2026-12-03"})
    void invalidDatesReturnFailureAndTheNextCommandStillWorks(String dates) {
        assertEquals("FAIL: Dates must be valid calendar dates in YYYY-MM-DD format (years 0001-9999).",
                request("STATEMENT Main " + dates));
        assertTrue(request("SHOWMYACCOUNTS").contains("Main: 100.00"));
        assertTrue(request("STATEMENT Main " + RANGE).startsWith("Statement for account Main"));
    }

    @Test
    void rejectsReversedRangesWithoutChangingBalances() {
        assertEquals("FAIL: FromDate must not be after ToDate.", request("STATEMENT Main 2026-12-03 2026-12-01"));
        assertEquals(new BigDecimal("100.00"), main.getBalance());
        assertTrue(main.getHistory().isEmpty());
    }

    @Test
    void keepsAuthenticationAndRequestLengthChecksAndListsTheCommandInHelp() {
        assertEquals("FAIL: Customer not found.", bank.processRequest(null, "STATEMENT Main " + RANGE));
        assertEquals("FAIL: Customer not found.", bank.processRequest(new CustomerID("Missing_" + UUID.randomUUID()),
                "STATEMENT Main " + RANGE));
        assertEquals("FAIL: Command exceeds maximum allowed length of 1024 bytes.", request("STATEMENT " + "a".repeat(1024)));
        assertTrue(request("HELP").contains("STATEMENT <Account> <FromDate> <ToDate>"));
        assertEquals(request("STATEMENT Main " + RANGE), request("  STATEMENT\tMain  " + RANGE + "  "));
    }

    private String request(String command) {
        return bank.processRequest(ownerId, command);
    }
}
