package newbank.server;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

public class TestingNewBank {

    @Test
    public void testShowMyAccounts() {

        NewBank bank = NewBank.getBank();
        CustomerID customer = new CustomerID("Bhagy");
        
        String result = bank.processRequest(customer, "SHOWMYACCOUNTS");

        assertEquals("Main: 1000.0", result);
    }

    @Test
    public void testNumberOfAccounts() {

    NewBank bank = NewBank.getBank();
    CustomerID customer = new CustomerID("Bhagy");

    String result = bank.processRequest(customer, "SHOWMYACCOUNTS");

    int accountCount = 0;

    for (int i = 0; i < result.length(); i++) {
        if (result.charAt(i) == ':') {
            accountCount++;
        }
    }

    assertEquals(1, accountCount);
    }

     @Test
    public void testAddAccounts() {

    NewBank bank = NewBank.getBank();
    CustomerID customer = new CustomerID("Bhagy");

    String resultBeforeAdding = bank.processRequest(customer, "SHOWMYACCOUNTS");

    int accountCount = 0;

    for (int i = 0; i < resultBeforeAdding.length(); i++) {
        if (resultBeforeAdding.charAt(i) == ':') {
            accountCount++;
        }
    }

    String resultAfterAdding = bank.processRequest(customer, "ADDACCOUNT");

    int accountCount2 = 0;

    for (int i = 0; i < resultAfterAdding.length(); i++) {
        if (resultAfterAdding.charAt(i) == ':') {
            accountCount2++;
        }
    }

    int accountDifference = accountCount2 - accountCount;
    assertEquals(1, accountDifference);
    }

    @Test
    public void testToString() {

    Account account = new Account("Main", 1000.0);
    account.toString();

    assertEquals("Main: 1000.0", account.toString());
    }

    @Test 
    public void testAccountToString() {

        Customer customer = new Customer();

        customer.addAccount(new Account("Main", 1000.0));
        customer.accountsToString();

        assertEquals("Main: 1000.0", customer.accountsToString());


    }

    @Test 
    public void testAddAccountInCustomer() {

        Customer customer = new Customer();

        customer.addAccount(new Account("Main", 1000.0));
        
        String result = customer.accountsToString();
        int accountCount = 0;

        for (int i = 0; i < result.length(); i++) {
            if (result.charAt(i) == ':') {
            accountCount++;
            }
        }

        customer.addAccount(new Account("Savings", 0.0));

        String newResult = customer.accountsToString();
        int accountCount2 = 0;

        for (int j = 0; j < newResult.length(); j++) {
            if (newResult.charAt(j) == ':') {
            accountCount2++;
            }
        }

        int difference = accountCount2 - accountCount;

        assertEquals(1, difference);

    }
}

