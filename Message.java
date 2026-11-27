package lantern;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** One packet sent between client and server. Serializable, so it can travel over a socket and be saved to a file. */
public class Message implements Serializable {
    private static final long serialVersionUID = 1L;

    public enum Type { LOGIN, LOGIN_OK, LOGIN_FAIL, BROADCAST, PRIVATE, USER_LIST, SYSTEM, PING }

    private final Type type;
    private final String from;
    private final String to;
    private final String text;
    private final ArrayList<String> users;
    private final LocalDateTime time = LocalDateTime.now();

    public Message(Type type, String from, String to, String text) {
        this(type, from, to, text, new ArrayList<>());
    }

    private Message(Type type, String from, String to, String text, ArrayList<String> users) {
        this.type = type;
        this.from = from;
        this.to = to;
        this.text = text;
        this.users = users;
    }

    public static Message userList(List<String> users) {
        return new Message(Type.USER_LIST, "Server", null, "", new ArrayList<>(users));
    }

    public Type getType() { return type; }
    public String getFrom() { return from; }
    public String getTo() { return to; }
    public String getText() { return text; }
    public List<String> getUsers() { return users; }

    public String formattedTime() {
        return time.format(DateTimeFormatter.ofPattern("dd MMM, hh:mm a"));
    }
}
