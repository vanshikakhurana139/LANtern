package lantern;

import javax.swing.*;
import java.awt.*;
import java.util.concurrent.ExecutionException;

/** Asks for username and server details, then connects in the background. */
public class LoginFrame extends JFrame {
    private final JTextField nameField = new JTextField(14);
    private final JTextField hostField = new JTextField("127.0.0.1", 14);
    private final JTextField portField = new JTextField(String.valueOf(Net.DEFAULT_PORT), 14);
    private final JButton connect = Theme.button("Connect");

    public LoginFrame() {
        super("LANtern - Join Chat");
        Theme.applyIcon(this);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 12));
        form.setOpaque(false);
        form.add(new JLabel("Username"));
        form.add(nameField);
        form.add(new JLabel("Server IP"));
        form.add(hostField);
        form.add(new JLabel("Port"));
        form.add(portField);

        JPanel panel = new JPanel(new BorderLayout(0, 18));
        panel.setBackground(Theme.PAPER);
        panel.setBorder(BorderFactory.createEmptyBorder(20, 30, 24, 30));
        panel.add(Theme.logoLabel(48, "Join the chat"), BorderLayout.NORTH);
        panel.add(form, BorderLayout.CENTER);
        panel.add(connect, BorderLayout.SOUTH);
        setContentPane(panel);

        connect.addActionListener(e -> doConnect());
        getRootPane().setDefaultButton(connect);
        pack();
        setLocationByPlatform(true);
    }

    private void doConnect() {
        String name = nameField.getText().trim();
        String host = hostField.getText().trim();
        if (!Net.isValidName(name)) {
            Theme.error(this, "Username: 2-15 letters, digits or _ (not 'Everyone' or 'Server').");
            return;
        }
        if (host.isEmpty()) {
            Theme.error(this, "Enter the server IP address.");
            return;
        }
        int port;
        try {
            port = Net.parsePort(portField.getText());
        } catch (IllegalArgumentException e) {
            Theme.error(this, e.getMessage());
            return;
        }
        connect.setEnabled(false);
        connect.setText("Connecting...");

        // SwingWorker keeps the window responsive while connecting
        new SwingWorker<ChatClient, Void>() {
            @Override
            protected ChatClient doInBackground() throws Exception {
                ChatClient client = new ChatClient();
                client.connect(host, port, name);
                return client;
            }

            @Override
            protected void done() {
                try {
                    ChatFrame chat = new ChatFrame(get(), name);
                    chat.setDefaultCloseOperation(getDefaultCloseOperation());
                    chat.setVisible(true);
                    dispose();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    Theme.error(LoginFrame.this, "Could not connect:\n" + e.getCause().getMessage()
                            + "\n\nCheck that the server is started, the IP is correct and the firewall allows it.");
                    connect.setEnabled(true);
                    connect.setText("Connect");
                }
            }
        }.execute();
    }
}
