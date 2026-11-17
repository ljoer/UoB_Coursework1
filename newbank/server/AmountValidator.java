package newbank.server;

import java.math.BigDecimal;
import java.util.regex.Pattern;

/**
 * Shared amount validation for R04 MOVE and R05 PAY.
 */
public final class AmountValidator {

	private static final BigDecimal MAX_AMOUNT = new BigDecimal("1000000.00");
	private static final Pattern AMOUNT_PATTERN = Pattern.compile("[0-9]+(?:\\.[0-9]{1,2})?");

	private AmountValidator() {
	}

	/**
	 * Parses a positive amount up to and including 1,000,000.00.
	 * Accepts ASCII digits with an optional decimal point and one or two
	 * fractional digits. Leading zeros are allowed. Signs, whitespace,
	 * separators, scientific notation and extra decimal places are rejected.
	 *
	 * @param input the amount token from a MOVE or PAY command
	 * @return the exact amount with a scale of two, without rounding
	 * @throws IllegalArgumentException if input is null, malformed or out of range
	 */
	public static BigDecimal parseAmount(String input) {
		if (input == null || !AMOUNT_PATTERN.matcher(input).matches()) {
			throw new IllegalArgumentException(
					"Amount must contain digits with at most two decimal places.");
		}

		BigDecimal amount = new BigDecimal(input);
		if (amount.signum() <= 0 || amount.compareTo(MAX_AMOUNT) > 0) {
			throw new IllegalArgumentException("Amount must be greater than 0 and at most 1000000.00.");
		}

		return amount.setScale(2);
	}
}
