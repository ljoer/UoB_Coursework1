package newbank.server;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** An immutable entry for one account's side of a completed transfer. */
public record Transaction(UUID id, Instant timestamp, Type type,
                          BigDecimal amount, String otherParty) {

    public enum Type {
        MOVE_OUT, MOVE_IN, PAY_OUT, PAY_IN
    }

    public Transaction {
        Objects.requireNonNull(id, "Transaction ID is required.");
        Objects.requireNonNull(timestamp, "Transaction time is required.");
        Objects.requireNonNull(type, "Transaction type is required.");
        Objects.requireNonNull(amount, "Transaction amount is required.");
        Objects.requireNonNull(otherParty, "Other party is required.");
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("Transaction amount must be positive.");
        }
        try {
            amount = amount.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException("Transaction amount must be an exact number of cents.", e);
        }
        if (otherParty.isBlank() || otherParty.indexOf('|') >= 0
                || otherParty.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Other party must be a non-blank, single-line value without '|'.");
        }
    }

    @Override
    public String toString() {
        return id + " | " + timestamp + " | " + type + " | "
                + amount.toPlainString() + " | " + otherParty;
    }
}
