package se.lu.ics.controllers;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import java.awt.Desktop;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Controller for the main window: a menu bar and one tab per area.
 * Each tab has its own FXML file and controller
 */
public class MainViewController {

    @FXML
    private TabPane mainTabPane;

    @FXML
    private Tab metadataTab;

    @FXML
    private CustomerViewController customerViewController;

    @FXML
    private ProductViewController productViewController;

    @FXML
    private OrderViewController orderViewController;

    @FXML
    private MetadataViewController metadataViewController;

    @FXML
    public void initialize() {
        mainTabPane.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldTab, selectedTab) -> {
                    if (selectedTab == metadataTab && metadataViewController != null) {
                        metadataViewController.refreshLargestTable();
                    }
                });
    }

    // Open the Excel file
    @FXML
    public void handleMenuItemOpenExcelAction(ActionEvent event) {
        try (InputStream in = getClass().getResourceAsStream("/excel/Marvix_excel.xlsx")) {
            if (in == null) {
                throw new IOException("Excelfile is not found in resources.");
            }

            Path tempFile = Files.createTempFile("MarvixData-", ".xlsx");
            Files.copy(in, tempFile, StandardCopyOption.REPLACE_EXISTING);
            tempFile.toFile().deleteOnExit();

            Desktop.getDesktop().open(tempFile.toFile());
        } catch (IOException e) {
            AlertHelper.showError("Could not open Excel file: " + e.getMessage());
        }

    }
}
