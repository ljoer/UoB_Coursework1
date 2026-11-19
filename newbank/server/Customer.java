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
		return accounts.size();
	}

	public void addAccount(Account account) {
		accounts.add(account);
	}

	/**
	 * Finds this customer's account using its case-sensitive name.
	 * @return the account, or null if the name is null or no account matches
	 */
	public Account getAccount(String accountName) {
		if (accountName == null) {
			return null;
		}
		for(Account a : accounts) {
			if(a.getAccountName().equals(accountName)) {
				return a;
			}
		}
		return null;
	}

	// Case-sensitive: "Savings" and "savings" are different accounts.
	public boolean hasAccount(String accountName) {
		return getAccount(accountName) != null;
	}
}
