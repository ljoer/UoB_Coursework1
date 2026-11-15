package newbank.server;

import java.util.Locale;

public class Account {

	private String accountName;
	private double openingBalance;

	public Account(String accountName, double openingBalance) {
		this.accountName = accountName;
		this.openingBalance = openingBalance;
	}

	public String toString() {
	    String rounded = String.format(Locale.ROOT, "%.2f", openingBalance);
		return (accountName + ": " + rounded + "\n");
	}

	public String getAccountName() {
		return accountName;
	}

}
