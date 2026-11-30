package newbank.test;

import newbank.server.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;

public class MoveTest {

    private NewBank bank;
    private CustomerID testCustomerID;
    private Customer testCustomer;

    @BeforeEach
    void setUp() {
        bank = NewBank.getBank();
        testCustomerID = new CustomerID("testCustomer");
        testCustomer = new Customer();
        bank.addNewCustomer("testCustomer", testCustomer);
        testCustomer.addAccount(new Account("Main", 1000.00));
        testCustomer.addAccount(new Account("Savings", 0.00));
        testCustomer.addAccount(new Account("AccountMax", 1000000.00));
    }

    @Test
    public void testMoveParsing(){
        assertEquals("FAIL: Incorrect syntax. Expected: MOVE <Amount> <From> <To>",
                bank.processRequest(testCustomerID, "MOVE"));
        assertEquals("FAIL: Amount must contain digits with at most two decimal places.",
                bank.processRequest(testCustomerID, "MOVE abc Main Savings"));
        assertEquals("FAIL: Invalid from account name. Name must be 1-30 ASCII letters, numbers, or underscores.",
                bank.processRequest(testCustomerID, "MOVE 200 ¬¬¬¬ Savings"));
        assertEquals("FAIL: Invalid to account name. Name must be 1-30 ASCII letters, numbers, or underscores.",
                bank.processRequest(testCustomerID, "MOVE 200 Main ¬¬¬¬"));
    }
    
    @Test
    public void testVerifyMoveAccounts(){
        String failureWithFromAccount = bank.moveBetweenAccounts(testCustomer, "200", "Mains", "Savings");
            assertEquals("FAIL: Cannot find customers accounts." ,failureWithFromAccount);
        String failureWithTooAccount = bank.moveBetweenAccounts(testCustomer, "200", "Main", "Saving");
            assertEquals("FAIL: Cannot find customers accounts." ,failureWithTooAccount);
    }
    
    @Test
    public void testVerifyMoveAmount(){
        String failureMoveNothing = bank.moveBetweenAccounts(testCustomer, "0", "Main", "Savings");
            assertEquals("FAIL: Amount must be greater than 0 and at most 1000000.00." ,failureMoveNothing);
        String failureLessThan0 = bank.moveBetweenAccounts(testCustomer, "-1", "Main", "Savings");
            assertEquals("FAIL: Amount must contain digits with at most two decimal places." ,failureLessThan0);
        String failureNotEnough = bank.moveBetweenAccounts(testCustomer, "1001", "Main", "Savings");
            assertEquals("FAIL: You cannot move more than is in your account." ,failureNotEnough);
    }

    @Test 
    public void testVerifyMoveDifferentAccounts(){
        String failureSameAccount = bank.moveBetweenAccounts(testCustomer, "200", "Main", "Main");
            assertEquals("FAIL: You cannot move money into the same account. Please try again and select different accounts." ,failureSameAccount);
    }

    @Test 
    public void testVerifyMoveAccountMax(){
        String failureSameAccount = bank.moveBetweenAccounts(testCustomer, "200", "Main", "AccountMax");
            assertEquals("FAIL: Your account can not have more than 1,000,000.00 within it. Please try again and select less money to move." ,failureSameAccount);
    }

    @Test
    public void testSuccess(){
        String expectedSuccessMessage = bank.moveBetweenAccounts(testCustomer, "100", "Main", "Savings");
            assertEquals("SUCCESS: 100 moved successfully from Main to Savings." ,expectedSuccessMessage);
        String result = bank.processRequest(testCustomerID, "SHOWMYACCOUNTS");
            assertEquals("Main: 900.00\nSavings: 100.00\nAccountMax: 1000000.00\n", result);
    }

    @Test
    public void testSimultaneousMove() throws InterruptedException{
        Thread thread1 = new Thread(() -> {
            bank.moveBetweenAccounts(testCustomer, "100", "Main", "Savings");
        });
        Thread thread2 = new Thread(() -> {
            bank.moveBetweenAccounts(testCustomer, "100", "Main", "Savings");
        });
        Thread thread3 = new Thread(() -> {
            bank.moveBetweenAccounts(testCustomer, "100", "Main", "Savings");
        });
        thread1.start();
        thread2.start();
        thread3.start();

        thread1.join();
        thread2.join();
        thread3.join();

        String result = bank.processRequest(testCustomerID, "SHOWMYACCOUNTS");
        assertEquals("Main: 700.00\nSavings: 300.00\nAccountMax: 1000000.00\n", result);
    }

    @Test
    public void testSameAccountIsCheckedBeforeBalance(){
        assertEquals("FAIL: You cannot move money into the same account. Please try again and select different accounts.",
                bank.moveBetweenAccounts(testCustomer, "5000", "Main", "Main"));
    }

    @Test
    public void testAmountMessagesMatchTheProblem(){
        assertEquals("FAIL: Amount must contain digits with at most two decimal places.",
                bank.processRequest(testCustomerID, "MOVE 1.234 Main Savings"));
        assertEquals("FAIL: Amount must be greater than 0 and at most 1000000.00.",
                bank.processRequest(testCustomerID, "MOVE 0 Main Savings"));
    }
}
