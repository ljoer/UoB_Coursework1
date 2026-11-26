package newbank.test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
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

public class HistoryTest {

    private final NewBank bank = NewBank.getBank();
    private CustomerID owner;
    private CustomerID other;
    private Account main;
    private Account savings;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString();
        Customer customer = new Customer();
        main = new Account("Main", new BigDecimal("1000.00"));
        savings = new Account("Savings", BigDecimal.ZERO);
        customer.addAccount(main);
        customer.addAccount(savings);
        customer.addAccount(new Account("Full", new BigDecimal("1000000.00")));
        bank.addNewCustomer("R09_Owner_" + suffix, "password", customer);
        owner = bank.checkLogInDetails("R09_Owner_" + suffix, "password");

        Customer otherCustomer = new Customer();
        otherCustomer.addAccount(new Account("Main", BigDecimal.ZERO));
        otherCustomer.addAccount(new Account("Private", BigDecimal.ZERO));
        bank.addNewCustomer("R09_Other_" + suffix, "password", otherCustomer);
        other = bank.checkLogInDetails("R09_Other_" + suffix, "password");
    }

    @Test
    void openingBalancesAndNewAccountsHaveEmptyHistory() {
        assertEquals("No transactions for account Main.", request("HISTORY Main"));
        assertTrue(request("NEWACCOUNT Emergency").startsWith("SUCCESS:"));
        assertEquals("No transactions for account Emergency.", request("HISTORY Emergency"));
        assertTrue(main.getHistory().isEmpty());
    }

    @Test
    void successfulMoveRecordsBothSidesWithMatchingIdAndTime() {
        Instant before = Instant.now();
        assertTrue(request("MOVE 12.3 Main Savings").startsWith("SUCCESS:"));
        Instant after = Instant.now();

        Transaction debit = main.getHistory().get(0);
        Transaction credit = savings.getHistory().get(0);
        assertEquals(1, main.getHistory().size());
        assertEquals(1, savings.getHistory().size());
        assertEquals(debit.id(), credit.id());
        assertEquals(debit.timestamp(), credit.timestamp());
        assertFalse(debit.timestamp().isBefore(before));
        assertFalse(debit.timestamp().isAfter(after));
        assertEquals(Transaction.Type.MOVE_OUT, debit.type());
        assertEquals(Transaction.Type.MOVE_IN, credit.type());
        assertEquals(new BigDecimal("12.30"), debit.amount());
        assertEquals(debit.amount(), credit.amount());
        assertEquals("Savings", debit.otherParty());
        assertEquals("Main", credit.otherParty());
        assertEquals(new BigDecimal("987.70"), main.getBalance());
        assertEquals(new BigDecimal("12.30"), savings.getBalance());
        assertEquals("History for account Main:\nID | Time (UTC) | Type | Amount | Other party\n"
                + debit + "\n", request("HISTORY Main"));
        assertEquals(debit.id() + " | " + debit.timestamp() + " | MOVE_OUT | 12.30 | Savings",
                debit.toString());
    }

    @Test
    void historyLookupIsCaseSensitiveAndOnlySearchesTheOwner() {
        request("MOVE 10 Main Savings");
        assertEquals("No transactions for account Main.", bank.processRequest(other, "HISTORY Main"));
        assertEquals("FAIL: Account not found.", bank.processRequest(other, "HISTORY Savings"));
        assertEquals("FAIL: Account not found.", request("HISTORY Private"));
        assertEquals("FAIL: Account not found.", request("HISTORY Missing"));
        assertEquals("FAIL: Account not found.", request("HISTORY main"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"HISTORY", "HISTORY Main Savings", "HISTORY Main extra args"})
    void rejectsIncorrectArgumentCounts(String command) {
        assertEquals("FAIL: Incorrect syntax. Expected: HISTORY <Account>", request(command));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Main!", "abcdefghijklmnopqrstuvwxyz12345", "M\u00e4in", "Main|Savings"})
    void rejectsInvalidAccountNames(String name) {
        assertEquals("FAIL: Invalid account name. Name must be 1-30 ASCII letters, numbers, or underscores.",
                request("HISTORY " + name));
    }

    @ParameterizedTest
    @ValueSource(strings = {"history Main", "History Main", "hIsToRy Main"})
    void requiresUppercaseCommand(String command) {
        assertEquals("FAIL: Commands must be in uppercase.", request(command));
    }

    @Test
    void retainsWhitespaceAndNameBoundaryRules() {
        assertEquals("No transactions for account Main.", request("  HISTORY\tMain  "));
        String name = "a".repeat(30);
        assertTrue(request("NEWACCOUNT " + name).startsWith("SUCCESS:"));
        assertEquals("No transactions for account " + name + ".", request("HISTORY " + name));
    }

    @Test
    void rejectsUnauthenticatedUnknownAndOversizedRequests() {
        assertEquals("FAIL: Customer not found.", bank.processRequest(null, "HISTORY Main"));
        assertEquals("FAIL: Customer not found.", bank.processRequest(
                new CustomerID("R09_Missing_" + UUID.randomUUID()), "HISTORY Main"));
        assertEquals("FAIL: Command exceeds maximum allowed length of 1024 bytes.",
                request("HISTORY " + "a".repeat(1017)));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "MOVE 1001 Main Savings", "MOVE 1 Main Main", "MOVE 1 Main Missing",
        "MOVE 1 Missing Savings", "MOVE 1 Main Full", "MOVE 0 Main Savings",
        "MOVE -1 Main Savings", "MOVE 1.001 Main Savings", "MOVE abc Main Savings",
        "MOVE 1000000.01 Main Savings", "MOVE 1 Main Private", "MOVE 1 Main"
    })
    void rejectedMovesDoNotCreateCompletedEntriesOrChangeBalances(String command) {
        assertTrue(request(command).startsWith("FAIL:"));
        assertTrue(main.getHistory().isEmpty());
        assertTrue(savings.getHistory().isEmpty());
        assertEquals(new BigDecimal("1000.00"), main.getBalance());
        assertEquals(new BigDecimal("0.00"), savings.getBalance());
    }

    @Test
    void rolledBackMoveDoesNotCreateCompletedEntries() {
        // Simulate a one-off inconsistent balance read after a withdrawal.
        Account source = new Account("Source", new BigDecimal("100.00")) {
            private boolean reportMismatch;

            @Override
            public synchronized boolean withdraw(BigDecimal amount) {
                boolean result = super.withdraw(amount);
                reportMismatch = result;
                return result;
            }

            @Override
            public synchronized BigDecimal getBalance() {
                if (reportMismatch) {
                    reportMismatch = false;
                    return super.getBalance().add(new BigDecimal("0.01"));
                }
                return super.getBalance();
            }
        };
        Account destination = new Account("Destination", BigDecimal.ZERO);
        Customer customer = new Customer();
        customer.addAccount(source);
        customer.addAccount(destination);

        assertEquals("FAIL: Transaction failed. Please try again.",
                bank.moveBetweenAccounts(customer, "10", "Source", "Destination"));
        assertEquals(new BigDecimal("100.00"), source.getBalance());
        assertEquals(new BigDecimal("0.00"), destination.getBalance());
        assertTrue(source.getHistory().isEmpty());
        assertTrue(destination.getHistory().isEmpty());
    }

    @Test
    void returnsImmutableSnapshotsInCompletionOrderWithUniqueTransferIds() {
        request("MOVE 1 Main Savings");
        List<Transaction> snapshot = main.getHistory();
        assertThrows(UnsupportedOperationException.class, snapshot::clear);
        request("MOVE 0.50 Savings Main");
        assertEquals(1, snapshot.size());
        assertEquals(2, main.getHistory().size());
        assertEquals(snapshot.get(0), main.getHistory().get(0));
        assertNotEquals(main.getHistory().get(0).id(), main.getHistory().get(1).id());
        assertEquals(Transaction.Type.MOVE_IN, main.getHistory().get(1).type());
        assertEquals(4, request("HISTORY Main").lines().count());
        String before = request("HISTORY Main");
        assertEquals(before, request("HISTORY Main"));
        assertEquals(2, main.getHistory().size());
        assertTrue(request("MOVE 10000 Main Savings").startsWith("FAIL:"));
        assertEquals(before, request("HISTORY Main"));
    }

    @Test
    void standaloneBalanceOperationsDoNotLogTransferOrRollbackSteps() {
        main.deposit(new BigDecimal("1.00"));
        assertTrue(main.withdraw(new BigDecimal("1.00")));
        assertTrue(main.getHistory().isEmpty());
    }

    @Test
    void concurrentMovesCreateExactlyOneMatchingPairPerSuccessfulTransfer() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(4);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<String>> results = new java.util.ArrayList<>();
            for (int i = 0; i < 20; i++) {
                results.add(pool.submit(() -> {
                    assertTrue(start.await(5, TimeUnit.SECONDS));
                    return request("MOVE 1 Main Savings");
                }));
            }
            start.countDown();
            for (Future<String> result : results) {
                assertTrue(result.get(5, TimeUnit.SECONDS).startsWith("SUCCESS:"));
            }
        } finally {
            pool.shutdownNow();
            assertTrue(pool.awaitTermination(5, TimeUnit.SECONDS));
        }
        List<Transaction> outgoing = main.getHistory();
        List<Transaction> incoming = savings.getHistory();
        assertEquals(20, outgoing.size());
        assertEquals(20, incoming.size());
        HashSet<UUID> ids = new HashSet<>();
        for (int i = 0; i < outgoing.size(); i++) {
            assertTrue(ids.add(outgoing.get(i).id()));
            assertEquals(outgoing.get(i).id(), incoming.get(i).id());
            assertEquals(outgoing.get(i).timestamp(), incoming.get(i).timestamp());
        }
        assertEquals(new BigDecimal("980.00"), main.getBalance());
        assertEquals(new BigDecimal("20.00"), savings.getBalance());
    }

    @Test
    void transactionRejectsValuesThatWouldCorruptHistoryRows() {
        UUID id = UUID.randomUUID();
        Instant time = Instant.now();
        for (String amount : List.of("0", "-1", "1.001")) {
            assertThrows(IllegalArgumentException.class, () -> new Transaction(
                    id, time, Transaction.Type.MOVE_OUT, new BigDecimal(amount), "Savings"));
        }
        for (String party : List.of("", " ", "A\nB", "A\rB", "A\tB", "A|B")) {
            assertThrows(IllegalArgumentException.class, () -> new Transaction(
                    id, time, Transaction.Type.PAY_OUT, BigDecimal.ONE, party));
        }
        assertThrows(NullPointerException.class, () -> new Transaction(
                null, time, Transaction.Type.MOVE_OUT, BigDecimal.ONE, "Savings"));
    }

    private String request(String command) {
        return bank.processRequest(owner, command);
    }
}
