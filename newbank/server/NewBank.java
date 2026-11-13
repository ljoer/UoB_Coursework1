package newbank.server;

import java.util.HashMap;

public class NewBank {

	private static final NewBank bank = new NewBank();
	private HashMap<String,Customer> customers;

	private NewBank() {
		customers = new HashMap<>();
		addTestData();
	}

	private void addTestData() {
        	Customer bhagy = new Customer();
        	bhagy.addAccount(new Account("Main", 1000.0));
        	customers.put("Bhagy", bhagy);

        	Customer christina = new Customer();
        	christina.addAccount(new Account("Savings", 1500.0));
        	customers.put("Christina", christina);

        	Customer john = new Customer();
        	john.addAccount(new Account("Checking", 250.0));
        	customers.put("John", john);

            //Test Customer
            Customer testCustomer= new Customer();
            testCustomer.addAccount(new Account("Account1", 1.00));
            testCustomer.addAccount(new Account("Account2", 2.00));
            testCustomer.addAccount(new Account("Account3", 3.00));
            customers.put("testCustomer", testCustomer);

            //Test Customer No Account
            Customer customerWithNoAccount = new Customer();
            customers.put("customerWithNoAccount", customerWithNoAccount);

            //Test Customer Rounding Errors
            Customer customerWithUnexpectedDecimal = new Customer();
            customerWithUnexpectedDecimal.addAccount(new Account("Account1", 20));
            customerWithUnexpectedDecimal.addAccount(new Account("Account2", 20.1));
            customerWithUnexpectedDecimal.addAccount(new Account("Account3", 20.184));
            customerWithUnexpectedDecimal.addAccount(new Account("Account4", 20.1485));
            customers.put("customerWithUnexpectedDecimal",customerWithUnexpectedDecimal);

            //Test Multiple Accounts
            Customer customerWithMultipleAccounts = new Customer();
            customerWithMultipleAccounts.addAccount(new Account("Account1",  100.00));
            customerWithMultipleAccounts.addAccount(new Account("Account2",  200.00));
            customerWithMultipleAccounts.addAccount(new Account("Account3",  300.00));
            customers.put("customerWithMultipleAccounts", customerWithMultipleAccounts);
    }


	public static NewBank getBank() {
		return bank;
	}

	public synchronized CustomerID checkLogInDetails(String userName, String password) {
		if(customers.containsKey(userName)) {
			return new CustomerID(userName);
		}
		return null;
	}

	// commands from the NewBank customer are processed in this method
	public synchronized String processRequest(CustomerID customer, String request) {
        if (customers.containsKey(customer.getKey())) {
            switch (request) {
                case "SHOWMYACCOUNTS":

                    if (getTotalAccounts(customer) == 0) {
                        return "No Account Exists";
                    } else {
                        return showMyAccounts(customer);
                }

            default:
                return "FAIL";
        }
    }
        return "CUSTOMER_NOT_FOUND"; // handles the missing-customer path
	}

	private int getTotalAccounts(CustomerID customer){
	    return (customers.get(customer.getKey())).totalAccounts();
	}

	private String showMyAccounts(CustomerID customer) {
		return (customers.get(customer.getKey())).accountsToString();
	}

}
