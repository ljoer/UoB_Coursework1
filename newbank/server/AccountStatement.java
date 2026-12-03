package newbank.server;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.List;

/** Formats a read-only statement from an account history already authorized by the caller. */
public final class AccountStatement {

    private AccountStatement() {
    }

    public static String format(String accountName, List<Transaction> history,
                                String fromText, String toText) {
        LocalDate from = parseDate(fromText);
        LocalDate to = parseDate(toText);
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("FromDate must not be after ToDate.");
        }
        Instant start = from.atStartOfDay(ZoneOffset.UTC).toInstant();
        // Exclusive next-day boundary includes every instant on ToDate, including nanoseconds.
        Instant end = to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        List<Transaction> entries = history.stream()
                .filter(entry -> !entry.timestamp().isBefore(start) && entry.timestamp().isBefore(end))
                .sorted(Comparator.comparing(Transaction::timestamp))
                .toList();

        StringBuilder response = new StringBuilder("Statement for account " + accountName
                + " from " + fromText + " to " + toText + " (UTC):\n");
        BigDecimal incoming = new BigDecimal("0.00");
        BigDecimal outgoing = new BigDecimal("0.00");
        if (entries.isEmpty()) {
            response.append("No transactions in this period.\n");
        } else {
            response.append("ID | Time (UTC) | Type | Amount | Other party\n");
            for (Transaction entry : entries) {
                response.append(entry).append('\n');
                switch (entry.type()) {
                    case MOVE_IN, PAY_IN -> incoming = incoming.add(entry.amount());
                    case MOVE_OUT, PAY_OUT -> outgoing = outgoing.add(entry.amount());
                }
            }
        }
        response.append("Total incoming: ").append(incoming.toPlainString()).append('\n');
        response.append("Total outgoing: ").append(outgoing.toPlainString()).append('\n');
        return response.toString();
    }

    private static LocalDate parseDate(String text) {
        if (text != null && text.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) {
            try {
                LocalDate date = LocalDate.parse(text, DateTimeFormatter.ISO_LOCAL_DATE);
                if (date.getYear() >= 1) {
                    return date;
                }
            } catch (DateTimeParseException e) {
                // Return the same useful error for malformed and impossible calendar dates.
            }
        }
        throw new IllegalArgumentException(
                "Dates must be valid calendar dates in YYYY-MM-DD format (years 0001-9999).");
    }
}
