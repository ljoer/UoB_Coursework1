package newbank.test;

import java.math.BigDecimal;
import newbank.server.AmountValidator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class AmountValidatorTest {

	@ParameterizedTest
	@CsvSource({
		"100, 100.00",
		"12.3, 12.30",
		"12.34, 12.34",
		"0001.20, 1.20",
		"0.01, 0.01",
		"0.02, 0.02",
		"999999.99, 999999.99",
		"1000000, 1000000.00",
		"1000000.0, 1000000.00",
		"1000000.00, 1000000.00"
	})
	void acceptsValidAmountsAndInclusiveBoundaries(String input, String expected) {
		assertEquals(new BigDecimal(expected), AmountValidator.parseAmount(input));
	}

	@ParameterizedTest
	@NullAndEmptySource
	@ValueSource(strings = {
		" ", " 1.00", "1.00 ", "1 0", "1\t0", "1.00\n", "1.00\r\n",
		"abc", "NaN", "Infinity", "-Infinity", "1e2", "1E+2", "0x10",
		"-1.00", "-0.01", "+1.00", "1,000.00", "1,50", "$1.00",
		".50", "1.", ".", "1.2.3", "1.234", "1.000", "0.001", "1000000.001",
		"\u0661.00", "\uFF11.00"
	})
	void rejectsMalformedAmountsWithoutRounding(String input) {
		assertThrows(IllegalArgumentException.class, () -> AmountValidator.parseAmount(input));
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"0", "0.0", "0.00", "000.00", "1000000.01", "1000001",
		"99999999999999999999999999999.99"
	})
	void rejectsZeroAndAmountsAboveMaximum(String input) {
		assertThrows(IllegalArgumentException.class, () -> AmountValidator.parseAmount(input));
	}

	@Test
	void preservesExactDecimalValuesForCalculations() {
		BigDecimal total = AmountValidator.parseAmount("0.10")
				.add(AmountValidator.parseAmount("0.20"));

		assertEquals(new BigDecimal("0.30"), total);
	}
}
