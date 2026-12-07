package se.lu.ics.models;

public class PrimaryKeyMetadata {
    private final String tableName;
    private final String columnNames;

    public PrimaryKeyMetadata(String tableName, String columnNames) {
        this.tableName = tableName;
        this.columnNames = columnNames;
    }

    public String getTableName() {
        return tableName;
    }

    public String getColumnNames() {
        return columnNames;
    }
}
