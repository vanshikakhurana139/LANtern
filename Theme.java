package lantern;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.net.URL;

/** Colours, fonts, logo and small UI helpers. */
public final class Theme {
    public static final Color NAVY = new Color(23, 32, 56);
    public static final Color AMBER = new Color(255, 183, 3);
    public static final Color PAPER = new Color(250, 248, 243);
    public static final Font BODY = new Font("Segoe UI", Font.PLAIN, 14);
    public static final Font BOLD = BODY.deriveFont(Font.BOLD);
    private static final Image LOGO = loadLogo();

    private Theme() { }

    private static Image loadLogo() {
        URL url = Theme.class.getResource("/logo.png");
        try {
            return url == null ? null : ImageIO.read(url);
        } catch (IOException e) {
            return null; // the app still works without the picture
        }
    }

    public static void applyIcon(JFrame frame) {
        if (LOGO != null) frame.setIconImage(LOGO);
    }

    public static JLabel logoLabel(int size, String text) {
        JLabel label = new JLabel(text);
        if (LOGO != null) label.setIcon(new ImageIcon(LOGO.getScaledInstance(size, size, Image.SCALE_SMOOTH)));
        label.setFont(BOLD.deriveFont(size > 60 ? 28f : 18f));
        label.setIconTextGap(12);
        return label;
    }

    public static JButton button(String text) {
        JButton b = new JButton(text);
        b.setFont(BOLD);
        b.setBackground(AMBER);
        b.setForeground(NAVY);
        b.setOpaque(true);
        b.setBorder(BorderFactory.createEmptyBorder(9, 18, 9, 18));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    public static void error(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "LANtern", JOptionPane.ERROR_MESSAGE);
    }
}
