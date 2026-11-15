package newbank.server;

import java.util.ArrayList;

public class Customer {

	private ArrayList<Account> accounts;

	public Customer() {
		accounts = new ArrayList<>();
	}

	public String accountsToString() {
		String s = "";
		for(Account a : accounts) {
			s += a.toString();
		}
		return s;
	}

	public int totalAccounts(){
	    System.out.println("Total Accounts " + accounts.size());
	    return accounts.size();
	}

	public void addAccount(Account account) {
		accounts.add(account);
	}

	// Case-sensitive: "Savings" and "savings" are different accounts.
	public boolean hasAccount(String accountName) {
		for(Account a : accounts) {
			if(a.getAccountName().equals(accountName)) {
				return true;
			}
		}
		return false;
	}
}
