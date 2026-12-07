package se.lu.ics.controllers;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.cell.CheckBoxListCell;
import javafx.stage.Stage;

import se.lu.ics.data.DaoException;
import se.lu.ics.data.ProductDao;
import se.lu.ics.models.Product;

/**
 * The "Filter by Products" window: the user ticks products, and the Orders tab
 * then shows the orders that contain all of them. Ticking every product shows
 * the orders that contain every type of product.
 * Layout: src/main/resources/fxml/ProductFilterDialog.fxml
 */
public class ProductFilterDialogController {

    private final ProductDao productDao = new ProductDao();

    @FXML
    private CheckBox selectAllCheckBox;
    @FXML
    private ListView<Product> productListView;
    @FXML
    private Label errorLabel;
    @FXML
    private Button cancelButton;

    // One true/false value per product: true while its check box is ticked
    private final Map<Product, BooleanProperty> tickedProducts = new HashMap<>();

    // Stays empty until the user presses Show Orders
    private final List<Product> selectedProducts = new ArrayList<>();

    /**
     * Called by JavaFX once the FXML file has been loaded: loads the products and puts a
     * check box in front of each one.
     */
    @FXML
    public void initialize() {
        try {
            List<Product> products = productDao.findAll();
            products.sort(Comparator.comparing(Product::getProductNo));

            for (Product product : products) {
                BooleanProperty ticked = new SimpleBooleanProperty(false);
                // Keeps "Select all products" ticked only while every product is ticked, and
                // hides "Please tick at least one product" as soon as the user ticks one
                ticked.addListener((observable, wasTicked, isTicked) -> {
                    updateSelectAllCheckBox();
                    hideError();
                });
                tickedProducts.put(product, ticked);
            }
            productListView.getItems().setAll(products);

            // CheckBoxListCell draws a check box in front of each product. tickedProducts::get
            // tells it which true/false value belongs to which product, and the converter
            // shows "PROD001 - Laptop" instead of the object's memory address.
            productListView.setCellFactory(
                    CheckBoxListCell.forListView(tickedProducts::get, ComboBoxConverters.forProducts()));
        } catch (DaoException e) {
            showError(e.getMessage());
        }
    }

    /**
     * Tells the Orders tab which products were ticked, after the window has closed.
     *
     * @return the ticked products, or an empty list if the user cancelled
     */
    public List<Product> getSelectedProducts() {
        return selectedProducts;
    }

    /**
     * Tells the Orders tab whether to look for the orders that contain every type
     * of product, instead of the ticked ones.
     *
     * @return true if the user ticked every product
     */
    public boolean isEveryProductSelected() {
        return !selectedProducts.isEmpty() && selectedProducts.size() == tickedProducts.size();
    }

    // Ticks or unticks every product, following the "Select all products" check box
    @FXML
    private void handleSelectAll() {
        // Read the check box once: each change below also updates the check box
        boolean tickAll = selectAllCheckBox.isSelected();
        for (BooleanProperty ticked : tickedProducts.values()) {
            ticked.set(tickAll);
        }
    }

    @FXML
    private void handleShowOrders() {
        hideError();

        List<Product> ticked = new ArrayList<>();
        for (Product product : productListView.getItems()) {
            if (tickedProducts.get(product).get()) {
                ticked.add(product);
            }
        }

        if (ticked.isEmpty()) {
            showError("Please tick at least one product.");
            return;
        }

        selectedProducts.addAll(ticked);
        closeWindow();
    }

    @FXML
    private void handleCancel() {
        closeWindow();
    }

    private void updateSelectAllCheckBox() {
        boolean everyProductTicked = true;
        for (BooleanProperty ticked : tickedProducts.values()) {
            if (!ticked.get()) {
                everyProductTicked = false;
            }
        }
        selectAllCheckBox.setSelected(everyProductTicked);
    }

    // Errors are shown inside the window, under the list, the same way as in the product form
    private void showError(String message) {
        errorLabel.setText("⚠  " + message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
        fitWindowToContent();
    }

    private void hideError() {
        if (errorLabel.isVisible()) {
            errorLabel.setVisible(false);
            errorLabel.setManaged(false);
            fitWindowToContent();
        }
    }

    // The window doesn't change its size by itself when the error line appears or goes
    // away, so make it fit its content again (otherwise the product list gets shorter).
    // Before the window has opened there is nothing to resize.
    private void fitWindowToContent() {
        Scene scene = cancelButton.getScene();
        if (scene != null && scene.getWindow() != null) {
            scene.getWindow().sizeToScene();
        }
    }

    private void closeWindow() {
        Stage stage = (Stage) cancelButton.getScene().getWindow();
        stage.close();
    }
}
