package lantern;

import javax.swing.*;
import java.awt.*;

/** Start screen: choose to host a server or join a chat. */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception e) {
                System.err.println("Using default look: " + e.getMessage());
            }
            showStart();
        });
    }

    static void showStart() {
        JFrame frame = new JFrame("LANtern");
        Theme.applyIcon(frame);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JPanel panel = new JPanel(new GridLayout(0, 1, 0, 14));
        panel.setBackground(Theme.PAPER);
        panel.setBorder(BorderFactory.createEmptyBorder(28, 48, 32, 48));
        JLabel logo = Theme.logoLabel(72, "LANtern");
        logo.setHorizontalAlignment(SwingConstants.CENTER);
        JLabel tag = new JLabel("Chat across your local network", SwingConstants.CENTER);
        tag.setFont(Theme.BODY);

        JButton host = Theme.button("Start Server");
        host.addActionListener(e -> {
            new ServerFrame().setVisible(true);
            frame.dispose();
        });
        JButton join = Theme.button("Join Chat");
        join.addActionListener(e -> {
            new LoginFrame().setVisible(true);
            frame.dispose();
        });

        panel.add(logo);
        panel.add(tag);
        panel.add(host);
        panel.add(join);
        frame.setContentPane(panel);
        frame.setSize(400, 360);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }
}
