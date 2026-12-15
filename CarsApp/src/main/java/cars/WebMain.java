package cars;

import java.awt.Desktop;
import java.io.IOException;
import java.net.URI;

/**
 * Starts the web version of the application.
 * After starting, open http://localhost:8080 in a browser (the port is "webPort" in db.properties).
 * Press Ctrl+C (or the red Stop button in VS Code) to stop it.
 */
public class WebMain {

    public static void main(String[] args) {
        int port = DbConfig.getWebPort();
        try {
            new WebServer(port).start();
        } catch (IOException e) {
            System.err.println("Could not start the web server on port " + port + ": " + e.getMessage());
            System.err.println("Is another program using this port? Change \"webPort\" in db.properties.");
            System.exit(1);
        }

        String url = "http://localhost:" + port + "/";
        System.out.println("Cars Manager web UI is running at " + url);
        System.out.println("Database: " + DbConfig.describe());

        // open the default browser, if the system allows it
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI.create(url));
            }
        } catch (Exception ignored) {
            // not important - the user can open the address manually
        }
    }
}
