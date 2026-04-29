import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.Properties;

class DatabaseManager {
    private static final String CONFIG_FILE = "db.properties";
    private static final String DATABASE_NAME = "smart_irrigation";
    private static boolean initialized = false;

    private DatabaseManager() {
    }

    public static void initialize() {
        if (initialized) {
            return;
        }

        DatabaseConfig config = loadConfig();
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException ex) {
            System.out.println("Database driver missing: add lib/mysql-connector-j-9.6.0.jar to the runtime classpath.");
            return;
        }

        try (Connection connection = DriverManager.getConnection(config.serverUrl(), config.user(), config.password());
             Statement statement = connection.createStatement()) {

            statement.executeUpdate("CREATE DATABASE IF NOT EXISTS " + DATABASE_NAME);
            statement.executeUpdate("USE " + DATABASE_NAME);
            statement.executeUpdate("""
                CREATE TABLE IF NOT EXISTS irrigation_logs (
                    id INT AUTO_INCREMENT PRIMARY KEY,
                    log_time DATETIME NOT NULL,
                    moisture DOUBLE NOT NULL,
                    temperature DOUBLE NOT NULL,
                    rain_expected BOOLEAN NOT NULL,
                    decision VARCHAR(255) NOT NULL,
                    pump_status VARCHAR(50) NOT NULL,
                    mode VARCHAR(50) NOT NULL
                )
            """);
            initialized = true;
        } catch (SQLException ex) {
            System.out.println("Database setup skipped: " + ex.getMessage());
        }
    }

    public static void saveIrrigationLog(SensorData data, String decision, String pumpStatus, String mode) {
        initialize();
        if (!initialized) {
            return;
        }

        DatabaseConfig config = loadConfig();
        String sql = """
            INSERT INTO irrigation_logs
            (log_time, moisture, temperature, rain_expected, decision, pump_status, mode)
            VALUES (?, ?, ?, ?, ?, ?, ?)
        """;

        try (Connection connection = DriverManager.getConnection(config.databaseUrl(), config.user(), config.password());
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setObject(1, LocalDateTime.now());
            statement.setDouble(2, data.getMoisture());
            statement.setDouble(3, data.getTemperature());
            statement.setBoolean(4, data.isRainExpected());
            statement.setString(5, decision);
            statement.setString(6, pumpStatus);
            statement.setString(7, mode);
            statement.executeUpdate();
        } catch (SQLException ex) {
            System.out.println("Database log skipped: " + ex.getMessage());
        }
    }

    private static DatabaseConfig loadConfig() {
        Properties properties = new Properties();
        Path path = Path.of(CONFIG_FILE);
        if (Files.exists(path)) {
            try (var reader = Files.newBufferedReader(path)) {
                properties.load(reader);
            } catch (IOException ex) {
                System.out.println("Could not read db.properties: " + ex.getMessage());
            }
        }

        String host = properties.getProperty("db.host", "localhost");
        String port = properties.getProperty("db.port", "3306");
        String user = properties.getProperty("db.user", "root");
        String password = properties.getProperty("db.password", "");
        String options = "useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata";

        String serverUrl = "jdbc:mysql://" + host + ":" + port + "/?" + options;
        String databaseUrl = "jdbc:mysql://" + host + ":" + port + "/" + DATABASE_NAME + "?" + options;
        return new DatabaseConfig(serverUrl, databaseUrl, user, password);
    }

    private record DatabaseConfig(String serverUrl, String databaseUrl, String user, String password) {
    }
}
