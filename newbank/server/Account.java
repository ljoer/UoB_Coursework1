package newbank.server;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Stores balances and performs individual balance operations in exact cents.
 * Callers must coordinate both account updates when implementing a transfer.
 */
public class Account {

	private final String accountName;
	private BigDecimal balance;
	private final List<Transaction> history = new ArrayList<>();

	/**
	 * Keeps existing seed data and callers compatible. New monetary code should
	 * use the BigDecimal constructor. Legacy values are rounded to cents once.
	 */
	public Account(String accountName, double openingBalance) {
		this(accountName, legacyBalance(openingBalance));
	}

	/**
	 * Creates an account with a non-negative, exact balance in cents.
	 * @throws IllegalArgumentException for null, negative or fractional-cent balances
	 */
	public Account(String accountName, BigDecimal openingBalance) {
		BigDecimal initialBalance = toCents(openingBalance);
		if (initialBalance.signum() < 0) {
			throw new IllegalArgumentException("Opening balance must not be negative.");
		}
		this.accountName = accountName;
		this.balance = initialBalance;
	}

	@Override
	public synchronized String toString() {
		return accountName + ": " + balance.toPlainString() + "\n";
	}

	public String getAccountName() {
		return accountName;
	}

	/** Returns an immutable balance value with two decimal places. */
	public synchronized BigDecimal getBalance() {
		return balance;
	}

	/** Returns a read-only snapshot, oldest entry first. */
	public synchronized List<Transaction> getHistory() {
		return List.copyOf(history);
	}

	// Only the transfer coordinator records completed operations. Deposits,
	// withdrawals and rollback steps must not create their own history entries.
	synchronized void addTransaction(Transaction transaction) {
		history.add(Objects.requireNonNull(transaction));
	}

	/**
	 * Withdraws a positive amount in exact cents.
	 * @return false for insufficient funds, leaving the balance unchanged
	 * @throws IllegalArgumentException for null, non-positive or fractional-cent amounts
	 */
	public synchronized boolean withdraw(BigDecimal amount) {
		BigDecimal withdrawal = positiveAmount(amount);
		if (balance.compareTo(withdrawal) < 0) {
			return false;
		}
		balance = balance.subtract(withdrawal);
		return true;
	}

	/**
	 * Deposits a positive amount in exact cents.
	 * @throws IllegalArgumentException for null, non-positive or fractional-cent amounts
	 */
	public synchronized void deposit(BigDecimal amount) {
		balance = balance.add(positiveAmount(amount));
	}

	private static BigDecimal positiveAmount(BigDecimal amount) {
		if (amount == null || amount.signum() <= 0) {
			throw new IllegalArgumentException("Amount must be greater than zero.");
		}
		return toCents(amount);
	}

	private static BigDecimal toCents(BigDecimal amount) {
		if (amount == null) {
			throw new IllegalArgumentException("Balance or amount must not be null.");
		}
		try {
			return amount.setScale(2, RoundingMode.UNNECESSARY);
		} catch (ArithmeticException e) {
			throw new IllegalArgumentException("Balance or amount must be an exact number of cents.", e);
		}
	}

	private static BigDecimal legacyBalance(double openingBalance) {
		if (!Double.isFinite(openingBalance) || openingBalance < 0) {
			throw new IllegalArgumentException("Opening balance must be finite and non-negative.");
		}
		return BigDecimal.valueOf(openingBalance).setScale(2, RoundingMode.HALF_UP);
	}
}
