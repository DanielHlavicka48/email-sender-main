package utb.fai;

public class App {
    public static void main(String[] args) {
        if (args.length != 6) {
            System.err.println("Usage: java -jar app.jar <host> <port> <from> <to> <subject> <text>");
            return;
        }
        EmailSender sender = null;
        try {
            int port = Integer.parseInt(args[1]);
            if (port < 1 || port > 65535) throw new IllegalArgumentException("Invalid port");
            sender = new EmailSender(args[0], port);
            sender.send(args[2], args[3], args[4], args[5]);
        } catch (Exception e) {
            System.err.println("Cannot send email: " + e.getMessage());
        } finally {
            if (sender != null) sender.close();
        }
    }
}
