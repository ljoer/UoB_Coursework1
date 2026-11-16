package newbank.test;

import newbank.server.CustomerID;
import newbank.server.NewBank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class NewAccountTest {

    private NewBank bank;
    private CustomerID bhagy;

    @BeforeEach
    void setUp() {
        bank = NewBank.getBank();
        bhagy = new CustomerID("Bhagy");
    }

    @Test
    void createsAccountWithZeroBalance() {
        assertEquals("SUCCESS: Account R03_Savings created.",
                bank.processRequest(bhagy, "NEWACCOUNT R03_Savings"));
        // Passes whether the balance is shown as 0.0 or as 0.00.
        assertTrue(bank.processRequest(bhagy, "SHOWMYACCOUNTS").contains("R03_Savings: 0.0"));
    }

    @Test
    void rejectsDuplicateNameForSameCustomer() {
        assertTrue(bank.processRequest(bhagy, "NEWACCOUNT R03_Duplicate").startsWith("SUCCESS"));
        assertEquals("FAIL: Account R03_Duplicate already exists.",
                bank.processRequest(bhagy, "NEWACCOUNT R03_Duplicate"));

        String accounts = bank.processRequest(bhagy, "SHOWMYACCOUNTS");
        assertEquals(accounts.indexOf("R03_Duplicate"), accounts.lastIndexOf("R03_Duplicate"),
                "The duplicate account must not be added");
    }

    @Test
    void allowsSameNameForDifferentCustomer() {
        CustomerID christina = new CustomerID("Christina");
        CustomerID john = new CustomerID("John");
        assertEquals("FAIL: Account Savings already exists.",
                bank.processRequest(christina, "NEWACCOUNT Savings"));
        assertEquals("SUCCESS: Account Savings created.",
                bank.processRequest(john, "NEWACCOUNT Savings"));
    }

    @Test
    void accountNamesAreCaseSensitive() {
        assertEquals("FAIL: Account Main already exists.",
                bank.processRequest(bhagy, "NEWACCOUNT Main"));
        assertEquals("SUCCESS: Account main created.",
                bank.processRequest(bhagy, "NEWACCOUNT main"));
    }

    @Test
    void newAccountIsOnlyShownToItsOwner() {
        assertTrue(bank.processRequest(bhagy, "NEWACCOUNT R03_Private").startsWith("SUCCESS"));
        assertTrue(bank.processRequest(bhagy, "SHOWMYACCOUNTS").contains("R03_Private"));
        assertFalse(bank.processRequest(new CustomerID("Christina"), "SHOWMYACCOUNTS").contains("R03_Private"));
    }
}
