package newbank.test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import newbank.server.CommandReader;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class CommandReaderTest {

    private static final int LIMIT = 1024;

    @Test
    void acceptsLineAtTheLimit() throws Exception {
        String line = "A".repeat(LIMIT);
        CommandReader reader = readerFor(line + "\n");

        assertEquals(line, reader.readLine());
        assertFalse(reader.lastLineTooLong());
    }

    @Test
    void rejectsLineOverTheLimitAndReadsTheNextLine() throws Exception {
        CommandReader reader = readerFor("A".repeat(LIMIT + 1) + "\nSHOWMYACCOUNTS\n");

        assertEquals("", reader.readLine());
        assertTrue(reader.lastLineTooLong());
        assertEquals("SHOWMYACCOUNTS", reader.readLine());
        assertFalse(reader.lastLineTooLong());
    }

    @Test
    void skipsVeryLongLine() throws Exception {
        CommandReader reader = readerFor("A".repeat(5_000_000) + "\nHELP\n");

        assertEquals("", reader.readLine());
        assertTrue(reader.lastLineTooLong());
        assertEquals("HELP", reader.readLine());
    }

    @Test
    void crlfLineEndingDoesNotCountTowardsTheLimit() throws Exception {
        String line = "A".repeat(LIMIT);
        CommandReader reader = readerFor(line + "\r\n" + line + "A\r\n");

        assertEquals(line, reader.readLine());
        assertFalse(reader.lastLineTooLong());
        assertEquals("", reader.readLine());
        assertTrue(reader.lastLineTooLong());
    }

    @Test
    void limitCountsUtf8BytesNotCharacters() throws Exception {
        // The pound sign is 1 character but 2 bytes in UTF-8
        String pound = String.valueOf((char) 0xA3);
        String atLimit = "A".repeat(LIMIT - 2) + pound;
        String overLimit = "A".repeat(LIMIT - 1) + pound;
        CommandReader reader = readerFor(atLimit + "\n" + overLimit + "\n");

        assertEquals(atLimit, reader.readLine());
        assertFalse(reader.lastLineTooLong());
        assertEquals("", reader.readLine());
        assertTrue(reader.lastLineTooLong());
    }

    @Test
    void returnsNullWhenInputEnds() throws Exception {
        assertNull(readerFor("").readLine());

        // Like BufferedReader, a last line without a newline is still returned
        CommandReader unfinished = readerFor("QUIT");
        assertEquals("QUIT", unfinished.readLine());
        assertNull(unfinished.readLine());

        CommandReader unfinishedTooLong = readerFor("A".repeat(LIMIT + 1));
        assertEquals("", unfinishedTooLong.readLine());
        assertTrue(unfinishedTooLong.lastLineTooLong());
        assertNull(unfinishedTooLong.readLine());
    }

    private static CommandReader readerFor(String input) {
        return new CommandReader(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)), LIMIT);
    }
}
