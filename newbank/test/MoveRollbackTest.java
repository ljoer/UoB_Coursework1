package newbank.test;

import newbank.server.Account;
import newbank.server.Customer;
import newbank.server.NewBank;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

public class MoveRollbackTest {

    @Test
    public void restoresBothBalancesWhenDestinationDepositFailsAfterUpdating()
    {
        Account from = new Account("Main", 1000.00);
        ThrowAfterDepositAccount to = new ThrowAfterDepositAccount("Savings", 0.00);
        Customer customer = customerWith(from, to);

        String response = NewBank.getBank().moveBetweenAccounts(
                customer, "100.00", "Main", "Savings");

        assertEquals("FAIL: Transaction failed. Please try again.", response);
        assertBalance("1000.00", from);
        assertBalance("0.00", to);
        assertTrue(from.getHistory().isEmpty());
        assertTrue(to.getHistory().isEmpty());
    }

    @Test
    public void restoresBalancesWhenWithdrawalFailsAfterUpdating() {
        ThrowAfterWithdrawAccount from =
                new ThrowAfterWithdrawAccount("Main", 1000.00);
        Account to = new Account("Savings", 0.00);
        Customer customer = customerWith(from, to);

        String response = NewBank.getBank().moveBetweenAccounts(
                customer, "100.00", "Main", "Savings");

        assertEquals("FAIL: Transaction failed. Please try again.", response);
        assertBalance("1000.00", from);
        assertBalance("0.00", to);
        assertTrue(from.getHistory().isEmpty());
        assertTrue(to.getHistory().isEmpty());
    }

    @Test
    public void stillRestoresDestinationWhenSourceCannotBeRestored() {
        CannotRestoreDepositAccount from =
                new CannotRestoreDepositAccount("Main", 1000.00);
        ThrowAfterDepositAccount to =
                new ThrowAfterDepositAccount("Savings", 0.00);
        Customer customer = customerWith(from, to);

        String response = NewBank.getBank().moveBetweenAccounts(
                customer, "100.00", "Main", "Savings");

        assertEquals(
                "FAIL: Transaction failed and account balances could not be restored. Please seek guidance from bank staff.",
                response);
        assertBalance("900.00", from);
        assertBalance("0.00", to);
        assertTrue(from.getHistory().isEmpty());
        assertTrue(to.getHistory().isEmpty());
    }

    private Customer customerWith(Account from, Account to) {
        Customer customer = new Customer();
        customer.addAccount(from);
        customer.addAccount(to);
        return customer;
    }

    private void assertBalance(String expected, Account account) {
        assertEquals(
                0,
                account.getBalance().compareTo(new BigDecimal(expected)));
    }

    private static class ThrowAfterDepositAccount extends Account {
        private boolean failNextDeposit = true;

        ThrowAfterDepositAccount(String name, double openingBalance) {
            super(name, openingBalance);
        }

        @Override
        public synchronized void deposit(BigDecimal amount) {
            super.deposit(amount);
            if (failNextDeposit) {
                failNextDeposit = false;
                throw new IllegalStateException("Simulated deposit failure.");
            }
        }
    }

    private static class ThrowAfterWithdrawAccount extends Account {
        private boolean failNextWithdraw = true;

        ThrowAfterWithdrawAccount(String name, double openingBalance) {
            super(name, openingBalance);
        }

        @Override
        public synchronized boolean withdraw(BigDecimal amount) {
            boolean withdrawn = super.withdraw(amount);
            if (withdrawn && failNextWithdraw) {
                failNextWithdraw = false;
                throw new IllegalStateException("Simulated withdrawal failure.");
            }
            return withdrawn;
        }
    }

    private static class CannotRestoreDepositAccount extends Account {
        CannotRestoreDepositAccount(String name, double openingBalance) {
            super(name, openingBalance);
        }

        @Override
        public synchronized void deposit(BigDecimal amount) {
            throw new IllegalStateException("Simulated rollback failure.");
        }
    }
}
