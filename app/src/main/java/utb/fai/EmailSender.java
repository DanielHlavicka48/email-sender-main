package utb.fai;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;

public class EmailSender {
    private final Socket socket;
    private final BufferedReader reader;
    private final BufferedWriter writer;

    public EmailSender(String host, int port) throws UnknownHostException, IOException {
        socket = new Socket();
        try {
            socket.connect(new InetSocketAddress(host, port), 5000);
            socket.setSoTimeout(10000);
            reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
            expect(220);
            command("HELO localhost", 250);
        } catch (IOException | RuntimeException e) {
            try { socket.close(); } catch (IOException ignored) { }
            throw e;
        }
    }

    private void writeLine(String line) throws IOException {
        writer.write(line);
        writer.write("\r\n");
        writer.flush();
    }

    private void expect(int... accepted) throws IOException {
        String line = reader.readLine();
        if (line == null || line.length() < 3) throw new IOException("Invalid SMTP response: " + line);
        int code;
        try { code = Integer.parseInt(line.substring(0, 3)); }
        catch (NumberFormatException e) { throw new IOException("Invalid SMTP response: " + line, e); }
        while (line.length() > 3 && line.charAt(3) == '-') {
            line = reader.readLine();
            if (line == null) throw new EOFException("Incomplete SMTP response");
        }
        for (int value : accepted) if (code == value) return;
        throw new IOException("SMTP rejected request: " + line);
    }

    private void command(String line, int... accepted) throws IOException {
        writeLine(line);
        expect(accepted);
    }

    private static void validateHeader(String value) {
        if (value == null || value.indexOf('\r') >= 0 || value.indexOf('\n') >= 0)
            throw new IllegalArgumentException("Invalid mail header");
    }

    public void send(String from, String to, String subject, String text) throws IOException {
        validateHeader(from);
        validateHeader(to);
        validateHeader(subject);
        if (from.isBlank() || to.isBlank() || from.contains("<") || from.contains(">") || to.contains("<") || to.contains(">"))
            throw new IllegalArgumentException("Invalid email address");
        command("MAIL FROM:<" + from + ">", 250);
        command("RCPT TO:<" + to + ">", 250, 251);
        command("DATA", 354);
        writeLine("From: " + from);
        writeLine("To: " + to);
        writeLine("Subject: " + subject);
        writeLine("");
        String normalized = text.replace("\r\n", "\n").replace('\r', '\n');
        if (!normalized.isEmpty()) {
            String[] lines = normalized.split("\n", -1);
            int count = lines.length - (normalized.endsWith("\n") ? 1 : 0);
            for (int i = 0; i < count; i++) {
                String line = lines[i];
                writeLine(line.startsWith(".") ? "." + line : line);
            }
        }
        command(".", 250);
    }

    public void close() {
        if (socket.isClosed()) return;
        try { command("QUIT", 221); }
        catch (IOException ignored) { }
        finally { try { socket.close(); } catch (IOException ignored) { } }
    }
}
