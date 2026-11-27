package lantern;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.function.Consumer;

/** Central server. Every message goes through here. Each client gets its own threads. */
public class ChatServer {
    private final Consumer<String> log;
    private final Map<String, ClientHandler> clients = new ConcurrentHashMap<>(); // key: lower-case name
    private final Set<Socket> sockets = ConcurrentHashMap.newKeySet();
    private ServerSocket serverSocket;
    private ScheduledExecutorService heartbeat;

    public ChatServer(Consumer<String> log) {
        this.log = log;
    }

    public void start(int port) throws IOException {
        serverSocket = new ServerSocket(port);
        new Thread(this::acceptLoop, "accept").start();
        heartbeat = Executors.newSingleThreadScheduledExecutor();
        heartbeat.scheduleAtFixedRate(() -> broadcast(new Message(Message.Type.PING, "Server", null, "")),
                Net.PING_MILLIS, Net.PING_MILLIS, TimeUnit.MILLISECONDS);
        log.accept("Server started on port " + port);
    }

    private void acceptLoop() {
        while (!serverSocket.isClosed()) {
            try {
                Socket socket = serverSocket.accept();
                sockets.add(socket);
                new Thread(new ClientHandler(socket), "client").start();
            } catch (IOException e) {
                if (!serverSocket.isClosed()) log.accept("Accept failed: " + e.getMessage());
            }
        }
    }

    public void stop() {
        if (heartbeat != null) heartbeat.shutdownNow();
        try {
            if (serverSocket != null) serverSocket.close();
        } catch (IOException e) {
            log.accept("Error while stopping: " + e.getMessage());
        }
        for (Socket s : sockets) close(s);
        log.accept("Server stopped");
    }

    private static void close(Socket s) {
        try {
            s.close();
        } catch (IOException ignored) {
            // nothing useful can be done
        }
    }

    private void broadcast(Message m) {
        for (ClientHandler c : clients.values()) c.send(m);
    }

    private synchronized void sendUserList() {
        List<String> names = new ArrayList<>();
        for (ClientHandler c : clients.values()) names.add(c.name);
        Collections.sort(names, String.CASE_INSENSITIVE_ORDER);
        broadcast(Message.userList(names));
    }

    private class ClientHandler implements Runnable {
        private final Socket socket;
        private final BlockingQueue<Message> outbox = new LinkedBlockingQueue<>(500);
        private String name;

        ClientHandler(Socket socket) {
            this.socket = socket;
        }

        /** Queues a message; a separate writer thread sends it, so one slow client cannot block others. */
        void send(Message m) {
            if (!outbox.offer(m)) close(socket);
        }

        @Override
        public void run() {
            Thread writer = null;
            boolean joined = false;
            try {
                socket.setSoTimeout(10000); // a client must log in within 10 seconds
                ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
                out.flush();
                ObjectInputStream in = Net.safeInput(socket.getInputStream());
                Message login = (Message) in.readObject();
                name = login.getFrom();

                String problem = null;
                if (login.getType() != Message.Type.LOGIN || !Net.isValidName(name)) {
                    problem = "Invalid username.";
                } else if (clients.putIfAbsent(name.toLowerCase(), this) != null) {
                    problem = "Username '" + name + "' is already taken.";
                }
                if (problem != null) {
                    out.writeObject(new Message(Message.Type.LOGIN_FAIL, "Server", name, problem));
                    out.flush();
                    return;
                }
                joined = true;
                socket.setSoTimeout(Net.TIMEOUT_MILLIS);
                out.writeObject(new Message(Message.Type.LOGIN_OK, "Server", name, "Connected"));
                out.flush();

                writer = new Thread(() -> writeLoop(out), "writer-" + name);
                writer.start();
                log.accept(name + " joined from " + socket.getInetAddress().getHostAddress());
                broadcast(new Message(Message.Type.SYSTEM, "Server", null, name + " joined the chat"));
                sendUserList();

                while (true) route((Message) in.readObject());
            } catch (IOException e) {
                // normal when a client closes or the network drops
            } catch (ClassNotFoundException | ClassCastException e) {
                log.accept("Rejected unknown data: " + e.getMessage());
            } finally {
                close(socket);
                sockets.remove(socket);
                if (writer != null) writer.interrupt();
                if (joined) {
                    clients.remove(name.toLowerCase(), this);
                    log.accept(name + " left");
                    broadcast(new Message(Message.Type.SYSTEM, "Server", null, name + " left the chat"));
                    sendUserList();
                }
            }
        }

        private void writeLoop(ObjectOutputStream out) {
            try {
                while (true) {
                    out.writeObject(outbox.take());
                    out.reset();
                    out.flush();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (IOException e) {
                close(socket);
            }
        }

        /** The server rebuilds each message, so the sender name and time cannot be faked. */
        private void route(Message m) {
            String text = m.getText();
            if (text == null || text.isBlank() || text.length() > Net.MAX_TEXT) return;
            if (m.getType() == Message.Type.BROADCAST) {
                broadcast(new Message(Message.Type.BROADCAST, name, Net.EVERYONE, text));
            } else if (m.getType() == Message.Type.PRIVATE && m.getTo() != null) {
                ClientHandler target = clients.get(m.getTo().toLowerCase());
                if (target == null) {
                    send(new Message(Message.Type.SYSTEM, "Server", null, m.getTo() + " is offline. Message not delivered."));
                    return;
                }
                Message copy = new Message(Message.Type.PRIVATE, name, target.name, text);
                target.send(copy);
                if (target != this) send(copy);
            }
        }
    }
}
