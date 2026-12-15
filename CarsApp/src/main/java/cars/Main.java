package cars;

import java.awt.Font;
import java.util.Collections;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.plaf.FontUIResource;

/** Application entry point (desktop / Swing version). */
public class Main {

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // fall back to the default look and feel
        }
        setUiFontSize(DbConfig.getUiFontSize());

        // Swing components must be created on the Event Dispatch Thread
        SwingUtilities.invokeLater(() -> new MainWindow().setVisible(true));
    }

    /**
     * Gives every component the same font size. On Windows with display scaling (125%, 150%, ...)
     * Java can scale the system fonts twice, which makes labels, buttons and tables far too big
     * compared to the menu. An explicit size avoids that; Java still scales it once for the screen.
     */
    private static void setUiFontSize(int size) {
        for (Object key : Collections.list(UIManager.getDefaults().keys())) {
            if (key instanceof String && ((String) key).endsWith(".font")) {
                Object value = UIManager.get(key);
                if (value instanceof Font) {
                    UIManager.put(key, new FontUIResource(((Font) value).deriveFont((float) size)));
                }
            }
        }
    }
}
