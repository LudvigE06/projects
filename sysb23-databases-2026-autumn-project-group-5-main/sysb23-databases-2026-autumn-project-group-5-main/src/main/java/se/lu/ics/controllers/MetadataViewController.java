package se.lu.ics.controllers;

import java.util.List;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import se.lu.ics.data.DaoException;
import se.lu.ics.data.MetadataDao;
import se.lu.ics.models.ColumnMetadata;
import se.lu.ics.models.PrimaryKeyMetadata;

/**
 * Metadata tab: shows table, column and key names from the database.
 * Layout: src/main/resources/fxml/MetadataView.fxml
 */
public class MetadataViewController {

    @FXML
    private TableView<String> tableNamesTable;

    @FXML
    private TableColumn<String, String> tableNameColumn;

    @FXML
    private TableView<ColumnMetadata> columnNamesTable;

    @FXML
    private TableColumn<ColumnMetadata, String> columnTableNameColumn;

    @FXML
    private TableColumn<ColumnMetadata, String> columnNameColumn;

    @FXML
    private TableView<PrimaryKeyMetadata> primaryKeyNamesTable;

    @FXML
    private TableColumn<PrimaryKeyMetadata, String> primaryKeyTableNameColumn;

    @FXML
    private TableColumn<PrimaryKeyMetadata, String> primaryKeyNameColumn;

    @FXML
    private TableView<String> productColumnNamesTable;

    @FXML
    private TableColumn<String, String> productColumnNameColumn;

    @FXML
    private TableView<String> largestTableTable;

    @FXML
    private TableColumn<String, String> largestTableColumn;

    private MetadataDao metadataDao;

    public MetadataViewController() {
        try {
            metadataDao = new MetadataDao();
        } catch (DaoException e) {
            AlertHelper.showError("Error initializing database connection: " + e.getMessage());
        }
    }

    @FXML
    public void initialize() {
        if (metadataDao == null) {
            return;
        }

        configureColumn(tableNamesTable, tableNameColumn);
        columnTableNameColumn.setCellValueFactory(
                cellData -> new ReadOnlyStringWrapper(cellData.getValue().getTableName()));
        columnNameColumn.setCellValueFactory(
                cellData -> new ReadOnlyStringWrapper(cellData.getValue().getColumnName()));
        primaryKeyTableNameColumn.setCellValueFactory(
                cellData -> new ReadOnlyStringWrapper(cellData.getValue().getTableName()));
        primaryKeyNameColumn.setCellValueFactory(
                cellData -> new ReadOnlyStringWrapper(cellData.getValue().getColumnNames()));
        configureColumn(productColumnNamesTable, productColumnNameColumn);
        configureColumn(largestTableTable, largestTableColumn);

        try {
            loadValues(tableNamesTable, metadataDao.findTableNames());
        } catch (DaoException e) {
            AlertHelper.showError("Could not load table names: " + e.getMessage());
        }

        try {
            loadValues(columnNamesTable, metadataDao.findColumnNames());
        } catch (DaoException e) {
            AlertHelper.showError("Could not load column names: " + e.getMessage());
        }

        try {
            loadValues(primaryKeyNamesTable, metadataDao.findPrimaryKeyNames());
        } catch (DaoException e) {
            AlertHelper.showError("Could not load primary key names: " + e.getMessage());
        }

        try {
            loadValues(productColumnNamesTable, metadataDao.findProductColumnNames());
        } catch (DaoException e) {
            AlertHelper.showError("Could not load Product column names: " + e.getMessage());
        }

        refreshLargestTable();
    }

    void refreshLargestTable() {
        if (metadataDao == null) {
            return;
        }

        try {
            String largestTable = metadataDao.findLargestTable();
            loadValues(largestTableTable,
                    largestTable == null ? List.of() : List.of(largestTable));
        } catch (DaoException e) {
            AlertHelper.showError("Could not load the largest table: " + e.getMessage());
        }
    }

    private void configureColumn(TableView<String> table, TableColumn<String, String> column) {
        column.setCellValueFactory(cellData -> new ReadOnlyStringWrapper(cellData.getValue()));
    }

    private <T> void loadValues(TableView<T> table, List<T> values) {
        table.setItems(FXCollections.observableArrayList(values));
    }
}
