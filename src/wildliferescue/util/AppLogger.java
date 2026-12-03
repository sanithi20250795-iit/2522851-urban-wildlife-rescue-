package wildliferescue.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/** Central logging set-up: writes to logs/wildlife-rescue.log (not to the console, so the UI stays clean). */
public final class AppLogger {
    private static final String ROOT = "wildlife";
    private static boolean configured = false;

    private AppLogger() { }

    public static synchronized Logger get(Class<?> type) {
        if (!configured) configure();
        return Logger.getLogger(ROOT + "." + type.getSimpleName());
    }

    private static void configure() {
        configured = true;
        Logger root = Logger.getLogger(ROOT);
        root.setUseParentHandlers(false);
        root.setLevel(Level.INFO);
        try {
            Files.createDirectories(Paths.get("logs"));
            FileHandler handler = new FileHandler("logs/wildlife-rescue.log", true);
            handler.setFormatter(new SimpleFormatter());
            root.addHandler(handler);
        } catch (IOException | SecurityException e) {
            root.setUseParentHandlers(true); // fall back to console logging
            root.warning("Could not open log file, logging to console: " + e.getMessage());
        }
    }
}
