package newbank.test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import newbank.server.AccountStatement;
import newbank.server.Transaction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

public class AccountStatementTest {

    @Test
    void includesBothUtcBoundaryDatesDownToTheLastNanosecond() {
        Transaction before = entry("before", "2026-11-30T23:59:59.999999999Z", Transaction.Type.PAY_IN, "99");
        Transaction start = entry("start", "2026-12-01T00:00:00Z", Transaction.Type.MOVE_IN, "0.10");
        Transaction middle = entry("middle", "2026-12-02T12:00:00Z", Transaction.Type.PAY_OUT, "0.20");
        Transaction end = entry("end", "2026-12-03T23:59:59.999999999Z", Transaction.Type.PAY_IN, "0.30");
        Transaction after = entry("after", "2026-12-04T00:00:00Z", Transaction.Type.MOVE_OUT, "99");
        String result = AccountStatement.format("Main", List.of(before, start, middle, end, after),
                "2026-12-01", "2026-12-03");

        assertEquals("Statement for account Main from 2026-12-01 to 2026-12-03 (UTC):\n"
                + "ID | Time (UTC) | Type | Amount | Other party\n"
                + start + "\n" + middle + "\n" + end + "\n"
                + "Total incoming: 0.40\nTotal outgoing: 0.20\n", result);
        assertFalse(result.contains(before.id().toString()));
        assertFalse(result.contains(after.id().toString()));
    }

    @Test
    void includesAllFourTypesAndSortsChronologicallyWithoutChangingTheInput() {
        Transaction first = entry("one", "2026-12-01T01:00:00Z", Transaction.Type.MOVE_OUT, "10");
        Transaction second = entry("two", "2026-12-01T02:00:00Z", Transaction.Type.MOVE_IN, "20");
        Transaction third = entry("three", "2026-12-01T03:00:00Z", Transaction.Type.PAY_OUT, "30");
        Transaction fourth = entry("four", "2026-12-01T04:00:00Z", Transaction.Type.PAY_IN, "40");
        List<Transaction> history = new ArrayList<>(List.of(fourth, second, first, third));
        List<Transaction> before = List.copyOf(history);
        String result = AccountStatement.format("Main", history, "2026-12-01", "2026-12-01");

        assertTrue(result.indexOf(first.toString()) < result.indexOf(second.toString()));
        assertTrue(result.indexOf(second.toString()) < result.indexOf(third.toString()));
        assertTrue(result.indexOf(third.toString()) < result.indexOf(fourth.toString()));
        assertTrue(result.endsWith("Total incoming: 60.00\nTotal outgoing: 40.00\n"));
        assertEquals(before, history);
        assertEquals(8, result.lines().count());
    }

    @Test
    void preservesCompletionOrderWhenTwoEntriesHaveIdenticalTimestamps() {
        Transaction first = entry("first", "2026-12-01T12:00:00Z", Transaction.Type.PAY_IN, "1");
        Transaction second = entry("second", "2026-12-01T12:00:00Z", Transaction.Type.MOVE_OUT, "2");
        String result = AccountStatement.format("Main", List.of(first, second), "2026-12-01", "2026-12-01");
        assertTrue(result.indexOf(first.toString()) < result.indexOf(second.toString()));
    }

    @Test
    void emptyHistoryAndNoMatchingEntriesHaveAClearMessageAndZeroTotals() {
        String expected = "Statement for account Main from 2026-12-01 to 2026-12-03 (UTC):\n"
                + "No transactions in this period.\nTotal incoming: 0.00\nTotal outgoing: 0.00\n";
        assertEquals(expected, AccountStatement.format("Main", List.of(), "2026-12-01", "2026-12-03"));
        Transaction outside = entry("outside", "2026-11-30T00:00:00Z", Transaction.Type.PAY_OUT, "10");
        assertEquals(expected, AccountStatement.format("Main", List.of(outside), "2026-12-01", "2026-12-03"));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "2026-2-01", "2026-02-1", "26-02-01", "2026/02/01", "2026-02-29",
            "2025-02-29", "2026-04-31", "2026-13-01", "2026-00-01", "2026-01-00", "2026-01-32",
            "0000-01-01", "10000-01-01", "+2026-01-01", "2026-12-01T00:00:00Z", " 2026-12-01",
            "2026-12-01 ", "2026-12-01Z", "\u0662\u0660\u0662\u0666-12-01"})
    void rejectsMalformedAndImpossibleDatesOnEitherSide(String date) {
        String message = "Dates must be valid calendar dates in YYYY-MM-DD format (years 0001-9999).";
        assertEquals(message, assertThrows(IllegalArgumentException.class,
                () -> AccountStatement.format("Main", List.of(), date, "2026-12-03")).getMessage());
        assertEquals(message, assertThrows(IllegalArgumentException.class,
                () -> AccountStatement.format("Main", List.of(), "2026-12-01", date)).getMessage());
    }

    @Test
    void rejectsReversedDateRanges() {
        assertEquals("FromDate must not be after ToDate.", assertThrows(IllegalArgumentException.class,
                () -> AccountStatement.format("Main", List.of(), "2026-12-03", "2026-12-01")).getMessage());
    }

    @Test
    void acceptsLeapDayAndTheDocumentedYearLimitsWithoutOverflow() {
        Transaction leap = entry("leap", "2028-02-29T12:00:00Z", Transaction.Type.PAY_IN, "1");
        assertTrue(AccountStatement.format("Main", List.of(leap), "2028-02-29", "2028-02-29")
                .contains(leap.toString()));
        Transaction last = entry("last", "9999-12-31T23:59:59.999999999Z", Transaction.Type.MOVE_IN, "2");
        assertTrue(AccountStatement.format("Main", List.of(last), "0001-01-01", "9999-12-31")
                .endsWith("Total incoming: 2.00\nTotal outgoing: 0.00\n"));
    }

    @Test
    void totalsUseExactDecimalArithmeticAndCanExceedThePerTransferLimit() {
        List<Transaction> history = List.of(
                entry("a", "2026-12-01T12:00:00Z", Transaction.Type.PAY_IN, "1000000.00"),
                entry("b", "2026-12-01T13:00:00Z", Transaction.Type.MOVE_IN, "1000000.00"),
                entry("c", "2026-12-01T14:00:00Z", Transaction.Type.MOVE_IN, "0.10"),
                entry("d", "2026-12-01T15:00:00Z", Transaction.Type.PAY_IN, "0.20"));
        String result = AccountStatement.format("Main", history, "2026-12-01", "2026-12-01");
        assertTrue(result.endsWith("Total incoming: 2000000.30\nTotal outgoing: 0.00\n"));
    }

    private static Transaction entry(String id, String time, Transaction.Type type, String amount) {
        return new Transaction(UUID.nameUUIDFromBytes(id.getBytes(StandardCharsets.UTF_8)),
                Instant.parse(time), type, new BigDecimal(amount), "OtherParty");
    }
}
