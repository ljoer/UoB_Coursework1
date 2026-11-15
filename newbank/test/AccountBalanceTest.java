package newbank.test;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.BeforeEach;

import newbank.server.*;

class AccountBalanceTest {

    private NewBank bank;

    @BeforeEach
       void setUp() {
           bank = NewBank.getBank();
    }

    @Test
    void customerOnlySeesOwnAccounts() {
        String result = bank.processRequest(new CustomerID("testCustomer"), "SHOWMYACCOUNTS");
        // Own accounts ARE present:
        assertTrue(result.contains("Account1: 1.00"));
        assertTrue(result.contains("Account2: 2.00"));
        assertTrue(result.contains("Account3: 3.00"));

        //Christina's account is NOT present:
        assertFalse(result.contains("savings"));
        assertFalse(result.contains("1500.00"));
    }


    @Test
    void multipleAccounts_returnsAllBalances() {
        String result = bank.processRequest(new CustomerID("customerWithMultipleAccounts"), "SHOWMYACCOUNTS");
        assertEquals("Account1: 100.00\nAccount2: 200.00\nAccount3: 300.00\n", result);
    }

    @Test
    void noAccounts_returnsEmptyMessage() {
       String result = bank.processRequest(new CustomerID("customerWithNoAccount"), "SHOWMYACCOUNTS");
       assertEquals("No Account Exists", result);
    }

    @Test
    void rounding_balancesTruncatedToPence() {
        String result = bank.processRequest(new CustomerID("customerWithUnexpectedDecimal"), "SHOWMYACCOUNTS");
        assertEquals("Account1: 20.00\nAccount2: 20.10\nAccount3: 20.18\nAccount4: 20.15\n", result);
    }

}
