package newbank.test;

import java.math.BigDecimal;
import newbank.server.Account;
import newbank.server.Customer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class CustomerAccountLookupTest {

	@Test
	void missingOrNullAccountNamesReturnNull() {
		Customer customer = new Customer();

		assertNull(customer.getAccount("Main"));
		assertNull(customer.getAccount(null));
		assertFalse(customer.hasAccount(null));
	}

	@Test
	void lookupReturnsTheStoredAccountRatherThanACopy() {
		Customer customer = new Customer();
		Account main = new Account("Main", new BigDecimal("10.00"));
		Account savings = new Account("Savings", new BigDecimal("20.00"));
		customer.addAccount(main);
		customer.addAccount(savings);

		assertSame(savings, customer.getAccount("Savings"));
		assertSame(main, customer.getAccount("Main"));
		assertNull(customer.getAccount("Checking"));
	}

	@Test
	void lookupIsCaseSensitiveAndDoesNotTrimNames() {
		Customer customer = new Customer();
		Account upper = new Account("Main", BigDecimal.ZERO);
		Account lower = new Account("main", BigDecimal.ZERO);
		customer.addAccount(upper);
		customer.addAccount(lower);

		assertSame(upper, customer.getAccount("Main"));
		assertSame(lower, customer.getAccount("main"));
		assertNull(customer.getAccount("MAIN"));
		assertNull(customer.getAccount(" Main "));
	}

	@Test
	void lookupOnlySearchesThisCustomersAccounts() {
		Customer owner = new Customer();
		Customer other = new Customer();
		Account ownersMain = new Account("Main", new BigDecimal("10.00"));
		Account othersMain = new Account("Main", new BigDecimal("20.00"));
		owner.addAccount(ownersMain);
		other.addAccount(othersMain);

		assertSame(ownersMain, owner.getAccount("Main"));
		assertSame(othersMain, other.getAccount("Main"));
		assertNotSame(owner.getAccount("Main"), other.getAccount("Main"));
	}

	@Test
	void balanceOperationsThroughLookupUpdateAccountListings() {
		Customer customer = new Customer();
		customer.addAccount(new Account("Main", new BigDecimal("10.00")));
		customer.addAccount(new Account("Savings", BigDecimal.ZERO));

		assertTrue(customer.getAccount("Main").withdraw(new BigDecimal("0.10")));
		customer.getAccount("Savings").deposit(new BigDecimal("0.10"));

		assertEquals("Main: 9.90\nSavings: 0.10\n", customer.accountsToString());
		assertEquals(2, customer.totalAccounts());
	}
}
