package lantern;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;

/** Network side of the client. It has no GUI code (separation of concerns). */
public class ChatClient {

    /** The window implements this to react to network events. */
    public interface Listener {
        void onMessage(Message m);
        void onDisconnected();
    }

    private Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;
    private volatile boolean closedByUser;

    public void connect(String host, int port, String username) throws IOException {
        socket = new Socket();
        try {
            socket.connect(new InetSocketAddress(host, port), 5000);
            socket.setSoTimeout(8000);
            out = new ObjectOutputStream(socket.getOutputStream());
            out.flush();
            in = Net.safeInput(socket.getInputStream());
            send(new Message(Message.Type.LOGIN, username, null, ""));
            Message reply = (Message) in.readObject();
            if (reply.getType() != Message.Type.LOGIN_OK) throw new IOException(reply.getText());
            socket.setSoTimeout(Net.TIMEOUT_MILLIS);
        } catch (ClassNotFoundException | ClassCastException e) {
            close();
            throw new IOException("This does not look like a LANtern server.", e);
        } catch (IOException e) {
            close();
            throw e;
        }
    }

    /** Starts a background thread that waits for incoming messages. */
    public void listen(Listener listener) {
        Thread t = new Thread(() -> {
            try {
                while (true) {
                    Message m = (Message) in.readObject();
                    if (m.getType() != Message.Type.PING) listener.onMessage(m);
                }
            } catch (IOException | ClassNotFoundException e) {
                boolean unexpected = !closedByUser;
                close();
                if (unexpected) listener.onDisconnected();
            }
        }, "receiver");
        t.setDaemon(true);
        t.start();

        Thread ping = new Thread(() -> {
            try {
                while (!closedByUser) {
                    send(new Message(Message.Type.PING, null, null, ""));
                    Thread.sleep(Net.PING_MILLIS);
                }
            } catch (IOException e) {
                // the receiver thread reports the lost connection
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "ping");
        ping.setDaemon(true);
        ping.start();
    }

    public synchronized void send(Message m) throws IOException {
        out.writeObject(m);
        out.reset();
        out.flush();
    }

    public void close() {
        closedByUser = true;
        try {
            if (socket != null) socket.close();
        } catch (IOException ignored) {
            // already closing
        }
    }
}
