package lantern;

import java.io.IOException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.InputStream;

/** Settings and helpers shared by the client and the server. */
public final class Net {
    public static final int DEFAULT_PORT = 5000;
    public static final int MAX_TEXT = 2000;
    /** Both sides send a PING this often, so a dead connection can be noticed. */
    public static final int PING_MILLIS = 3000;
    /** If nothing arrives for this long, the connection is treated as lost. */
    public static final int TIMEOUT_MILLIS = 12000;
    public static final String EVERYONE = "Everyone";

    private Net() { }

    /** Creates an object stream that only accepts the classes this app uses (a safety measure). */
    public static ObjectInputStream safeInput(InputStream in) throws IOException {
        ObjectInputStream ois = new ObjectInputStream(in);
        ois.setObjectInputFilter(ObjectInputFilter.Config.createFilter(
                "maxdepth=10;maxarray=20000;lantern.*;java.util.*;java.time.*;java.lang.*;!*"));
        return ois;
    }

    public static boolean isValidName(String name) {
        return name != null && name.matches("[A-Za-z0-9_]{2,15}")
                && !name.equalsIgnoreCase(EVERYONE) && !name.equalsIgnoreCase("Server");
    }

    public static int parsePort(String s) {
        try {
            int port = Integer.parseInt(s.trim());
            if (port >= 1024 && port <= 65535) return port;
        } catch (NumberFormatException ignored) {
            // handled by the exception below
        }
        throw new IllegalArgumentException("Port must be a number from 1024 to 65535.");
    }
}
