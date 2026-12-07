
package se.lu.ics.controllers;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Modality;
import javafx.stage.Stage;

import se.lu.ics.data.CustomerDao;
import se.lu.ics.data.DaoException;
import se.lu.ics.data.ProductDao;
import se.lu.ics.models.Customer;
import se.lu.ics.models.Product;

/**
 * Products tab: register, find, update and remove products.
 * Layout: src/main/resources/fxml/ProductView.fxml
 */
public class ProductViewController {

    private final ProductDao productDao = new ProductDao();
    private final CustomerDao customerDao = new CustomerDao();

    @FXML
    private Button addButton;

    @FXML
    private Label messageLabel;

    @FXML
    private TableView<Product> productTable;

    @FXML
    private TableColumn<Product, String> productNoColumn;

    @FXML
    private TableColumn<Product, String> productNameColumn;

    @FXML
    private TableColumn<Product, BigDecimal> productPriceColumn;

    @FXML
    private TextField searchField;

    @FXML
    private ComboBox<Customer> customerComboBox;

    @FXML
    public void initialize() {
        productNoColumn.setCellValueFactory(
                new PropertyValueFactory<>("productNo"));

        productNameColumn.setCellValueFactory(
                new PropertyValueFactory<>("productName"));

        productPriceColumn.setCellValueFactory(
                new PropertyValueFactory<>("productPrice"));

        loadProducts();
        loadCustomers();

        // Hide the error message when the user starts typing.
        searchField.textProperty().addListener(
                (observable, oldText, newText) -> hideError(messageLabel));
    }

    private void loadProducts() {
        try {
            List<Product> products = productDao.findAll();

            productTable.setItems(
                    FXCollections.observableArrayList(products));

        } catch (DaoException e) {
            e.printStackTrace();

            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Database Error");
            alert.setHeaderText("Could not load products");
            alert.setContentText("Please try again.");
            alert.showAndWait();
        }
    }

    private void loadCustomers() {
        try {
            List<Customer> customers = customerDao.findAll();

            customerComboBox.setItems(
                    FXCollections.observableArrayList(customers));

        } catch (DaoException e) {
            e.printStackTrace();
            AlertHelper.showError("Could not load customer products.");
        }
    }

    @FXML
    private void handleSearch() {
        String searchText = searchField.getText().trim();

        productTable.getItems().clear();
        // Reset the customer filter when searching for products.
        customerComboBox.getSelectionModel().clearSelection();

        if (searchText.isEmpty()) {
            showError(messageLabel, "Type a product ID or product name to search for.");
            return;
        }

        try {
            productTable.getItems().setAll(productDao.searchProducts(searchText));

        } catch (DaoException e) {
            e.printStackTrace();
            showError(messageLabel, "Could not search for products.");
        }
    }

    @FXML
    private void handleShowAll() {
        searchField.clear();
        customerComboBox.getSelectionModel().clearSelection();
        customerComboBox.setValue(null);
        loadProducts();
    }

    @FXML
    private void handleAddProduct() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/ProductDialog.fxml"));

            Parent root = loader.load();
            ProductDialogController dialogController = loader.getController();

            Stage dialogStage = new Stage();
            dialogStage.setTitle("Add Product");
            dialogStage.initModality(Modality.APPLICATION_MODAL);
            dialogStage.initOwner(addButton.getScene().getWindow());
            dialogStage.setScene(new Scene(root));
            dialogStage.setResizable(false);

            dialogStage.showAndWait();
            // Refresh the table only if the product was saved.
            if (dialogController.isSaved()) {
                loadProducts();
            }

        } catch (IOException e) {
            e.printStackTrace();
            AlertHelper.showError("Could not open product form.");
        }
    }

    @FXML
    private void handleEditProduct() {
        Product selectedProduct = productTable.getSelectionModel().getSelectedItem();

        if (selectedProduct == null) {
            AlertHelper.showError("No product selected. Please select a product to edit.");
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/ProductDialog.fxml"));

            Parent root = loader.load();

            ProductDialogController dialogController = loader.getController();
            dialogController.setProduct(selectedProduct);

            Stage dialogStage = new Stage();
            dialogStage.setTitle("Edit Product");
            dialogStage.initModality(Modality.APPLICATION_MODAL);
            dialogStage.initOwner(productTable.getScene().getWindow());
            dialogStage.setScene(new Scene(root));
            dialogStage.setResizable(false);

            dialogStage.showAndWait();

            if (dialogController.isSaved()) {
                loadProducts();
            }

        } catch (IOException e) {
            e.printStackTrace();
            AlertHelper.showError("Could not open product form.");
        }
    }

    @FXML
    private void handleDeleteProduct() {
        Product selectedProduct = productTable.getSelectionModel().getSelectedItem();

        if (selectedProduct == null) {
            AlertHelper.showError("Please select a product to delete.");
            return;
        }

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Delete Product");
        confirmation.setHeaderText("Are you sure you want to delete this product?");
        confirmation.setContentText(selectedProduct.getProductName());

        if (confirmation.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }

        try {
            productDao.delete(selectedProduct.getProductId());
            loadProducts();

        } catch (DaoException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Delete Failed");
            alert.setHeaderText("Could not delete product");
            alert.setContentText(
                    "The product may be used in an existing order.");
            alert.showAndWait();
        }
    }

    @FXML
    private void handleFilterByCustomer() {
        searchField.clear();

        Customer selectedCustomer = customerComboBox.getValue();

        if (selectedCustomer == null) {
            AlertHelper.showError("Please select a customer.");
            return;
        }

        try {
            List<Product> products = productDao.findByCustomer(
                    selectedCustomer.getCustomerId());

            productTable.setItems(
                    FXCollections.observableArrayList(products));

        } catch (DaoException e) {
            e.printStackTrace();
            AlertHelper.showError("Could not load customer products.");

        }
    }

    /**
     * Displays an error message in the specified label.
     */
    private void showError(Label label, String message) {
        label.setText("⚠ " + message);
        label.setVisible(true);
        label.setManaged(true);
    }

    /**
     * Hides the error message.
     */
    private void hideError(Label label) {
        label.setVisible(false);
        label.setManaged(false);
    }

}
