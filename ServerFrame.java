package lantern;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;

/** Window that runs the server and shows its IP address and activity. */
public class ServerFrame extends JFrame {
    private final JTextArea logArea = new JTextArea();
    private final JTextField portField = new JTextField(String.valueOf(Net.DEFAULT_PORT), 6);
    private final JButton toggle = Theme.button("Start");
    private ChatServer server;

    public ServerFrame() {
        super("LANtern Server");
        Theme.applyIcon(this);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (server != null) server.stop();
            }
        });

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        top.add(Theme.logoLabel(36, "Server"));
        top.add(new JLabel("Port:"));
        top.add(portField);
        top.add(toggle);
        toggle.addActionListener(e -> toggleServer());

        JTextArea ips = new JTextArea("Other computers must type one of these as 'Server IP':\n" + localAddresses());
        ips.setEditable(false);
        ips.setFont(Theme.BOLD);
        ips.setBackground(new Color(255, 237, 184));
        ips.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JPanel north = new JPanel(new BorderLayout());
        north.add(top, BorderLayout.NORTH);
        north.add(ips, BorderLayout.SOUTH);

        JButton chat = Theme.button("Open a chat window on this computer");
        chat.addActionListener(e -> {
            LoginFrame login = new LoginFrame();
            login.setDefaultCloseOperation(DISPOSE_ON_CLOSE); // closing it must not stop the server
            login.setVisible(true);
        });

        logArea.setEditable(false);
        logArea.setFont(Theme.BODY);
        add(north, BorderLayout.NORTH);
        add(new JScrollPane(logArea), BorderLayout.CENTER);
        add(chat, BorderLayout.SOUTH);
        setSize(520, 440);
        setLocationByPlatform(true);
    }

    private void toggleServer() {
        if (server != null) {
            server.stop();
            server = null;
            toggle.setText("Start");
            portField.setEnabled(true);
            return;
        }
        try {
            int port = Net.parsePort(portField.getText());
            ChatServer s = new ChatServer(this::log);
            s.start(port);
            server = s;
            toggle.setText("Stop");
            portField.setEnabled(false);
        } catch (IllegalArgumentException e) {
            Theme.error(this, e.getMessage());
        } catch (IOException e) {
            Theme.error(this, "Could not start the server. Is the port already in use?\n" + e.getMessage());
        }
    }

    private void log(String line) {
        SwingUtilities.invokeLater(() -> logArea.append(
                LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")) + "  " + line + "\n"));
    }

    private static String localAddresses() {
        StringBuilder sb = new StringBuilder();
        try {
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!ni.isUp() || ni.isLoopback()) continue;
                for (InetAddress a : Collections.list(ni.getInetAddresses())) {
                    if (a instanceof Inet4Address) {
                        sb.append("  ").append(a.getHostAddress()).append("   (").append(ni.getDisplayName()).append(")\n");
                    }
                }
            }
        } catch (SocketException e) {
            return "  Could not read network details. Run 'ipconfig' in Command Prompt.";
        }
        return sb.length() == 0 ? "  No network found. On this computer only, use 127.0.0.1" : sb.toString().stripTrailing();
    }
}
