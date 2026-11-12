package newbank.test;

import newbank.server.CustomerID;
import newbank.server.NewBank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class NewBankParsingTest {

    private NewBank bank;
    private CustomerID testCustomer;

    @BeforeEach
    void setUp() {
        bank = NewBank.getBank();
        testCustomer = new CustomerID("Bhagy");
    }

    @Test
    void testBlankAndNullInput() {
        assertEquals("FAIL: Empty command received.", bank.processRequest(testCustomer, null));
        assertEquals("FAIL: Blank input. Please enter a valid command.", bank.processRequest(testCustomer, "   "));
    }

    @Test
    void testBoundaryInputCeiling() {
        // Exact 1024-byte boundary
        String exactBoundary = "SHOWMYACCOUNTS" + " ".repeat(1024 - "SHOWMYACCOUNTS".length());
        assertNotEquals("FAIL: Command exceeds maximum allowed length of 1024 bytes.", 
                bank.processRequest(testCustomer, exactBoundary));

        // 1025-byte overflow rejection
        String overlongInput = "A".repeat(1025);
        assertEquals("FAIL: Command exceeds maximum allowed length of 1024 bytes.", 
                bank.processRequest(testCustomer, overlongInput));
    }

    @Test
    void testStrictUppercaseEnforcement() {
        assertTrue(bank.processRequest(testCustomer, "showmyaccounts").contains("FAIL: Commands must be in uppercase."));
        assertTrue(bank.processRequest(testCustomer, "newaccount Main").contains("FAIL: Commands must be in uppercase."));
    }

    @Test
    void testArgumentCountValidation() {
        assertEquals("FAIL: SHOWMYACCOUNTS does not accept arguments.", 
                bank.processRequest(testCustomer, "SHOWMYACCOUNTS extraArg"));
        assertEquals("FAIL: Incorrect syntax. Expected: NEWACCOUNT <Name>", 
                bank.processRequest(testCustomer, "NEWACCOUNT"));
        assertEquals("FAIL: Incorrect syntax. Expected: NEWACCOUNT <Name>", 
                bank.processRequest(testCustomer, "NEWACCOUNT Acc1 Acc2"));
    }

    @Test
    void testAccountNameFormat() {
        assertTrue(bank.processRequest(testCustomer, "NEWACCOUNT Valid_Name1").startsWith("SUCCESS"));
        assertEquals("FAIL: Invalid account name. Name must be 1-30 ASCII letters, numbers, or underscores.",
                bank.processRequest(testCustomer, "NEWACCOUNT Invalid!Name"));
        assertEquals("FAIL: Invalid account name. Name must be 1-30 ASCII letters, numbers, or underscores.",
                bank.processRequest(testCustomer, "NEWACCOUNT " + "A".repeat(31)));
    }
}
