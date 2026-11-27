package lantern;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Keeps every conversation and saves it to a file using serialization. */
public class ChatHistory {
    private final Path file;
    private final Map<String, ArrayList<Message>> chats = new LinkedHashMap<>();

    public ChatHistory(String username) {
        this(Path.of(System.getProperty("user.home"), "LANtern", "history"), username);
    }

    public ChatHistory(Path folder, String username) {
        // "u_" prefix avoids reserved Windows file names such as CON or NUL
        file = folder.resolve("u_" + username.toLowerCase() + ".dat");
    }

    @SuppressWarnings("unchecked")
    public void load() throws IOException {
        if (!Files.exists(file)) return;
        try (ObjectInputStream in = Net.safeInput(Files.newInputStream(file))) {
            chats.putAll((Map<String, ArrayList<Message>>) in.readObject());
        } catch (ClassNotFoundException | ClassCastException e) {
            throw new IOException("History file is damaged.", e);
        }
    }

    public void save() throws IOException {
        Files.createDirectories(file.getParent());
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(temp))) {
            out.writeObject(new LinkedHashMap<>(chats));
        }
        Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
    }

    public void add(String chat, Message m) {
        ArrayList<Message> list = chats.computeIfAbsent(chat.toLowerCase(), k -> new ArrayList<>());
        list.add(m);
        if (list.size() > 500) list.remove(0);
    }

    public List<Message> get(String chat) {
        return chats.getOrDefault(chat.toLowerCase(), new ArrayList<>());
    }

    /** Names of the people this user has private history with. */
    public List<String> partners(String self) {
        List<String> names = new ArrayList<>();
        for (Map.Entry<String, ArrayList<Message>> e : chats.entrySet()) {
            if (e.getKey().equalsIgnoreCase(Net.EVERYONE) || e.getValue().isEmpty()) continue;
            Message m = e.getValue().get(0);
            names.add(m.getFrom().equalsIgnoreCase(self) ? m.getTo() : m.getFrom());
        }
        return names;
    }

    public void clear(String chat) {
        chats.remove(chat.toLowerCase());
    }
}
