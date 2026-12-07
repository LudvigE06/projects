package se.lu.ics.models;

public class ColumnMetadata {
    private final String tableName;
    private final String columnName;

    public ColumnMetadata(String tableName, String columnName) {
        this.tableName = tableName;
        this.columnName = columnName;
    }

    public String getTableName() {
        return tableName;
    }

    public String getColumnName() {
        return columnName;
    }
}
