package se.lu.ics.data;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.List;
import java.sql.SQLException;
import java.util.ArrayList;

import se.lu.ics.models.ColumnMetadata;
import se.lu.ics.models.PrimaryKeyMetadata;

/**
 * Reads metadata (table, column and key names) from the database.
 */
public class MetadataDao {

    public MetadataDao() throws DaoException {
        try (Connection connection = ConnectionHandler.getConnection()) {
            // Verify that the database is reachable when the DAO is initialized.
        } catch (SQLException e) {
            throw new DaoException("Could not initialize database connection", e);
        }
    }

    public List<String> findTableNames() throws DaoException {
        String query = "SELECT TABLE_NAME FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_TYPE = 'BASE TABLE' ORDER BY TABLE_NAME";
        List<String> tableNames = new ArrayList<>();

        try (Connection connection = ConnectionHandler.getConnection();
                PreparedStatement statement = connection.prepareStatement(query);
                ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                tableNames.add(resultSet.getString("TABLE_NAME"));
            }

        } catch (SQLException e) {
            throw new DaoException("Could not retrieve table names", e);
        }
        return tableNames;
    }

    public List<ColumnMetadata> findColumnNames() throws DaoException {
        String query = "SELECT TABLE_NAME, COLUMN_NAME FROM INFORMATION_SCHEMA.COLUMNS ORDER BY TABLE_NAME, ORDINAL_POSITION";
        List<ColumnMetadata> columns = new ArrayList<>();

        try (Connection connection = ConnectionHandler.getConnection();
                PreparedStatement statement = connection.prepareStatement(query);
                ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                columns.add(new ColumnMetadata(
                        resultSet.getString("TABLE_NAME"),
                        resultSet.getString("COLUMN_NAME")));
            }

        } catch (SQLException e) {
            throw new DaoException("Could not retrieve column names", e);
        }
        return columns;
    }

    public List<PrimaryKeyMetadata> findPrimaryKeyNames() throws DaoException {
        String query = """
                SELECT TABLE_NAME,
                       STRING_AGG(COLUMN_NAME, ', ') WITHIN GROUP (ORDER BY ORDINAL_POSITION) AS PK
                FROM INFORMATION_SCHEMA.KEY_COLUMN_USAGE
                WHERE OBJECTPROPERTY(OBJECT_ID(CONSTRAINT_SCHEMA + '.' + QUOTENAME(CONSTRAINT_NAME)), 'IsPrimaryKey') = 1
                GROUP BY TABLE_NAME, CONSTRAINT_NAME
                ORDER BY TABLE_NAME
                """;

        List<PrimaryKeyMetadata> primaryKeys = new ArrayList<>();

        try (Connection connection = ConnectionHandler.getConnection();
                PreparedStatement statement = connection.prepareStatement(query);
                ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                primaryKeys.add(new PrimaryKeyMetadata(
                        resultSet.getString("TABLE_NAME"),
                        resultSet.getString("PK")));
            }

        } catch (SQLException e) {
            throw new DaoException("Could not retrieve primary key names", e);
        }
        return primaryKeys;
    }

    // Get the column names of the Product table
    public List<String> findProductColumnNames() throws DaoException {
        String query = "SELECT COLUMN_NAME FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_NAME = 'Product' ORDER BY ORDINAL_POSITION";
        List<String> productColumnNames = new ArrayList<>();

        try (Connection connection = ConnectionHandler.getConnection();
                PreparedStatement statement = connection.prepareStatement(query);
                ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                productColumnNames.add(resultSet.getString("COLUMN_NAME"));
            }

        } catch (SQLException e) {
            throw new DaoException("Could not retrieve product column names", e);
        }
        return productColumnNames;
    }

    // Get name and row count of the table with the most rows
    public String findLargestTable() throws DaoException {
        String query = """
                SELECT TOP 1 t.name AS table_name, SUM(p.rows) AS row_count
                FROM sys.tables t
                JOIN sys.partitions p ON p.object_id = t.object_id
                WHERE p.index_id IN (0, 1)
                GROUP BY t.name
                ORDER BY row_count DESC
                """;
        try (Connection connection = ConnectionHandler.getConnection();
                PreparedStatement statement = connection.prepareStatement(query);
                ResultSet resultSet = statement.executeQuery()) {

            if (resultSet.next()) {
                String tableName = resultSet.getString("table_name");
                int rowCount = resultSet.getInt("row_count");
                return tableName + " (" + rowCount + " rows)";
            } else {
                return null; // No tables found
            }

        } catch (SQLException e) {
            throw new DaoException("Could not retrieve largest table", e);
        }

    }
}
