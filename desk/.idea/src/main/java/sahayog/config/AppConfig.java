package sahayog.config;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/** Reads config.properties from the folder the app is started in. */
public class AppConfig {
    private static final Properties props = new Properties();

    static {
        // defaults, used when the file is missing
        props.setProperty("db.url", "jdbc:mysql://127.0.0.1:3306/sahayog");
        props.setProperty("db.user", "root");
        props.setProperty("db.password", "");
        props.setProperty("api.base", "http://127.0.0.1:8000");
        props.setProperty("api.key", "dev-sahayog-key-change-me");
        props.setProperty("queue.refresh", "30");

        try (InputStream in = new FileInputStream("config.properties")) {
            props.load(in);
        } catch (IOException e) {
            System.out.println("config.properties not found, using default settings");
        }
    }

    private AppConfig() {
    }

    public static String get(String key) {
        return props.getProperty(key);
    }

    public static int getInt(String key) {
        try {
            return Integer.parseInt(props.getProperty(key).trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
