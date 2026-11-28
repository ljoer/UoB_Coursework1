package newbank.test;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.BeforeEach;
import newbank.server.*;


class AccountBalanceTest {

    private NewBank bank;
    private Customer noAccounts;
    private CustomerID bhagy;
    private CustomerID christina;

    @BeforeEach
       void setUp() {
           bank = NewBank.getBank();
           bhagy = new CustomerID("Bhagy");
           christina = new CustomerID("Christina");
           noAccounts = new Customer();
           bank.addNewCustomer("noAccounts", noAccounts);

    }

    @Test
    void rejectsNonExistantRecipient() {
        assertEquals("FAIL: notCustomer does not have a registered bank account",
            bank.processRequest(bhagy, "PAY notCustomer 50 Savings"));
    }

    @Test
    void rejectsNonExistantAccount() {
        assertEquals("FAIL: No account exists",  bank.processRequest(bhagy, "PAY noAccounts 50 Savings"));
    }

    @Test
    void rejectsInsufficentFunds() {
        assertEquals("FAIL: Insufficient Funds.",  bank.processRequest(bhagy, "PAY Christina 50 Savings"));
    }

    @Test
    void rejectsInvalidAmount() {
        assertEquals("FAIL: Invalid amount.",  bank.processRequest(bhagy, "PAY Christina -90 Savings"));
        assertEquals("FAIL: Invalid amount.",  bank.processRequest(bhagy, "PAY Christina abc Savings"));
    }



}
