package newbank.test;

import newbank.server.Account;
import newbank.server.Customer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class CustomerTest {

    private Customer customer;

    @BeforeEach
    void setUp() {
        customer = new Customer();
    }

    @Test
    void newCustomerHasNoAccounts() {
        assertFalse(customer.hasAccount("Savings"));
    }

    @Test
    void findsAccountAfterItIsAdded() {
        customer.addAccount(new Account("Savings", 0.0));
        assertTrue(customer.hasAccount("Savings"));
    }

    @Test
    void accountNamesAreCaseSensitive() {
        customer.addAccount(new Account("Savings", 0.0));
        assertFalse(customer.hasAccount("savings"));
    }

    @Test
    void doesNotFindAccountWithDifferentName() {
        customer.addAccount(new Account("Main", 0.0));
        customer.addAccount(new Account("Savings", 0.0));
        assertFalse(customer.hasAccount("Checking"));
    }

    @Test
    void accountNamesAreCheckedPerCustomer() {
        Customer otherCustomer = new Customer();
        customer.addAccount(new Account("Savings", 0.0));
        assertFalse(otherCustomer.hasAccount("Savings"));
    }
}
