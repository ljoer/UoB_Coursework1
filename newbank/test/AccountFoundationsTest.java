package newbank.test;

import java.math.BigDecimal;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import newbank.server.Account;
import newbank.server.AmountValidator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

public class AccountFoundationsTest {

	@ParameterizedTest
	@CsvSource({
		"0, 0.00", "0.1, 0.10", "12.34, 12.34", "1.2300, 1.23",
		"1E+3, 1000.00", "1000000.01, 1000000.01",
		"100000000000000000000.00, 100000000000000000000.00"
	})
	void storesExactBalancesAndDisplaysTwoDecimalPlaces(String input, String expected) {
		Account account = new Account("Main", new BigDecimal(input));

		assertEquals(new BigDecimal(expected), account.getBalance());
		assertEquals("Main: " + expected + "\n", account.toString());
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = {"-0.01", "-1.00", "0.001", "1.234"})
	void rejectsInvalidOpeningBalances(String input) {
		BigDecimal balance = input == null ? null : new BigDecimal(input);

		assertThrows(IllegalArgumentException.class, () -> new Account("Main", balance));
	}

	@Test
	void retainsLegacyConstructorAndRoundingForExistingCallers() {
		assertEquals(new BigDecimal("0.10"), new Account("Main", 0.1).getBalance());
		assertEquals("Main: 20.15\n", new Account("Main", 20.1485).toString());
	}

	@ParameterizedTest
	@ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, -1.0, -0.001})
	void rejectsInvalidLegacyOpeningBalances(double balance) {
		assertThrows(IllegalArgumentException.class, () -> new Account("Main", balance));
	}

	@Test
	void depositsUseExactArithmeticAndUpdateDisplayedBalance() {
		Account account = new Account("Main", BigDecimal.ZERO);
		account.deposit(AmountValidator.parseAmount("0.10"));
		account.deposit(AmountValidator.parseAmount("0.20"));

		assertEquals(new BigDecimal("0.30"), account.getBalance());
		assertEquals("Main: 0.30\n", account.toString());
	}

	@Test
	void withdrawalsUseExactArithmeticAndCanEmptyAccount() {
		Account account = new Account("Main", new BigDecimal("0.30"));

		assertTrue(account.withdraw(new BigDecimal("0.10")));
		assertEquals(new BigDecimal("0.20"), account.getBalance());
		assertTrue(account.withdraw(new BigDecimal("0.20")));
		assertEquals(new BigDecimal("0.00"), account.getBalance());
	}

	@Test
	void insufficientFundsLeaveBalanceUnchanged() {
		Account account = new Account("Main", new BigDecimal("10.00"));

		assertFalse(account.withdraw(new BigDecimal("10.01")));
		assertEquals(new BigDecimal("10.00"), account.getBalance());
	}

	@Test
	void zeroBalanceCannotBeOverdrawn() {
		Account account = new Account("Main", BigDecimal.ZERO);

		assertFalse(account.withdraw(new BigDecimal("0.01")));
		assertEquals(new BigDecimal("0.00"), account.getBalance());
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = {"0", "0.00", "-0.01", "-1", "0.001", "1.234"})
	void invalidDepositsLeaveBalanceUnchanged(String input) {
		Account account = new Account("Main", new BigDecimal("10.00"));
		BigDecimal amount = input == null ? null : new BigDecimal(input);

		assertThrows(IllegalArgumentException.class, () -> account.deposit(amount));
		assertEquals(new BigDecimal("10.00"), account.getBalance());
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = {"0", "0.00", "-0.01", "-1", "0.001", "1.234"})
	void invalidWithdrawalsLeaveBalanceUnchanged(String input) {
		Account account = new Account("Main", new BigDecimal("10.00"));
		BigDecimal amount = input == null ? null : new BigDecimal(input);

		assertThrows(IllegalArgumentException.class, () -> account.withdraw(amount));
		assertEquals(new BigDecimal("10.00"), account.getBalance());
	}

	@Test
	void balancesCanExceedTheIndividualTransferLimit() {
		Account account = new Account("Main", new BigDecimal("1000000.00"));

		account.deposit(AmountValidator.parseAmount("0.01"));

		assertEquals(new BigDecimal("1000000.01"), account.getBalance());
	}

	@Test
	void normalizesExactCentAmountsWithoutRounding() {
		Account account = new Account("Main", BigDecimal.ZERO);

		account.deposit(new BigDecimal("1.2000"));
		assertEquals(new BigDecimal("1.20"), account.getBalance());
		assertTrue(account.withdraw(new BigDecimal("0.100")));
		assertEquals(new BigDecimal("1.10"), account.getBalance());
	}

	@Test
	void returnedBalanceIsAnImmutableSnapshot() {
		Account account = new Account("Main", new BigDecimal("10.00"));
		BigDecimal before = account.getBalance();

		account.deposit(new BigDecimal("1.00"));

		assertEquals(new BigDecimal("10.00"), before);
		assertEquals(new BigDecimal("11.00"), account.getBalance());
	}

	@Test
	void concurrentWithdrawalsCannotOverdrawAccount() throws Exception {
		Account account = new Account("Main", new BigDecimal("10.00"));
		ExecutorService executor = Executors.newFixedThreadPool(2);
		CountDownLatch start = new CountDownLatch(1);
		try {
			Future<Boolean> first = executor.submit(() -> {
				assertTrue(start.await(5, TimeUnit.SECONDS));
				return account.withdraw(new BigDecimal("10.00"));
			});
			Future<Boolean> second = executor.submit(() -> {
				assertTrue(start.await(5, TimeUnit.SECONDS));
				return account.withdraw(new BigDecimal("10.00"));
			});
			start.countDown();
			boolean firstSucceeded = first.get(5, TimeUnit.SECONDS);
			boolean secondSucceeded = second.get(5, TimeUnit.SECONDS);

			assertNotEquals(firstSucceeded, secondSucceeded);
			assertEquals(new BigDecimal("0.00"), account.getBalance());
		} finally {
			executor.shutdownNow();
			assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));
		}
	}
}
