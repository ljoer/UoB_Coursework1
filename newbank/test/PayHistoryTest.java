package newbank.test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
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

public class PayHistoryTest {
    private final NewBank bank = NewBank.getBank();
    private String senderName;
    private String recipientName;
    private CustomerID senderId;
    private CustomerID recipientId;
    private CustomerID observerId;
    private Customer sender;
    private Customer recipient;
    private Account source;
    private Account destination;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString();
        senderName = "PaySender_" + suffix;
        recipientName = "PayRecipient_" + suffix;
        senderId = new CustomerID(senderName);
        recipientId = new CustomerID(recipientName);
        observerId = new CustomerID("PayObserver_" + suffix);
        sender = new Customer();
        source = new Account("Main", new BigDecimal("100.00"));
        sender.addAccount(source);
        sender.addAccount(new Account("Savings", new BigDecimal("50.00")));
        recipient = new Customer();
        destination = new Account("Checking", new BigDecimal("20.00"));
        recipient.addAccount(destination);
        recipient.addAccount(new Account("Main", new BigDecimal("80.00")));
        Customer observer = new Customer();
        observer.addAccount(new Account("Checking", new BigDecimal("30.00")));
        bank.addNewCustomer(senderName, sender);
        bank.addNewCustomer(recipientName, recipient);
        bank.addNewCustomer(observerId.getKey(), observer);
    }

    @Test
    void successfulPayRecordsOneMatchingPairForTheExplicitAccounts() {
        Instant before = Instant.now();
        assertEquals("You have paid " + recipientName + " 25.00", pay("25", "Main", "Checking"));
        Instant after = Instant.now();
        assertEquals(new BigDecimal("75.00"), source.getBalance());
        assertEquals(new BigDecimal("45.00"), destination.getBalance());
        assertEquals(new BigDecimal("50.00"), sender.getAccount("Savings").getBalance());
        assertEquals(new BigDecimal("80.00"), recipient.getAccount("Main").getBalance());
        assertTrue(sender.getAccount("Savings").getHistory().isEmpty());
        assertTrue(recipient.getAccount("Main").getHistory().isEmpty());
        assertEquals(1, source.getHistory().size());
        assertEquals(1, destination.getHistory().size());
        Transaction debit = source.getHistory().get(0);
        Transaction credit = destination.getHistory().get(0);
        assertEquals(debit.id(), credit.id());
        assertEquals(debit.timestamp(), credit.timestamp());
        assertFalse(debit.timestamp().isBefore(before));
        assertFalse(debit.timestamp().isAfter(after));
        assertEquals(Transaction.Type.PAY_OUT, debit.type());
        assertEquals(Transaction.Type.PAY_IN, credit.type());
        assertEquals(new BigDecimal("25.00"), debit.amount());
        assertEquals(debit.amount(), credit.amount());
        assertEquals(recipientName, debit.otherParty());
        assertEquals(senderName, credit.otherParty());
    }

    @Test
    void historyRemainsPrivateAndViewingItDoesNotChangeBalancesOrEntries() {
        pay("25", "Main", "Checking");
        String senderHistory = bank.processRequest(senderId, "HISTORY Main");
        String recipientHistory = bank.processRequest(recipientId, "HISTORY Checking");
        assertTrue(senderHistory.contains(" | PAY_OUT | 25.00 | " + recipientName));
        assertTrue(recipientHistory.contains(" | PAY_IN | 25.00 | " + senderName));
        assertEquals("FAIL: Account not found.", bank.processRequest(senderId, "HISTORY Checking"));
        assertEquals("No transactions for account Main.", bank.processRequest(recipientId, "HISTORY Main"));
        assertEquals("No transactions for account Checking.", bank.processRequest(observerId, "HISTORY Checking"));
        assertEquals(senderHistory, bank.processRequest(senderId, "HISTORY Main"));
        assertEquals(recipientHistory, bank.processRequest(recipientId, "HISTORY Checking"));
        assertEquals(new BigDecimal("75.00"), source.getBalance());
        assertEquals(new BigDecimal("45.00"), destination.getBalance());
        assertEquals(1, source.getHistory().size());
        assertEquals(1, destination.getHistory().size());
    }

    @Test
    void insufficientFundsCannotCreditTheRecipientOrRecordSuccess() {
        assertRejectedWithoutChanges("PAY " + recipientName + " 100.01 Main Checking");
    }

    @ParameterizedTest
    @ValueSource(strings = {"abc", "0", "-1", "0.001", "1e2", "NaN", "1000000.01", "+1", "1,00"})
    void invalidAmountsReturnFailureWithoutThrowingOrRecording(String amount) {
        assertRejectedWithoutChanges("PAY " + recipientName + " " + amount + " Main Checking");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{recipient}", "{recipient} 1", "{recipient} 1 Main", "{recipient} 1 Main Checking extra"})
    void incorrectSyntaxReturnsFailure(String arguments) {
        assertRejectedWithoutChanges("PAY " + arguments.replace("{recipient}", recipientName));
    }

    @ParameterizedTest
    @ValueSource(strings = {"main", "Checking", "Missing", "Main!", "abcdefghijklmnopqrstuvwxyz12345"})
    void sourceMustBeAnExactValidAccountNameOwnedByTheSender(String name) {
        assertRejectedWithoutChanges("PAY " + recipientName + " 1 " + name + " Checking");
    }

    @ParameterizedTest
    @ValueSource(strings = {"checking", "Savings", "Missing", "Checking!", "abcdefghijklmnopqrstuvwxyz12345"})
    void destinationMustBeAnExactValidAccountNameOwnedByTheRecipient(String name) {
        assertRejectedWithoutChanges("PAY " + recipientName + " 1 Main " + name);
    }

    @Test
    void unknownOrWrongCaseRecipientReturnsFailure() {
        assertRejectedWithoutChanges("PAY Missing_" + UUID.randomUUID() + " 1 Main Checking");
        assertRejectedWithoutChanges("PAY " + recipientName.toLowerCase(java.util.Locale.ROOT) + " 1 Main Checking");
    }

    @ParameterizedTest
    @ValueSource(strings = {"pay", "Pay", "pAy"})
    void payRequiresUppercase(String command) {
        assertEquals("FAIL: Commands must be in uppercase.", bank.processRequest(senderId,
                command + " " + recipientName + " 1 Main Checking"));
        assertTrue(source.getHistory().isEmpty());
        assertTrue(destination.getHistory().isEmpty());
    }

    @Test
    void sameAccountCannotReceiveBothSidesOfTheSamePayment() {
        assertRejectedWithoutChanges("PAY " + senderName + " 1 Main Main");
    }

    @Test
    void exactCentPaymentsCanEmptyTheSourceAccount() {
        source.withdraw(new BigDecimal("99.70"));
        assertEquals("You have paid " + recipientName + " 0.10", pay("0.1", "Main", "Checking"));
        assertEquals("You have paid " + recipientName + " 0.20", pay("0.20", "Main", "Checking"));
        assertEquals(new BigDecimal("0.00"), source.getBalance());
        assertEquals(new BigDecimal("20.30"), destination.getBalance());
        assertEquals(new BigDecimal("0.10"), source.getHistory().get(0).amount());
        assertEquals(new BigDecimal("0.20"), source.getHistory().get(1).amount());
        assertTrue(pay("0.01", "Main", "Checking").startsWith("FAIL:"));
        assertEquals(2, source.getHistory().size());
        assertEquals(2, destination.getHistory().size());
    }

    @Test
    void acceptsTheMaximumIndividualPaymentWithoutRounding() {
        source.deposit(new BigDecimal("999900.00"));
        assertEquals("You have paid " + recipientName + " 1000000.00", pay("1000000.00", "Main", "Checking"));
        assertEquals(new BigDecimal("0.00"), source.getBalance());
        assertEquals(new BigDecimal("1000020.00"), destination.getBalance());
        assertEquals(new BigDecimal("1000000.00"), source.getHistory().get(0).amount());
    }

    @Test
    void mixedMoveAndPayHistoryIsInCompletionOrderWithNoDuplicateRecording() {
        assertTrue(bank.processRequest(senderId, "MOVE 1 Main Savings").startsWith("SUCCESS:"));
        pay("2", "Main", "Checking");
        assertTrue(bank.processRequest(senderId, "MOVE 3 Savings Main").startsWith("SUCCESS:"));
        List<Transaction> entries = source.getHistory();
        assertEquals(List.of(Transaction.Type.MOVE_OUT, Transaction.Type.PAY_OUT, Transaction.Type.MOVE_IN),
                entries.stream().map(Transaction::type).toList());
        assertEquals(3, entries.stream().map(Transaction::id).distinct().count());
        String history = bank.processRequest(senderId, "HISTORY Main");
        assertEquals(5, history.lines().count());
        assertTrue(history.indexOf(entries.get(0).toString()) < history.indexOf(entries.get(1).toString()));
        assertTrue(history.indexOf(entries.get(1).toString()) < history.indexOf(entries.get(2).toString()));
        assertEquals(1, destination.getHistory().size());
    }

    @Test
    void failedPaymentDoesNotAlterExistingSuccessfulHistory() {
        pay("25", "Main", "Checking");
        List<Transaction> senderBefore = source.getHistory();
        List<Transaction> recipientBefore = destination.getHistory();
        assertTrue(pay("76", "Main", "Checking").startsWith("FAIL:"));
        assertEquals(senderBefore, source.getHistory());
        assertEquals(recipientBefore, destination.getHistory());
        assertEquals(new BigDecimal("75.00"), source.getBalance());
        assertEquals(new BigDecimal("45.00"), destination.getBalance());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void depositFailureRollsBackBothBalancesAndRecordsNothing(boolean failAfterDeposit) {
        Account rejecting = new Account("Rejecting", new BigDecimal("10.00")) {
            @Override
            public synchronized void deposit(BigDecimal amount) {
                if (failAfterDeposit) {
                    super.deposit(amount);
                }
                throw new IllegalStateException("Simulated deposit failure");
            }
        };
        recipient.addAccount(rejecting);
        String response = assertDoesNotThrow(() -> pay("5", "Main", "Rejecting"));
        assertTrue(response.startsWith("FAIL:"), response);
        assertEquals(new BigDecimal("100.00"), source.getBalance());
        assertEquals(new BigDecimal("10.00"), rejecting.getBalance());
        assertTrue(source.getHistory().isEmpty());
        assertTrue(rejecting.getHistory().isEmpty());
    }

    @Test
    void invalidHistoryMetadataIsRejectedBeforeAnyMoneyMoves() {
        Customer invalid = new Customer();
        Account invalidSource = new Account("Main", new BigDecimal("10.00"));
        invalid.addAccount(invalidSource);
        String invalidName = "Invalid|" + UUID.randomUUID();
        bank.addNewCustomer(invalidName, invalid);
        String response = assertDoesNotThrow(() -> bank.processRequest(new CustomerID(invalidName),
                "PAY " + recipientName + " 1 Main Checking"));
        assertTrue(response.startsWith("FAIL:"), response);
        assertEquals(new BigDecimal("10.00"), invalidSource.getBalance());
        assertEquals(new BigDecimal("20.00"), destination.getBalance());
        assertTrue(invalidSource.getHistory().isEmpty());
        assertTrue(destination.getHistory().isEmpty());
    }

    @Test
    void incorrectDepositIsRolledBackWithoutCompletedEntries() {
        Account incorrect = new Account("Incorrect", new BigDecimal("10.00")) {
            @Override
            public synchronized void deposit(BigDecimal amount) {
                super.deposit(amount.subtract(new BigDecimal("0.01")));
            }
        };
        recipient.addAccount(incorrect);
        assertEquals("FAIL: Payment failed. Please try again.", pay("5", "Main", "Incorrect"));
        assertEquals(new BigDecimal("100.00"), source.getBalance());
        assertEquals(new BigDecimal("10.00"), incorrect.getBalance());
        assertTrue(source.getHistory().isEmpty());
        assertTrue(incorrect.getHistory().isEmpty());
    }

    @Test
    void concurrentPaymentsProduceExactlyOneMatchingPairPerSuccess() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(4);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<String>> results = new ArrayList<>();
            for (int i = 0; i < 20; i++) {
                results.add(pool.submit(() -> {
                    assertTrue(start.await(5, TimeUnit.SECONDS));
                    return pay("1", "Main", "Checking");
                }));
            }
            start.countDown();
            for (Future<String> result : results) {
                assertEquals("You have paid " + recipientName + " 1.00", result.get(5, TimeUnit.SECONDS));
            }
        } finally {
            pool.shutdownNow();
            assertTrue(pool.awaitTermination(5, TimeUnit.SECONDS));
        }
        assertEquals(new BigDecimal("80.00"), source.getBalance());
        assertEquals(new BigDecimal("40.00"), destination.getBalance());
        assertEquals(20, source.getHistory().size());
        assertEquals(20, destination.getHistory().size());
        HashSet<UUID> ids = new HashSet<>();
        for (int i = 0; i < 20; i++) {
            Transaction debit = source.getHistory().get(i);
            Transaction credit = destination.getHistory().get(i);
            assertTrue(ids.add(debit.id()));
            assertEquals(debit.id(), credit.id());
            assertEquals(debit.timestamp(), credit.timestamp());
        }
    }

    private String pay(String amount, String from, String to) {
        return bank.processRequest(senderId, "PAY " + recipientName + " " + amount + " " + from + " " + to);
    }

    private void assertRejectedWithoutChanges(String command) {
        String response = assertDoesNotThrow(() -> bank.processRequest(senderId, command));
        assertTrue(response.startsWith("FAIL:"), response);
        assertEquals(new BigDecimal("100.00"), source.getBalance());
        assertEquals(new BigDecimal("20.00"), destination.getBalance());
        assertTrue(source.getHistory().isEmpty());
        assertTrue(destination.getHistory().isEmpty());
    }
}
