package lantern;

import javax.swing.*;
import javax.swing.text.BadLocationException;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Main chat window: online users on the left, conversation on the right. */
public class ChatFrame extends JFrame implements ChatClient.Listener {
    private final ChatClient client;
    private final String username;
    private final ChatHistory history;
    private final DefaultListModel<String> userModel = new DefaultListModel<>();
    private final JList<String> userList = new JList<>(userModel);
    private final Map<String, Integer> unread = new HashMap<>();
    private final JTextPane chatPane = new JTextPane();
    private final JTextField input = new JTextField();
    private final JButton sendButton = Theme.button("Send");
    private final JLabel title = new JLabel();
    private String current = Net.EVERYONE;
    private boolean refreshing;
    private boolean disconnected;
    private List<String> online = new ArrayList<>();

    public ChatFrame(ChatClient client, String username) {
        super("LANtern - " + username);
        this.client = client;
        this.username = username;
        this.history = new ChatHistory(username);
        Theme.applyIcon(this);
        buildUi();
        try {
            history.load();
        } catch (IOException e) {
            Theme.error(this, "Old chat history could not be loaded: " + e.getMessage());
        }
        refreshList();
        showChat();
        client.listen(this);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                client.close();
            }
        });
    }

    private void buildUi() {
        userList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        userList.setBackground(Theme.NAVY);
        userList.setForeground(Color.WHITE);
        userList.setSelectionBackground(Theme.AMBER);
        userList.setSelectionForeground(Theme.NAVY);
        userList.setFont(Theme.BOLD);
        userList.setFixedCellHeight(34);
        userList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int i, boolean sel, boolean focus) {
                super.getListCellRendererComponent(list, value, i, sel, focus);
                int n = unread.getOrDefault(value.toString(), 0);
                String label = value.equals(username) ? value + " (you)" : value.toString();
                if (!value.equals(Net.EVERYONE) && !online.contains(value.toString())) label += " (offline)";
                setText("  " + label + (n > 0 ? "   [" + n + " new]" : ""));
                return this;
            }
        });
        userList.addListSelectionListener(e -> {
            String selected = userList.getSelectedValue();
            if (!refreshing && !e.getValueIsAdjusting() && selected != null) {
                current = selected;
                unread.remove(current);
                userList.repaint();
                showChat();
            }
        });

        JScrollPane side = new JScrollPane(userList);
        side.setPreferredSize(new Dimension(200, 0));
        side.setBorder(null);
        side.getViewport().setBackground(Theme.NAVY);
        JLabel online = Theme.logoLabel(30, "LANtern");
        online.setForeground(Color.WHITE);
        online.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        JPanel left = new JPanel(new BorderLayout());
        left.setBackground(Theme.NAVY);
        left.add(online, BorderLayout.NORTH);
        left.add(side, BorderLayout.CENTER);

        title.setFont(Theme.BOLD.deriveFont(17f));
        JButton clear = new JButton("Clear history");
        clear.addActionListener(e -> {
            if (JOptionPane.showConfirmDialog(this, "Delete the saved history of this chat?", "LANtern",
                    JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                history.clear(current);
                saveHistory();
                refreshList();
                showChat();
            }
        });
        JPanel header = new JPanel(new BorderLayout());
        header.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        header.add(title, BorderLayout.WEST);
        header.add(clear, BorderLayout.EAST);

        chatPane.setEditable(false);
        chatPane.setBackground(Theme.PAPER);
        chatPane.setMargin(new Insets(10, 14, 10, 14));
        input.setFont(Theme.BODY);
        input.addActionListener(e -> sendMessage());
        sendButton.addActionListener(e -> sendMessage());
        JPanel bottom = new JPanel(new BorderLayout(8, 0));
        bottom.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        bottom.add(input, BorderLayout.CENTER);
        bottom.add(sendButton, BorderLayout.EAST);

        JPanel right = new JPanel(new BorderLayout());
        right.add(header, BorderLayout.NORTH);
        right.add(new JScrollPane(chatPane), BorderLayout.CENTER);
        right.add(bottom, BorderLayout.SOUTH);

        add(left, BorderLayout.WEST);
        add(right, BorderLayout.CENTER);
        setSize(780, 520);
        setLocationByPlatform(true);
    }

    private void sendMessage() {
        String text = input.getText().trim();
        if (text.isEmpty()) return;
        if (text.length() > Net.MAX_TEXT) {
            Theme.error(this, "Message is too long (maximum " + Net.MAX_TEXT + " characters).");
            return;
        }
        if (!current.equals(Net.EVERYONE) && !online.contains(current)) {
            Theme.error(this, current + " is offline.");
            return;
        }
        Message.Type type = current.equals(Net.EVERYONE) ? Message.Type.BROADCAST : Message.Type.PRIVATE;
        try {
            client.send(new Message(type, username, current, text));
            input.setText("");
        } catch (IOException e) {
            Theme.error(this, "Message not sent: " + e.getMessage());
        }
    }

    // Network thread -> Swing thread
    @Override
    public void onMessage(Message m) {
        SwingUtilities.invokeLater(() -> handle(m));
    }

    @Override
    public void onDisconnected() {
        SwingUtilities.invokeLater(() -> {
            input.setEnabled(false);
            sendButton.setEnabled(false);
            disconnected = true;
            online = new ArrayList<>();
            refreshList();
            Theme.error(this, "Connection to the server was lost.\nClose this window and join again.");
        });
    }

    private void handle(Message m) {
        switch (m.getType()) {
            case USER_LIST -> updateUsers(m);
            case SYSTEM -> append("- " + m.getText() + " (" + m.formattedTime() + ") -\n", Color.GRAY, false);
            case BROADCAST -> store(Net.EVERYONE, m);
            case PRIVATE -> store(m.getFrom().equals(username) ? m.getTo() : m.getFrom(), m);
            default -> { }
        }
    }

    private void store(String chat, Message m) {
        history.add(chat, m);
        saveHistory();
        if (chat.equalsIgnoreCase(current)) {
            show(m);
        } else {
            unread.merge(chat, 1, Integer::sum);
            userList.repaint();
        }
    }

    private void saveHistory() {
        try {
            history.save();
        } catch (IOException e) {
            append("Could not save history: " + e.getMessage() + "\n", Color.RED, false);
        }
    }

    private void updateUsers(Message m) {
        online = new ArrayList<>(m.getUsers());
        refreshList();
    }

    /** Online users first, then offline people whose old chat can still be opened. */
    private void refreshList() {
        List<String> names = new ArrayList<>();
        names.add(Net.EVERYONE);
        names.addAll(online);
        for (String partner : history.partners(username)) {
            if (names.stream().noneMatch(partner::equalsIgnoreCase)) names.add(partner);
        }
        // a person who rejoins may type the name with different capital letters
        names.stream().filter(current::equalsIgnoreCase).findFirst().ifPresent(n -> current = n);
        if (!names.contains(current)) current = Net.EVERYONE;
        refreshing = true;
        userModel.clear();
        names.forEach(userModel::addElement);
        userList.setSelectedValue(current, true);
        refreshing = false;
        updateTitle();
    }

    private void updateTitle() {
        String state = disconnected ? "Disconnected - " : "";
        if (current.equals(Net.EVERYONE)) {
            title.setText(state + "Group chat - " + online.size() + " online");
        } else {
            title.setText(state + "Private chat with " + current + (online.contains(current) ? "" : " (offline)"));
        }
    }

    private void showChat() {
        chatPane.setText("");
        updateTitle();
        history.get(current).forEach(this::show);
    }

    private void show(Message m) {
        boolean mine = m.getFrom().equals(username);
        append((mine ? "You" : m.getFrom()) + "   " + m.formattedTime() + "\n",
                mine ? new Color(176, 112, 0) : new Color(40, 80, 160), true);
        append(m.getText() + "\n\n", Theme.NAVY, false);
    }

    private void append(String text, Color color, boolean bold) {
        SimpleAttributeSet style = new SimpleAttributeSet();
        StyleConstants.setForeground(style, color);
        StyleConstants.setBold(style, bold);
        StyleConstants.setFontFamily(style, Theme.BODY.getFamily());
        StyleConstants.setFontSize(style, 14);
        StyledDocument doc = chatPane.getStyledDocument();
        try {
            doc.insertString(doc.getLength(), text, style);
            chatPane.setCaretPosition(doc.getLength());
        } catch (BadLocationException e) {
            throw new IllegalStateException(e);
        }
    }
}
