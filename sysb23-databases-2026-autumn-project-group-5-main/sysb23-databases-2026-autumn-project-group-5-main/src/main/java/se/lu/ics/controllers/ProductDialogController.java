
package se.lu.ics.controllers;

import java.math.BigDecimal;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import javafx.stage.Window;
import se.lu.ics.data.DaoException;
import se.lu.ics.data.ProductDao;
import se.lu.ics.models.Product;

/**
 * Handles adding and editing products in the product dialog.
 */
public class ProductDialogController {

    @FXML
    private Label dialogTitle;

    @FXML
    private TextField productNoField;

    @FXML
    private TextField productNameField;

    @FXML
    private TextField priceField;

    @FXML
    private Button saveButton;

    @FXML
    private Label errorLabel;

    @FXML
    private Label productNoErrorLabel;

    @FXML
    private Label productNameErrorLabel;

    @FXML
    private Label priceErrorLabel;

    @FXML
    private Button cancelButton;

    private Product selectedProduct;
    private final ProductDao productDao = new ProductDao();
    private boolean saved = false;

    /**
     * Hides field-specific error messages when the user changes the input.
     */
    @FXML
    private void initialize() {
        productNoField.textProperty().addListener(
                (observable, oldText, newText) -> hideError(productNoErrorLabel));

        productNameField.textProperty().addListener(
                (observable, oldText, newText) -> hideError(productNameErrorLabel));

        priceField.textProperty().addListener(
                (observable, oldText, newText) -> hideError(priceErrorLabel));
    }

    /**
     * Returns whether the product was successfully saved.
     *
     * @return true if the product was saved, otherwise false
     */
    boolean isSaved() {
        return saved;
    }

    /**
     * Populates the dialog with an existing product for editing.
     *
     * @param product the product to edit
     */
    public void setProduct(Product product) {
        this.selectedProduct = product;

        dialogTitle.setText("Edit Product");
        saveButton.setText("Save Changes");

        productNoField.setText(product.getProductNo());
        productNameField.setText(product.getProductName());
        priceField.setText(product.getProductPrice().toString());
    }

    @FXML
    private void handleSave() {
        hideAllErrors();

        String productNo = productNoField.getText().trim();
        String productName = productNameField.getText().trim();

        // Validate all required fields before attempting to save.
        boolean hasError = false;

        if (productNo.isEmpty()) {
            showError(productNoErrorLabel, "Please enter a product ID.");
            hasError = true;

        } else if (productNo.length() > 11) {
            showError(productNoErrorLabel, "Product ID cannot exceed 11 characters.");
            hasError = true;
        }

        if (productName.isEmpty()) {
            showError(productNameErrorLabel, "Please enter a product name.");
            hasError = true;
        }

        if (priceField.getText().trim().isEmpty()) {
            showError(priceErrorLabel, "Please enter a product price.");
            hasError = true;
        }

        if (hasError) {
            return;
        }

        BigDecimal productPrice;

        try {
            productPrice = new BigDecimal(priceField.getText().trim().replace(",", "."));
        } catch (NumberFormatException e) {
            showError(priceErrorLabel, "Please enter a numeric value for the price.");
            return;
        }

        if (productPrice.compareTo(BigDecimal.ZERO) < 0) {
            showError(priceErrorLabel, "Price cannot be negative.");
            return;
        }

        if (productPrice.scale() > 2) {
            showError(priceErrorLabel, "Price cannot have more than 2 decimals.");
            return;
        }

        try {
            if (selectedProduct == null) {
                Product product = new Product(productNo, productName, productPrice);
                productDao.insert(product);

            } else {
                Product product = new Product(
                        selectedProduct.getProductId(),
                        productNo,
                        productName,
                        productPrice);

                productDao.update(product);
            }

            saved = true;

            Stage stage = (Stage) saveButton.getScene().getWindow();
            stage.close();

        } catch (DaoException e) {
            showError(e.getMessage());

        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        }
    }

    @FXML
    private void handleCancel() {
        Stage stage = (Stage) cancelButton.getScene().getWindow();
        stage.close();
    }

    private void showError(String message) {
        errorLabel.setText("⚠  " + message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
        resizeWindow();
    }

    private void showError(Label label, String message) {
        label.setText("⚠  " + message);
        label.setVisible(true);
        label.setManaged(true);
        resizeWindow();
    }

    private void hideError(Label label) {
        label.setVisible(false);
        label.setManaged(false);
        resizeWindow();
    }

    private void hideAllErrors() {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);

        productNoErrorLabel.setVisible(false);
        productNoErrorLabel.setManaged(false);

        productNameErrorLabel.setVisible(false);
        productNameErrorLabel.setManaged(false);

        priceErrorLabel.setVisible(false);
        priceErrorLabel.setManaged(false);
        resizeWindow();

    }

    // The dialog isn't resizable, so it must grow and shrink as error labels appear
    // and disappear
    private void resizeWindow() {
        if (saveButton.getScene() != null) {
            Window window = saveButton.getScene().getWindow();
            if (window != null) {
                window.sizeToScene();
            }
        }
    }
}
