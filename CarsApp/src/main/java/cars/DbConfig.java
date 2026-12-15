package cars;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Holds the database connection settings.
 * Values are read from "db.properties" (in the project folder); if the file
 * is missing, the defaults below are used.
 */
public final class DbConfig {

    private static final String CONFIG_FILE = "db.properties";

    private static final Properties props = load();

    private DbConfig() {
    }

    private static Properties load() {
        Properties p = new Properties();
        // defaults
        p.setProperty("server", "localhost");
        p.setProperty("port", "1433");
        p.setProperty("database", "CarsDB");
        p.setProperty("user", "sa");
        p.setProperty("password", "");

        try (InputStream in = new FileInputStream(CONFIG_FILE)) {
            p.load(in);
        } catch (IOException e) {
            System.err.println("Could not read " + CONFIG_FILE + " - using default settings.");
        }
        return p;
    }

    /** JDBC URL (credentials are passed separately, so special characters are safe). */
    public static String getUrl() {
        String server = props.getProperty("server").trim();
        String port = props.getProperty("port", "").trim();

        StringBuilder url = new StringBuilder("jdbc:sqlserver://").append(server);
        if (!port.isEmpty()) {
            url.append(':').append(port);
        }
        url.append(";DatabaseName=").append(props.getProperty("database").trim());
        url.append(";encrypt=true;trustServerCertificate=true;loginTimeout=5");
        if (isIntegratedSecurity()) {
            url.append(";integratedSecurity=true");
        }
        return url.toString();
    }

    /**
     * true  = Windows authentication (like "Integrated Security=True" in .NET);
     *         needs mssql-jdbc_auth-*.dll on the PATH, see README.
     * false = SQL Server authentication with user/password.
     */
    public static boolean isIntegratedSecurity() {
        return Boolean.parseBoolean(props.getProperty("integratedSecurity", "false").trim());
    }

    public static String getUser() {
        return props.getProperty("user").trim();
    }

    public static String getPassword() {
        return props.getProperty("password");
    }

    /** Font size of the Swing window (key "uiFontSize", default 12, allowed 8-24). */
    public static int getUiFontSize() {
        try {
            int size = Integer.parseInt(props.getProperty("uiFontSize", "12").trim());
            return Math.max(8, Math.min(24, size));
        } catch (NumberFormatException e) {
            return 12;
        }
    }

    /** Port of the built-in web server (WebMain), key "webPort", default 8080. */
    public static int getWebPort() {
        try {
            return Integer.parseInt(props.getProperty("webPort", "8080").trim());
        } catch (NumberFormatException e) {
            return 8080;
        }
    }

    /** Short description for the status bar (no password!). */
    public static String describe() {
        return props.getProperty("server").trim() + " / " + props.getProperty("database").trim();
    }
}
