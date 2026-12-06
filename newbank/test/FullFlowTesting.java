package newbank.test;

import newbank.server.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;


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
    // Test the whole process
    @Test
    public void FullFlowSystemTest(){
        String invalidUsername1 = "misspeltUsername1";
        String invalidUsername2 = "misspeltUsername2";
        String lowerCaseUsername1 = "fullflowcustomer1";
        String upperCaseUsername1 = "FULLFLOWCUSTOMER1";
        String lowerCaseUsername2 = "fullflowcustomer2";
        String upperCaseUsername2 = "FULLFLOWCUSTOMER2";
        String incorrectPassword1 = "password11";
        String incorrectPassword2 = "password22";

    // Test Login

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

    // Test SHOWMYACCOUNTS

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

    // Test and Confirm no HISTORY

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

    // Test the systems ability to create new accounts
    // Test NEWACCOUNT Command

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
        String correctSHOWMYACCOUNTSTest2C1 = bank.processRequest(fullFlowCustomerID1, "SHOWMYACCOUNTS");
        assertEquals(correctSHOWMYACCOUNTSTest2C1,"TestAccount1: 1000.00\nTestAccountMax1: 1000000.00\nTestAccountNew1: 0.00\n");
        String correctSHOWMYACCOUNTSTest2C2 = bank.processRequest(fullFlowCustomerID2, "SHOWMYACCOUNTS");
        assertEquals(correctSHOWMYACCOUNTSTest2C2,"TestAccount2: 1000.00\nTestAccountMax2: 1000000.00\nTestAccountNew2: 0.00\n");
    

    // Now we have a new account we can test the MOVE and PAY command

    // Test MOVE Command
   
        // Case-sensitive Command
        String caseSensitiveMOVEC1 = bank.processRequest(fullFlowCustomerID1, "move 100.00 TestAccount1 TestAccountNew1");
        assertEquals(caseSensitiveMOVEC1,"FAIL: Commands must be in uppercase.");
        String caseSensitiveMOVEC2 = bank.processRequest(fullFlowCustomerID2, "move 100.00 TestAccount2 TestAccountNew2");
        assertEquals(caseSensitiveMOVEC2,"FAIL: Commands must be in uppercase.");

        // Incorrect Format Command 
        String formatMOVEC1 = bank.processRequest(fullFlowCustomerID1, "MOVE 100.00 from TestAccount1 to TestAccountNew1");
        assertEquals(formatMOVEC1,"FAIL: Incorrect syntax. Expected: MOVE <Amount> <From> <To>");
        String formatMOVEC2 = bank.processRequest(fullFlowCustomerID2, "MOVE 100.00 from TestAccount1 to TestAccountNew1");
        assertEquals(formatMOVEC2,"FAIL: Incorrect syntax. Expected: MOVE <Amount> <From> <To>");

        // Misspelt From Account Name
        String misspletFromAccountNameMOVEC1 = bank.processRequest(fullFlowCustomerID1, "MOVE 100.00 TestAccount TestAccountNew1");
        assertEquals(misspletFromAccountNameMOVEC1,"FAIL: Cannot find customers accounts.");
        String misspletFromAccountNameMOVEC2 = bank.processRequest(fullFlowCustomerID2, "MOVE 100.00 TestAccount TestAccountNew2");
        assertEquals(misspletFromAccountNameMOVEC2,"FAIL: Cannot find customers accounts.");
    
        // Misspelt to Account Name
        String misspletToAccountNameMOVEC1 = bank.processRequest(fullFlowCustomerID1, "MOVE 100.00 TestAccount1 TestAccountNew");
        assertEquals(misspletToAccountNameMOVEC1,"FAIL: Cannot find customers accounts.");
        String misspletToAccountNameMOVEC2 = bank.processRequest(fullFlowCustomerID2, "MOVE 100.00 TestAccount2 TestAccountNew");
        assertEquals(misspletToAccountNameMOVEC2,"FAIL: Cannot find customers accounts.");

        // Invalid From Account Name
        String invalidFromAccountNameMOVEC1 = bank.processRequest(fullFlowCustomerID1, "MOVE 100.00 ¬¬¬1 TestAccountNew1");
        assertEquals(invalidFromAccountNameMOVEC1,"FAIL: Invalid from account name. Name must be 1-30 ASCII letters, numbers, or underscores.");
        String invalidFromAccountNameMOVEC2 = bank.processRequest(fullFlowCustomerID2, "MOVE 100.00 ¬¬¬2 TestAccountNew2");
        assertEquals(invalidFromAccountNameMOVEC2,"FAIL: Invalid from account name. Name must be 1-30 ASCII letters, numbers, or underscores.");
    
        // Invalid to Account Name
        String invalidToAccountNameMOVEC1 = bank.processRequest(fullFlowCustomerID1, "MOVE 100.00 TestAccount1 ¬¬¬1");
        assertEquals(invalidToAccountNameMOVEC1,"FAIL: Invalid to account name. Name must be 1-30 ASCII letters, numbers, or underscores.");
        String invalidToAccountNameMOVEC2 = bank.processRequest(fullFlowCustomerID2, "MOVE 100.00 TestAccount2 ¬¬¬2");
        assertEquals(invalidToAccountNameMOVEC2,"FAIL: Invalid to account name. Name must be 1-30 ASCII letters, numbers, or underscores.");

        // Maximum of 2 decimal places
        String twoDecimalPlacesMOVEC1 = bank.processRequest(fullFlowCustomerID1, "MOVE 100.000 TestAccount1 TestAccountNew1");
        assertEquals(twoDecimalPlacesMOVEC1,"FAIL: Amount must contain digits with at most two decimal places.");
        String twoDecimalPlacesMOVEC2 = bank.processRequest(fullFlowCustomerID2, "MOVE 100.000 TestAccount2 TestAccountNew2");
        assertEquals(twoDecimalPlacesMOVEC2,"FAIL: Amount must contain digits with at most two decimal places.");

        // Move Negative
        String negativeMOVEC1 = bank.processRequest(fullFlowCustomerID1, "MOVE -1.00 TestAccount1 TestAccountNew1");
        assertEquals(negativeMOVEC1,"FAIL: Amount must contain digits with at most two decimal places.");
        String negativeMOVEC2 = bank.processRequest(fullFlowCustomerID2, "MOVE -1.00 TestAccount2 TestAccountNew2");
        assertEquals(negativeMOVEC2,"FAIL: Amount must contain digits with at most two decimal places.");

        // Move 0
        String zeroMOVEC1 = bank.processRequest(fullFlowCustomerID1, "MOVE 0 TestAccount1 TestAccountNew1");
        assertEquals(zeroMOVEC1,"FAIL: Amount must be greater than 0 and at most 1000000.00.");
        String zeroMOVEC2 = bank.processRequest(fullFlowCustomerID2, "MOVE 0 TestAccount2 TestAccountNew2");
        assertEquals(zeroMOVEC2,"FAIL: Amount must be greater than 0 and at most 1000000.00.");

        // Move >1000000
        String overMaxMOVEC1 = bank.processRequest(fullFlowCustomerID1, "MOVE 1000001 TestAccount1 TestAccountNew1");
        assertEquals(overMaxMOVEC1,"FAIL: Amount must be greater than 0 and at most 1000000.00.");
        String overMaxMOVEC2 = bank.processRequest(fullFlowCustomerID2, "MOVE 1000001 TestAccount2 TestAccountNew2");
        assertEquals(overMaxMOVEC2,"FAIL: Amount must be greater than 0 and at most 1000000.00.");

        // Move more than is in the account
        String notEnoughInAccountMOVEC1 = bank.processRequest(fullFlowCustomerID1, "MOVE 2000 TestAccount1 TestAccountNew1");
        assertEquals(notEnoughInAccountMOVEC1,"FAIL: You cannot move more than is in your account.");
        String notEnoughInAccountMOVEC2 = bank.processRequest(fullFlowCustomerID2, "MOVE 2000 TestAccount2 TestAccountNew2");
        assertEquals(notEnoughInAccountMOVEC2,"FAIL: You cannot move more than is in your account.");

        // Move to the same account
        String sameAccountMOVEC1 = bank.processRequest(fullFlowCustomerID1, "MOVE 100.00 TestAccount1 TestAccount1");
        assertEquals(sameAccountMOVEC1,"FAIL: You cannot move money into the same account. Please try again and select different accounts.");
        String sameAccountMOVEC2 = bank.processRequest(fullFlowCustomerID2, "MOVE 100.00 TestAccount2 TestAccount2");
        assertEquals(sameAccountMOVEC2,"FAIL: You cannot move money into the same account. Please try again and select different accounts.");
    
        // After Move there will be more than 1000000.00 in the account
        String accountFullMOVEC1 = bank.processRequest(fullFlowCustomerID1, "MOVE 1.00 TestAccount1 TestAccountMax1");
        assertEquals(accountFullMOVEC1,"FAIL: Your account can not have more than 1,000,000.00 within it. Please try again and select less money to move.");
        String accountFullMOVEC2 = bank.processRequest(fullFlowCustomerID2, "MOVE 1.00 TestAccount2 TestAccountMax2");
        assertEquals(accountFullMOVEC2,"FAIL: Your account can not have more than 1,000,000.00 within it. Please try again and select less money to move.");

        // Successfull Move with and without decimal from TestAccount1/TestAccount2 to TestAccountNew1/TestAccountNew2
        String SuccessDecimalMOVEC1 = bank.processRequest(fullFlowCustomerID1, "MOVE 100.00 TestAccount1 TestAccountNew1");
        assertEquals(SuccessDecimalMOVEC1,"SUCCESS: 100.00 moved successfully from TestAccount1 to TestAccountNew1.");
        String SuccessNoDecimalMOVEC1 = bank.processRequest(fullFlowCustomerID1, "MOVE 100 TestAccount1 TestAccountNew1");
        assertEquals(SuccessNoDecimalMOVEC1,"SUCCESS: 100 moved successfully from TestAccount1 to TestAccountNew1.");
        String SuccessDecimalMOVEC2 = bank.processRequest(fullFlowCustomerID2, "MOVE 100.00 TestAccount2 TestAccountNew2");
        assertEquals(SuccessDecimalMOVEC2,"SUCCESS: 100.00 moved successfully from TestAccount2 to TestAccountNew2.");
        String SuccessNoDecimalMOVEC2 = bank.processRequest(fullFlowCustomerID2, "MOVE 100 TestAccount2 TestAccountNew2");
        assertEquals(SuccessNoDecimalMOVEC2,"SUCCESS: 100 moved successfully from TestAccount2 to TestAccountNew2.");

        // Successfull Move Back with and without decimal from TestAccountNew1/TestAccountNew2 to TestAccount1/TestAccountNew2
        String SuccessDecimalMOVEBackC1 = bank.processRequest(fullFlowCustomerID1, "MOVE 50.00 TestAccountNew1 TestAccount1");
        assertEquals(SuccessDecimalMOVEBackC1,"SUCCESS: 50.00 moved successfully from TestAccountNew1 to TestAccount1.");
        String SuccessNoDecimalMOVEBackC1 = bank.processRequest(fullFlowCustomerID1, "MOVE 50 TestAccountNew1 TestAccount1");
        assertEquals(SuccessNoDecimalMOVEBackC1,"SUCCESS: 50 moved successfully from TestAccountNew1 to TestAccount1.");
        String SuccessDecimalMOVEBackC2 = bank.processRequest(fullFlowCustomerID2, "MOVE 50.00 TestAccountNew2 TestAccount2");
        assertEquals(SuccessDecimalMOVEBackC2,"SUCCESS: 50.00 moved successfully from TestAccountNew2 to TestAccount2.");
        String SuccessNoDecimalMOVEBackC2 = bank.processRequest(fullFlowCustomerID2, "MOVE 50 TestAccountNew2 TestAccount2");
        assertEquals(SuccessNoDecimalMOVEBackC2,"SUCCESS: 50 moved successfully from TestAccountNew2 to TestAccount2.");

        // Confirm Accounts have the right amount of money in them 
        String correctSHOWMYACCOUNTSTest3C1 = bank.processRequest(fullFlowCustomerID1, "SHOWMYACCOUNTS");
        assertEquals(correctSHOWMYACCOUNTSTest3C1,"TestAccount1: 900.00\nTestAccountMax1: 1000000.00\nTestAccountNew1: 100.00\n");
        String correctSHOWMYACCOUNTSTest3C2 = bank.processRequest(fullFlowCustomerID2, "SHOWMYACCOUNTS");
        assertEquals(correctSHOWMYACCOUNTSTest3C2,"TestAccount2: 900.00\nTestAccountMax2: 1000000.00\nTestAccountNew2: 100.00\n");
    
    // Test PAY Command 

        // Case-sensitive Command
        String caseSensitivePAYC1 = bank.processRequest(fullFlowCustomerID1, "pay fullFlowCustomer2 100.00 TestAccount1 TestAccount2");
        assertEquals(caseSensitivePAYC1,"FAIL: Commands must be in uppercase.");
        String caseSensitivePAYC2 = bank.processRequest(fullFlowCustomerID2, "pay fullFlowCustomer1 100.00 TestAccount2 TestAccount1");
        assertEquals(caseSensitivePAYC2,"FAIL: Commands must be in uppercase.");

        // Incorrect Format Command 
        String formatPAYC1 = bank.processRequest(fullFlowCustomerID1, "PAY fullFlowCustomer2 100.00 from TestAccount1 to TestAccount2");
        assertEquals(formatPAYC1,"FAIL: Incorrect syntax. Expected: PAY <Recipient> <Amount> <From> <To>");
        String formatPAYC2 = bank.processRequest(fullFlowCustomerID2, "PAY fullFlowCustomer1 100.00 from TestAccount2 to TestAccount1");
        assertEquals(formatPAYC2,"FAIL: Incorrect syntax. Expected: PAY <Recipient> <Amount> <From> <To>");

        // Misspelt From Account Name
        String misspletFromAccountNamePAYC1 = bank.processRequest(fullFlowCustomerID1, "PAY fullFlowCustomer2 100.00 TestAccount TestAccount2");
        assertEquals(misspletFromAccountNamePAYC1,"FAIL: No Account Exists");
        String misspletFromAccountNamePAYC2 = bank.processRequest(fullFlowCustomerID2, "PAY fullFlowCustomer1 100.00 TestAccount TestAccount1");
        assertEquals(misspletFromAccountNamePAYC2,"FAIL: No Account Exists");
    
        // Misspelt to Account Name
        String misspletToAccountNamePAYC1 = bank.processRequest(fullFlowCustomerID1, "PAY fullFlowCustomer2 100.00 TestAccount1 TestAccount");
        assertEquals(misspletToAccountNamePAYC1,"FAIL: The account you are trying to pay in to does not exist");
        String misspletToAccountNamePAYC2 = bank.processRequest(fullFlowCustomerID2, "PAY fullFlowCustomer1 100.00 TestAccount2 TestAccount");
        assertEquals(misspletToAccountNamePAYC2,"FAIL: The account you are trying to pay in to does not exist");

        // Invalid From Account Name
        String invalidFromAccountNamePAYC1 = bank.processRequest(fullFlowCustomerID1, "PAY fullFlowCustomer2 100.00 ¬¬¬1 TestAccount2");
        assertEquals(invalidFromAccountNamePAYC1,"FAIL: Invalid from account name. Name must be 1-30 ASCII letters, numbers, or underscores.");
        String invalidFromAccountNamePAYC2 = bank.processRequest(fullFlowCustomerID2, "PAY fullFlowCustomer1 100.00 ¬¬¬2 TestAccount1");
        assertEquals(invalidFromAccountNamePAYC2,"FAIL: Invalid from account name. Name must be 1-30 ASCII letters, numbers, or underscores.");
    
        // Invalid to Account Name
        String invalidToAccountNamePAYC1 = bank.processRequest(fullFlowCustomerID1, "PAY fullFlowCustomer2 100.00 TestAccount1 ¬¬¬1");
        assertEquals(invalidToAccountNamePAYC1,"FAIL: Invalid to account name. Name must be 1-30 ASCII letters, numbers, or underscores.");
        String invalidToAccountNamePAYC2 = bank.processRequest(fullFlowCustomerID2, "PAY fullFlowCustomer1 100.00 TestAccount2 ¬¬¬1");
        assertEquals(invalidToAccountNamePAYC2,"FAIL: Invalid to account name. Name must be 1-30 ASCII letters, numbers, or underscores.");

        // Maximum of 2 decimal places
        String twoDecimalPlacesPAYC1 = bank.processRequest(fullFlowCustomerID1, "PAY fullFlowCustomer2 100.000 TestAccount1 TestAccount2");
        assertEquals(twoDecimalPlacesPAYC1,"FAIL: Amount must contain digits with at most two decimal places.");
        String twoDecimalPlacesPAYC2 = bank.processRequest(fullFlowCustomerID2, "PAY fullFlowCustomer1 100.000 TestAccount2 TestAccount1");
        assertEquals(twoDecimalPlacesPAYC2,"FAIL: Amount must contain digits with at most two decimal places.");

        // Move Negative
        String negativePAYC1 = bank.processRequest(fullFlowCustomerID1, "PAY fullFlowCustomer2 -1.00 TestAccount1 TestAccount2");
        assertEquals(negativePAYC1,"FAIL: Amount must contain digits with at most two decimal places.");
        String negativePAYC2 = bank.processRequest(fullFlowCustomerID2, "PAY fullFlowCustomer1 -1.00 TestAccount2 TestAccount1");
        assertEquals(negativePAYC2,"FAIL: Amount must contain digits with at most two decimal places.");

        // Move 0
        String zeroPAYC1 = bank.processRequest(fullFlowCustomerID1, "PAY fullFlowCustomer2 0 TestAccount1 TestAccount2");
        assertEquals(zeroPAYC1,"FAIL: Amount must be greater than 0 and at most 1000000.00.");
        String zeroPAYC2 = bank.processRequest(fullFlowCustomerID2, "PAY fullFlowCustomer1 0 TestAccount2 TestAccount1");
        assertEquals(zeroPAYC2,"FAIL: Amount must be greater than 0 and at most 1000000.00.");

        // Move >1000000
        String overMaxPAYC1 = bank.processRequest(fullFlowCustomerID1, "PAY fullFlowCustomer2 1000001 TestAccount1 TestAccount2");
        assertEquals(overMaxPAYC1,"FAIL: Amount must be greater than 0 and at most 1000000.00.");
        String overMaxPAYC2 = bank.processRequest(fullFlowCustomerID2, "PAY fullFlowCustomer1 1000001 TestAccount2 TestAccount1");
        assertEquals(overMaxPAYC2,"FAIL: Amount must be greater than 0 and at most 1000000.00.");

        // Move more than is in the account
        String notEnoughInAccountPAYC1 = bank.processRequest(fullFlowCustomerID1, "PAY fullFlowCustomer2 2000.00 TestAccount1 TestAccount2");
        assertEquals(notEnoughInAccountPAYC1,"FAIL: You cannot pay more than is in your account.");
        String notEnoughInAccountPAYC2 = bank.processRequest(fullFlowCustomerID2, "PAY fullFlowCustomer1 2000.00 TestAccount2 TestAccount1");
        assertEquals(notEnoughInAccountPAYC2,"FAIL: You cannot pay more than is in your account.");

        // Move to the same account
        String sameAccountPAYC1 = bank.processRequest(fullFlowCustomerID1, "PAY fullFlowCustomer1 100.00 TestAccount1 TestAccount1");
        assertEquals(sameAccountPAYC1,"FAIL: You cannot pay into the same account.");
        String sameAccountPAYC2 = bank.processRequest(fullFlowCustomerID2, "PAY fullFlowCustomer2 100.00 TestAccount2 TestAccount2");
        assertEquals(sameAccountPAYC2,"FAIL: You cannot pay into the same account.");
    
        // After Move there will be more than 1000000.00 in the account
        //String MaxPAYC1 = bank.processRequest(fullFlowCustomerID1, "PAY fullFlowCustomer2 1.00 TestAccount1 TestAccountMax2");
        //assertEquals(MaxPAYC1,"FAIL: You cannot move more than is in your account.");
        //String MaxPAYC2 = bank.processRequest(fullFlowCustomerID2, "PAY fullFlowCustomer1 1.00 TestAccount2 TestAccountMax1");
        //assertEquals(MaxPAYC2,"FAIL: You cannot move more than is in your account.");

        // Successfull Move with and without decimal from TestAccount1/TestAccount2 to TestAccountNew1/TestAccountNew2
        String SuccessDecimalPAYC1 = bank.processRequest(fullFlowCustomerID1, "PAY fullFlowCustomer2 100.00 TestAccount1 TestAccount2");
        assertEquals(SuccessDecimalPAYC1,"You have paid fullFlowCustomer2 100.00");
        String SuccessNoDecimalPAYC1 = bank.processRequest(fullFlowCustomerID1, "PAY fullFlowCustomer2 100 TestAccount1 TestAccount2");
        assertEquals(SuccessNoDecimalPAYC1,"You have paid fullFlowCustomer2 100.00");
        String SuccessDecimalPAYC2 = bank.processRequest(fullFlowCustomerID2, "PAY fullFlowCustomer1 100.00 TestAccount2 TestAccount1");
        assertEquals(SuccessDecimalPAYC2,"You have paid fullFlowCustomer1 100.00");
        String SuccessNoDecimalPAYC2 = bank.processRequest(fullFlowCustomerID2, "PAY fullFlowCustomer1 100 TestAccount2 TestAccount1");
        assertEquals(SuccessNoDecimalPAYC2,"You have paid fullFlowCustomer1 100.00");

        // Successfull PAY yourself
        String SuccessDecimalPAYYourselfC1 = bank.processRequest(fullFlowCustomerID1, "PAY fullFlowCustomer1 50.00 TestAccount1 TestAccountNew1");
        assertEquals(SuccessDecimalPAYYourselfC1,"You have paid fullFlowCustomer1 50.00");
        String SuccessNoDecimalPAYYourselfC1 = bank.processRequest(fullFlowCustomerID1, "PAY fullFlowCustomer1 50 TestAccount1 TestAccountNew1");
        assertEquals(SuccessNoDecimalPAYYourselfC1,"You have paid fullFlowCustomer1 50.00");
        String SuccessDecimalPAYYourselfC2 = bank.processRequest(fullFlowCustomerID2, "PAY fullFlowCustomer2 50.00 TestAccount2 TestAccountNew2");
        assertEquals(SuccessDecimalPAYYourselfC2,"You have paid fullFlowCustomer2 50.00");
        String SuccessNoDecimalPAYYourselfC2 = bank.processRequest(fullFlowCustomerID2, "PAY fullFlowCustomer2 50 TestAccount2 TestAccountNew2");
        assertEquals(SuccessNoDecimalPAYYourselfC2,"You have paid fullFlowCustomer2 50.00");

        // Confirm Accounts have the right amount of money in them 
        String correctSHOWMYACCOUNTSTest4C1 = bank.processRequest(fullFlowCustomerID1, "SHOWMYACCOUNTS");
        assertEquals(correctSHOWMYACCOUNTSTest4C1,"TestAccount1: 800.00\nTestAccountMax1: 1000000.00\nTestAccountNew1: 200.00\n");
        String correctSHOWMYACCOUNTSTest4C2 = bank.processRequest(fullFlowCustomerID2, "SHOWMYACCOUNTS");
        assertEquals(correctSHOWMYACCOUNTSTest4C2,"TestAccount2: 800.00\nTestAccountMax2: 1000000.00\nTestAccountNew2: 200.00\n");
    
    // Test History Command

        int c1A1History = fullFlowCustomer1.getAccount("TestAccount1").getHistory().size();
        assertEquals(10,c1A1History);
        int c1A2History = fullFlowCustomer1.getAccount("TestAccountNew1").getHistory().size();
        assertEquals(6,c1A2History);
        int c2A1History = fullFlowCustomer2.getAccount("TestAccount2").getHistory().size();
        assertEquals(10,c2A1History);
        int c2A2History = fullFlowCustomer2.getAccount("TestAccountNew2").getHistory().size();
        assertEquals(6,c2A2History);
        

    // Test Statement Command

        String yesterday = LocalDate.now().minusDays(1).toString();
        String today = LocalDate.now().toString();

        // Case-sensitive Command
        String caseSensitiveSTATEMENTC1 = bank.processRequest(fullFlowCustomerID1, "statement TestAccount1 " + yesterday + " " + today);
        assertEquals(caseSensitiveSTATEMENTC1,"FAIL: Commands must be in uppercase.");
        String caseSensitiveSTATEMENTC2 = bank.processRequest(fullFlowCustomerID2, "statement TestAccount1 " + yesterday + " " + today);
        assertEquals(caseSensitiveSTATEMENTC2,"FAIL: Commands must be in uppercase.");

        // Incorrect Format Command 
        String formatSTATEMENTC1 = bank.processRequest(fullFlowCustomerID1, "STATEMENT TestAccount1 from " + yesterday + " to " + today);
        assertEquals(formatSTATEMENTC1,"FAIL: Incorrect syntax. Expected: STATEMENT <Account> <FromDate> <ToDate>");
        String formatSTATEMENTC2 = bank.processRequest(fullFlowCustomerID2, "STATEMENT TestAccount1 from " + yesterday + " to " + today);
        assertEquals(formatSTATEMENTC2,"FAIL: Incorrect syntax. Expected: STATEMENT <Account> <FromDate> <ToDate>");

        // Misspelt Account Name
        String misspletAccountNameSTATEMENTC1A1 = bank.processRequest(fullFlowCustomerID1, "STATEMENT TestAccount11 " + yesterday + " " + today);
        assertEquals(misspletAccountNameSTATEMENTC1A1,"FAIL: Account not found.");
        String misspletAccountNameSTATEMENTC1A2 = bank.processRequest(fullFlowCustomerID1, "STATEMENT TestAccountNew11 " + yesterday + " " + today);
        assertEquals(misspletAccountNameSTATEMENTC1A2,"FAIL: Account not found.");
        String misspletAccountNameSTATEMENTC2A1 = bank.processRequest(fullFlowCustomerID2, "STATEMENT TestAccount22 " + yesterday + " " + today);
        assertEquals(misspletAccountNameSTATEMENTC2A1,"FAIL: Account not found.");
        String misspletAccountNameSTATEMENTC2A2 = bank.processRequest(fullFlowCustomerID2, "STATEMENT TestAccountNew22 " + yesterday + " " + today);
        assertEquals(misspletAccountNameSTATEMENTC2A2,"FAIL: Account not found.");

        // Invalid From Account Name
        String invalidAccountNameSTATEMENTC1 = bank.processRequest(fullFlowCustomerID1, "STATEMENT ¬¬¬1 " + yesterday + " " + today);
        assertEquals(invalidAccountNameSTATEMENTC1,"FAIL: Invalid account name. Name must be 1-30 ASCII letters, numbers, or underscores.");
        String invalidAccountNameSTATEMENTC2 = bank.processRequest(fullFlowCustomerID2, "STATEMENT ¬¬¬2 " + yesterday + " " + today);
        assertEquals(invalidAccountNameSTATEMENTC2,"FAIL: Invalid account name. Name must be 1-30 ASCII letters, numbers, or underscores.");

        // From date and to date the wrong way arround
        String mixedDatesSTATEMENTC1 = bank.processRequest(fullFlowCustomerID1, "STATEMENT TestAccount1 " + today + " " + yesterday);
        assertEquals(mixedDatesSTATEMENTC1,"FAIL: FromDate must not be after ToDate.");
        String mixedDatesSTATEMENTC2 = bank.processRequest(fullFlowCustomerID2, "STATEMENT TestAccount2 " + today + " " + yesterday);
        assertEquals(mixedDatesSTATEMENTC2,"FAIL: FromDate must not be after ToDate.");

        // To date is beyond the limit
        String beyondToSTATEMENTC1 = bank.processRequest(fullFlowCustomerID1, "STATEMENT TestAccount1 " + yesterday + " 10000/01/01");
        assertEquals(beyondToSTATEMENTC1,"FAIL: Dates must be valid calendar dates in YYYY-MM-DD format (years 0001-9999).");
        String beyondToSTATEMENTC2 = bank.processRequest(fullFlowCustomerID2, "STATEMENT TestAccount2 " + yesterday + " 10000/01/01");
        assertEquals(beyondToSTATEMENTC2,"FAIL: Dates must be valid calendar dates in YYYY-MM-DD format (years 0001-9999).");

        // From date is beyond the limit
        String beyondFromSTATEMENTC1 = bank.processRequest(fullFlowCustomerID1, "STATEMENT TestAccount1 " + "0000/01/01 " + today);
        assertEquals(beyondFromSTATEMENTC1,"FAIL: Dates must be valid calendar dates in YYYY-MM-DD format (years 0001-9999).");
        String beyondFromSTATEMENTC2 = bank.processRequest(fullFlowCustomerID2, "STATEMENT TestAccount2 " + "0000/01/01 " + today);
        assertEquals(beyondFromSTATEMENTC2,"FAIL: Dates must be valid calendar dates in YYYY-MM-DD format (years 0001-9999).");
        
         // From date is beyond the limit
        String dateFormatSTATEMENTC1 = bank.processRequest(fullFlowCustomerID1, "STATEMENT TestAccount1 " + "01/01/2026 " + "02/01/2026");
        assertEquals(dateFormatSTATEMENTC1,"FAIL: Dates must be valid calendar dates in YYYY-MM-DD format (years 0001-9999).");
        String dateFormatSTATEMENTC2 = bank.processRequest(fullFlowCustomerID2, "STATEMENT TestAccount2 " + "01/01/2026 " + "02/01/2026");
        assertEquals(dateFormatSTATEMENTC2,"FAIL: Dates must be valid calendar dates in YYYY-MM-DD format (years 0001-9999).");


    // Test STATEMENT Command

        String successSTATEMENTC1A1 = bank.processRequest(fullFlowCustomerID1,"STATEMENT TestAccount1 " + yesterday + " " + today);
        assertEquals(14, successSTATEMENTC1A1.lines().count());
        String successSTATEMENTC1A2 = bank.processRequest(fullFlowCustomerID1,"STATEMENT TestAccountNew1 " + yesterday + " " + today);
        assertEquals(10, successSTATEMENTC1A2.lines().count());
        String successSTATEMENTC2A1 = bank.processRequest(fullFlowCustomerID2,"STATEMENT TestAccount2 " + yesterday + " " + today);
        assertEquals(14, successSTATEMENTC2A1.lines().count());
        String successSTATEMENTC2A2 = bank.processRequest(fullFlowCustomerID2,"STATEMENT TestAccountNew2 " + yesterday + " " + today);
        assertEquals(10, successSTATEMENTC2A2.lines().count());

    // Test QUIT Command

        String quitStatement = bank.processRequest(fullFlowCustomerID1,"QUIT");
        assertEquals("SUCCESS: Goodbye.", quitStatement);
    }
}
