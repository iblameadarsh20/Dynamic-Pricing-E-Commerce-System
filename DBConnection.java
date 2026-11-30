import java.sql.Connection;
import java.sql.Driver;
import java.sql.SQLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.Properties;
import java.util.stream.Stream;

public class DBConnection {

    private static final String URL = System.getenv().getOrDefault(
            "DB_URL", "jdbc:mysql://localhost:3306/dynamic_pricing_db");
    private static final String USER = System.getenv().getOrDefault("DB_USER", "root");
    private static final String PASSWORD = System.getenv().getOrDefault("DB_PASSWORD", "your_mysql_password");

    public static Connection getConnection() throws SQLException {
        try {
            Path libDirectory = Path.of("lib");
            Path driverJar;
            try (Stream<Path> jars = Files.list(libDirectory)) {
                driverJar = jars
                        .filter(path -> path.getFileName().toString().startsWith("mysql-connector-j-"))
                        .filter(path -> path.getFileName().toString().endsWith(".jar"))
                        .findFirst()
                        .orElseThrow(() -> new SQLException("MySQL Connector/J JAR not found in " + libDirectory.toAbsolutePath()));
            }

            URLClassLoader loader = new URLClassLoader(
                    new URL[] { driverJar.toUri().toURL() }, DBConnection.class.getClassLoader());
            Driver driver = (Driver) Class.forName("com.mysql.cj.jdbc.Driver", true, loader)
                    .getDeclaredConstructor()
                    .newInstance();
            Properties properties = new Properties();
            properties.setProperty("user", USER);
            properties.setProperty("password", PASSWORD);
            Connection connection = driver.connect(URL, properties);
            if (connection == null) {
                throw new SQLException("MySQL driver does not accept the configured URL: " + URL);
            }
            return connection;
        } catch (SQLException e) {
            throw e;
        } catch (Exception e) {
            throw new SQLException(
                    "Could not load MySQL Connector/J from the lib folder.", e);
        }
    }
}
