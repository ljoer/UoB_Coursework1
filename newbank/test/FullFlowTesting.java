package newbank.test;

import newbank.server.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;


public class FullFlowTesting {

    private NewBank bank;
    private CustomerID fullFlowCustomerID1;
    private CustomerID fullFlowCustomerID2;
    private Customer fullFlowCustomer1;
    private Customer fullFlowCustomer2;

    public FullFlowTesting(){

        bank = NewBank.getBank();
        fullFlowCustomer1 = new Customer();
        fullFlowCustomer2 = new Customer();
        fullFlowCustomerID1 = new CustomerID("fullFlowCustomer1");
        fullFlowCustomerID2 = new CustomerID("fullFlowCustomer2");
   
        fullFlowCustomer1.addAccount(new Account("TestAccount1", 1000.00));
        fullFlowCustomer1.addAccount(new Account("TestAccountMax1", 1000000.00));
        fullFlowCustomer2.addAccount(new Account("TestAccount2", 1000.00));
        fullFlowCustomer2.addAccount(new Account("TestAccountMax2", 1000000.00));

        bank.addNewCustomer(fullFlowCustomerID1.getKey(), "Password1", fullFlowCustomer1);
        bank.addNewCustomer(fullFlowCustomerID2.getKey(), "Password2", fullFlowCustomer2);

    }
    // Test Login
    @Test
    public void TestLogin(){
        String invalidUsername1 = "misspeltUsername1";
        String invalidUsername2 = "misspeltUsername2";
        String lowerCaseUsername1 = "fullflowcustomer1";
        String upperCaseUsername1 = "FULLFLOWCUSTOMER1";
        String lowerCaseUsername2 = "fullflowcustomer2";
        String upperCaseUsername2 = "FULLFLOWCUSTOMER2";
        String incorrectPassword1 = "password11";
        String incorrectPassword2 = "password22";

        // Misspelt Username
        assertNull(bank.checkLogInDetails(invalidUsername1, "Password1"));
        assertNull(bank.checkLogInDetails(invalidUsername2, "Password2"));

        // Misspelt Password
        assertNull(bank.checkLogInDetails("fullFlowCustomer1", incorrectPassword1));
        assertNull(bank.checkLogInDetails("fullFlowCustomer1", incorrectPassword2));

        // Case-sensitive Username
        assertNull(bank.checkLogInDetails(lowerCaseUsername1, "Password1"));
        assertNull(bank.checkLogInDetails(upperCaseUsername1, "Password1"));
        assertNull(bank.checkLogInDetails(lowerCaseUsername2, "Password2"));
        assertNull(bank.checkLogInDetails(upperCaseUsername2, "Password2"));


        // Successful Login
        assertNotNull(bank.checkLogInDetails("fullFlowCustomer1", "Password1"));
    }

    // Test SHOWMYACCOUNTS
    @Test
    public void TestShowMyAccounts(){

        // Case-sensitive Command
        String caseSensitiveSHOWMYACCOUNTS1 = bank.processRequest(fullFlowCustomerID1, "showmyaccounts");
        assertEquals(caseSensitiveSHOWMYACCOUNTS1,"FAIL: Commands must be in uppercase.");
        String caseSensitiveSHOWMYACCOUNTS2 = bank.processRequest(fullFlowCustomerID2, "showmyaccounts");
        assertEquals(caseSensitiveSHOWMYACCOUNTS2,"FAIL: Commands must be in uppercase.");

        // Missplet Command 
        String misspletSHOWMYACCOUNTS1 = bank.processRequest(fullFlowCustomerID1, "SHOWMYACCOUNT");
        assertEquals(misspletSHOWMYACCOUNTS1,"FAIL: UNKNOWN_COMMAND 'SHOWMYACCOUNT'. Type HELP to see available commands.");
        String misspletSHOWMYACCOUNTS2 = bank.processRequest(fullFlowCustomerID2, "SHOWMYACCOUNT");
        assertEquals(misspletSHOWMYACCOUNTS2,"FAIL: UNKNOWN_COMMAND 'SHOWMYACCOUNT'. Type HELP to see available commands.");


        // Successful Command
        String correctSHOWMYACCOUNTSC1 = bank.processRequest(fullFlowCustomerID1, "SHOWMYACCOUNTS");
        assertEquals(correctSHOWMYACCOUNTSC1,"TestAccount1: 1000.00\nTestAccountMax1: 1000000.00\n");
        String correctSHOWMYACCOUNTSC2 = bank.processRequest(fullFlowCustomerID2, "SHOWMYACCOUNTS");
        assertEquals(correctSHOWMYACCOUNTSC2,"TestAccount2: 1000.00\nTestAccountMax2: 1000000.00\n");
    }

    // Test and Confirm no HISTORY
    @Test
    public void TestHistory(){
        // Case-sensitive Command
        String caseSensitiveHISTORYC1A1 = bank.processRequest(fullFlowCustomerID1, "history TestAccount1");
        assertEquals(caseSensitiveHISTORYC1A1,"FAIL: Commands must be in uppercase.");
        String caseSensitiveHISTORYC1A2 = bank.processRequest(fullFlowCustomerID1, "history TestAccountMax1");
        assertEquals(caseSensitiveHISTORYC1A2,"FAIL: Commands must be in uppercase.");
        String caseSensitiveHISTORYC2A1 = bank.processRequest(fullFlowCustomerID2, "history TestAccount2");
        assertEquals(caseSensitiveHISTORYC2A1,"FAIL: Commands must be in uppercase.");
        String caseSensitiveHISTORYC2A2 = bank.processRequest(fullFlowCustomerID2, "history TestAccountMax2");
        assertEquals(caseSensitiveHISTORYC2A2,"FAIL: Commands must be in uppercase.");

        // Incorrect Format Command 
        String formatHISTORYC1A1 = bank.processRequest(fullFlowCustomerID1, "HISTORY of TestAccount1 account");
        assertEquals(formatHISTORYC1A1,"FAIL: Incorrect syntax. Expected: HISTORY <Account>");
        String formatHISTORYC1A2 = bank.processRequest(fullFlowCustomerID1, "HISTORY of TestAccountMax1 account");
        assertEquals(formatHISTORYC1A2,"FAIL: Incorrect syntax. Expected: HISTORY <Account>");
        String formatHISTORYC2A1 = bank.processRequest(fullFlowCustomerID2, "HISTORY of TestAccount2 account");
        assertEquals(formatHISTORYC2A1,"FAIL: Incorrect syntax. Expected: HISTORY <Account>");
        String formatHISTORYC2A2 = bank.processRequest(fullFlowCustomerID2, "HISTORY of TestAccountMax2 account");
        assertEquals(formatHISTORYC2A2,"FAIL: Incorrect syntax. Expected: HISTORY <Account>");

        // Invalid Account Name
        String invalidAccountNameHISTORYC1A1 = bank.processRequest(fullFlowCustomerID1, "HISTORY ¬¬¬");
        assertEquals(invalidAccountNameHISTORYC1A1,"FAIL: Invalid account name. Name must be 1-30 ASCII letters, numbers, or underscores.");
        String invalidAccountNameHISTORYC1A2 = bank.processRequest(fullFlowCustomerID1, "HISTORY ¬¬¬");
        assertEquals(invalidAccountNameHISTORYC1A2,"FAIL: Invalid account name. Name must be 1-30 ASCII letters, numbers, or underscores.");
        String invalidAccountNameHISTORYC2A1 = bank.processRequest(fullFlowCustomerID2, "HISTORY ¬¬¬");
        assertEquals(invalidAccountNameHISTORYC2A1,"FAIL: Invalid account name. Name must be 1-30 ASCII letters, numbers, or underscores.");
        String invalidAccountNameHISTORYC2A2 = bank.processRequest(fullFlowCustomerID2, "HISTORY ¬¬¬");
        assertEquals(invalidAccountNameHISTORYC2A2,"FAIL: Invalid account name. Name must be 1-30 ASCII letters, numbers, or underscores.");
    
        // Misspelt Account Name
        String misspeltAccountHISTORYC1A1 = bank.processRequest(fullFlowCustomerID1, "HISTORY testAccount1");
        assertEquals(misspeltAccountHISTORYC1A1,"FAIL: Account not found.");
        String misspeltAccountHISTORYC1A2 = bank.processRequest(fullFlowCustomerID1, "HISTORY testAccountMax1");
        assertEquals(misspeltAccountHISTORYC1A2,"FAIL: Account not found.");
        String misspeltAccountHISTORYC2A1 = bank.processRequest(fullFlowCustomerID2, "HISTORY testAccount2");
        assertEquals(misspeltAccountHISTORYC2A1,"FAIL: Account not found.");
        String misspeltAccountHISTORYC2A2 = bank.processRequest(fullFlowCustomerID2, "HISTORY testAccountMax2");
        assertEquals(misspeltAccountHISTORYC2A2,"FAIL: Account not found.");

        // No History 
        String noHISTORYC1A1 = bank.processRequest(fullFlowCustomerID1, "HISTORY TestAccount1");
        assertEquals(noHISTORYC1A1,"No transactions for account TestAccount1.");
        String noHISTORYC1A2 = bank.processRequest(fullFlowCustomerID1, "HISTORY TestAccountMax1");
        assertEquals(noHISTORYC1A2,"No transactions for account TestAccountMax1.");
        String noHISTORYC2A1 = bank.processRequest(fullFlowCustomerID2, "HISTORY TestAccount2");
        assertEquals(noHISTORYC2A1,"No transactions for account TestAccount2.");
        String noHISTORYC2A2 = bank.processRequest(fullFlowCustomerID2, "HISTORY TestAccountMax2");
        assertEquals(noHISTORYC2A2,"No transactions for account TestAccountMax2.");

    }

    // Test NEWACCOUNT Command
    @Test
    public void TestNewAccount(){
        // Case-sensitive Command
        String caseSensitiveNEWACCOUNTC1 = bank.processRequest(fullFlowCustomerID1, "newaccount TestAccountNew1");
        assertEquals(caseSensitiveNEWACCOUNTC1,"FAIL: Commands must be in uppercase.");
        String caseSensitiveNEWACCOUNTC2 = bank.processRequest(fullFlowCustomerID2, "newaccount TestAccountNew2");
        assertEquals(caseSensitiveNEWACCOUNTC2,"FAIL: Commands must be in uppercase.");

        // Incorrect Format Command 
        String formatNEWACCOUNTC1 = bank.processRequest(fullFlowCustomerID1, "NEWACCOUNT new TestAccountNew1 account");
        assertEquals(formatNEWACCOUNTC1,"FAIL: Incorrect syntax. Expected: NEWACCOUNT <Name>");
        String formatNEWACCOUNTC2 = bank.processRequest(fullFlowCustomerID2, "NEWACCOUNT new TestAccountNew2 account");
        assertEquals(formatNEWACCOUNTC2,"FAIL: Incorrect syntax. Expected: NEWACCOUNT <Name>");
       
        // Invalid Account Name
        String invalidAccountNameNEWACCOUNTC1 = bank.processRequest(fullFlowCustomerID1, "NEWACCOUNT ¬¬¬1");
        assertEquals(invalidAccountNameNEWACCOUNTC1,"FAIL: Invalid account name. Name must be 1-30 ASCII letters, numbers, or underscores.");
        String invalidAccountNameNEWACCOUNTC2 = bank.processRequest(fullFlowCustomerID2, "NEWACCOUNT ¬¬¬2");
        assertEquals(invalidAccountNameNEWACCOUNTC2,"FAIL: Invalid account name. Name must be 1-30 ASCII letters, numbers, or underscores.");
        
        // Account Already Exists
        String accountAlreadyExistsNEWACCOUNTC1A1 = bank.processRequest(fullFlowCustomerID1, "NEWACCOUNT TestAccount1");
        assertEquals(accountAlreadyExistsNEWACCOUNTC1A1,"FAIL: Account TestAccount1 already exists.");
        String accountAlreadyExistsNEWACCOUNTC1A2 = bank.processRequest(fullFlowCustomerID1, "NEWACCOUNT TestAccountMax1");
        assertEquals(accountAlreadyExistsNEWACCOUNTC1A2,"FAIL: Account TestAccountMax1 already exists.");
        String accountAlreadyExistsNEWACCOUNTC2A1 = bank.processRequest(fullFlowCustomerID2, "NEWACCOUNT TestAccount2");
        assertEquals(accountAlreadyExistsNEWACCOUNTC2A1,"FAIL: Account TestAccount2 already exists.");
        String accountAlreadyExistsNEWACCOUNTC2A2 = bank.processRequest(fullFlowCustomerID2, "NEWACCOUNT TestAccountMax2");
        assertEquals(accountAlreadyExistsNEWACCOUNTC2A2,"FAIL: Account TestAccountMax2 already exists.");
    
        // NEWACCOUNT Success
        String successNEWACCOUNTC1 = bank.processRequest(fullFlowCustomerID1, "NEWACCOUNT TestAccountNew1");
        assertEquals(successNEWACCOUNTC1,"SUCCESS: Account TestAccountNew1 created.");
        String successNEWACCOUNTC2 = bank.processRequest(fullFlowCustomerID2, "NEWACCOUNT TestAccountNew2");
        assertEquals(successNEWACCOUNTC2,"SUCCESS: Account TestAccountNew2 created.");

        // Confirm Successful New Account has been created
        String correctSHOWMYACCOUNTSC1 = bank.processRequest(fullFlowCustomerID1, "SHOWMYACCOUNTS");
        assertEquals(correctSHOWMYACCOUNTSC1,"TestAccount1: 1000.00\nTestAccountMax1: 1000000.00\nTestAccountNew1: 0.00\n");
        String correctSHOWMYACCOUNTSC2 = bank.processRequest(fullFlowCustomerID2, "SHOWMYACCOUNTS");
        assertEquals(correctSHOWMYACCOUNTSC2,"TestAccount2: 1000.00\nTestAccountMax2: 1000000.00\nTestAccountNew2: 0.00\n");
        
    }
}
