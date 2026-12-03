package newbank.server;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

// Reads client input one line at a time, like BufferedReader.readLine(), but never
// keeps more than maxBytes of a line in memory. The limit is checked while reading,
// so a client can't make the server store a huge line before it is rejected.
public class CommandReader {

    private final InputStream in;
    private final int maxBytes;
    private boolean lastLineTooLong;

    public CommandReader(InputStream in, int maxBytes) {
        this.in = new BufferedInputStream(in);
        this.maxBytes = maxBytes;
    }

    // Returns the next line without its line ending, or null when the client has disconnected.
    // A line over the limit is skipped up to its newline and returned as "",
    // with lastLineTooLong() set, so the session can carry on with the next line.
    public String readLine() throws IOException {
        ByteArrayOutputStream line = new ByteArrayOutputStream();
        lastLineTooLong = false;

        while (true) {
            int b = in.read();
            if (b == -1) {
                if (line.size() == 0 && !lastLineTooLong) {
                    return null;
                }
                break;
            }
            if (b == '\n') {
                break;
            }
            if (lastLineTooLong) {
                continue;
            }
            // Keep one byte over the limit, in case it is the \r of a \r\n line ending
            if (line.size() > maxBytes) {
                lastLineTooLong = true;
                line.reset();
                continue;
            }
            line.write(b);
        }

        byte[] bytes = line.toByteArray();
        int length = bytes.length;
        if (length > 0 && bytes[length - 1] == '\r') {
            length--;
        }
        if (length > maxBytes) {
            lastLineTooLong = true;
        }
        if (lastLineTooLong) {
            return "";
        }
        return new String(bytes, 0, length, StandardCharsets.UTF_8);
    }

    public boolean lastLineTooLong() {
        return lastLineTooLong;
    }

    public void close() throws IOException {
        in.close();
    }
}
