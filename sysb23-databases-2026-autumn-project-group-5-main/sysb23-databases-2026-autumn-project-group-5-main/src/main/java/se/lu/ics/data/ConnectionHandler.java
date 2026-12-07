package se.lu.ics.data;

import java.io.FileInputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.Properties;

/**
 * Creates connections to the SQL Server database.
 * The server address, username and password are read from config.properties,
 * which is NOT committed to GitHub.
 */
public class ConnectionHandler {

    public static Connection getConnection() throws DaoException {
        Properties connectionProperties = new Properties();

        try (FileInputStream stream = new FileInputStream("src/main/resources/config.properties")) {
            connectionProperties.load(stream);

            String databaseServerName = connectionProperties.getProperty("database.server.name");
            String databaseServerPort = connectionProperties.getProperty("database.server.port");
            String databaseName = connectionProperties.getProperty("database.name");
            String databaseUserName = connectionProperties.getProperty("database.user.name");
            String databaseUserPassword = connectionProperties.getProperty("database.user.password");

            String connectionUrl = "jdbc:sqlserver://"
                    + databaseServerName + ":"
                    + databaseServerPort + ";"
                    + "database=" + databaseName + ";"
                    + "user=" + databaseUserName + ";"
                    + "password=" + databaseUserPassword + ";"
                    + "encrypt=true;"
                    + "trustServerCertificate=true;";

            return DriverManager.getConnection(connectionUrl);

        } catch (Exception e) {
            throw new DaoException("Could not connect to the database", e);
        }
    }

}
