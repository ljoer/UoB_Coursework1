package newbank.test;

import newbank.server.CustomerID;
import newbank.server.NewBank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class HelpTest {

    private NewBank bank;
    private CustomerID john;

    @BeforeEach
    void setUp() {
        bank = NewBank.getBank();
        john = new CustomerID("John");
    }

    @Test
    void helpListsEveryCommand() {
        String help = bank.processRequest(john, "HELP");
        assertTrue(help.startsWith("Available commands:"));
        String[] commands = {"SHOWMYACCOUNTS", "NEWACCOUNT <Name>", "MOVE <Amount> <From> <To>",
                "PAY <Recipient> <Amount> <From> <To>","HISTORY <Account>", "HELP", "QUIT"};
        for (String command : commands) {
            assertTrue(help.contains(command), "HELP should list " + command);
        }
    }

    @Test
    void helpIgnoresSurroundingSpaces() {
        assertEquals(bank.processRequest(john, "HELP"), bank.processRequest(john, "  HELP  "));
    }

    @Test
    void helpRejectsArguments() {
        assertEquals("FAIL: HELP does not accept arguments.",
                bank.processRequest(john, "HELP MOVE"));
    }

    @Test
    void lowercaseHelpAsksForUppercase() {
        assertEquals("FAIL: Commands must be in uppercase.",
                bank.processRequest(john, "help"));
    }

    @Test
    void unknownCommandReturnsFailureCode() {
        assertEquals("FAIL: UNKNOWN_COMMAND 'XYZ'. Type HELP to see available commands.",
                bank.processRequest(john, "XYZ"));
    }

    @Test
    void sessionContinuesAfterFailure() {
        assertTrue(bank.processRequest(john, "XYZ").startsWith("FAIL"));
        assertTrue(bank.processRequest(john, "HELP MOVE").startsWith("FAIL"));
        assertTrue(bank.processRequest(john, "SHOWMYACCOUNTS").contains("Checking:"));
        assertTrue(bank.processRequest(john, "HELP").startsWith("Available commands:"));
    }
}
