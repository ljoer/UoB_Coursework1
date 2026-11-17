package newbank.test;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.BeforeEach;

import newbank.server.*;

class AccountBalanceTest {

    private NewBank bank;
    private Customer testCustomer;
    private Customer multipleAccounts;
    private Customer noAccounts;
    private Customer roundingErrors;

    @BeforeEach
       void setUp() {
           bank = NewBank.getBank();
           testCustomer = new Customer();
           multipleAccounts = new Customer();
           noAccounts = new Customer();
           roundingErrors = new Customer();
           bank.addNewCustomer("testCustomer", testCustomer);
           bank.addNewCustomer("multipleAccounts", multipleAccounts);
           bank.addNewCustomer("noAccounts", noAccounts);
           bank.addNewCustomer("roundingErrors", roundingErrors);
    }

    @Test
    void customerOnlySeesOwnAccounts() {
        testCustomer.addAccount(new Account("Acc1", 1.00));
        testCustomer.addAccount(new Account("Acc2", 2.00));
        testCustomer.addAccount(new Account("Acc3", 3.00));

        String result = bank.processRequest(new CustomerID("testCustomer"), "SHOWMYACCOUNTS");
        // Own accounts ARE present:
        assertTrue(result.contains("Acc1: 1.00"));
        assertTrue(result.contains("Acc2: 2.00"));
        assertTrue(result.contains("Acc3: 3.00"));

        //Christina's account is NOT present:
        assertFalse(result.contains("savings"));
        assertFalse(result.contains("1500.00"));
    }


    @Test
    void multipleAccounts_returnsAllBalances() {
        multipleAccounts.addAccount(new Account("Acc1", 100.00));
        multipleAccounts.addAccount(new Account("Acc2", 200.00));
        multipleAccounts.addAccount(new Account("Acc3", 300.00));
        String result = bank.processRequest(new CustomerID("multipleAccounts"), "SHOWMYACCOUNTS");
        assertEquals("Acc1: 100.00\nAcc2: 200.00\nAcc3: 300.00\n", result);
    }

    @Test
    void noAccounts_returnsEmptyMessage() {
       String result = bank.processRequest(new CustomerID("noAccounts"), "SHOWMYACCOUNTS");
       assertEquals("No Account Exists", result);
    }

    @Test
    void rounding_balancesTruncatedToPence() {
        roundingErrors.addAccount(new Account("Acc1", 20));
        roundingErrors.addAccount(new Account("Acc2", 20.104));
        roundingErrors.addAccount(new Account("Acc3", 20.184));
        roundingErrors.addAccount(new Account("Acc4", 20.150));
        String result = bank.processRequest(new CustomerID("roundingErrors"), "SHOWMYACCOUNTS");
        assertEquals("Acc1: 20.00\nAcc2: 20.10\nAcc3: 20.18\nAcc4: 20.15\n", result);
    }

}
