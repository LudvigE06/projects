package se.lu.ics.controllers;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import javafx.beans.value.ObservableValue;
import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import se.lu.ics.data.DaoException;
import se.lu.ics.data.OrderLineDao;
import se.lu.ics.data.ProductDao;
import se.lu.ics.models.Order;
import se.lu.ics.models.OrderLine;
import se.lu.ics.models.Product;

/**
 * Window for adding a product to an order, or changing the quantity of an order line.
 * Works like the product form: setOrder opens it for adding, setOrderLine for changing.
 * Layout: src/main/resources/fxml/OrderLineDialog.fxml
 */
public class OrderLineDialogController {
    // The quantity an order line can have (also a CHECK constraint in the database)
    private static final int MIN_QUANTITY = 1;
    private static final int MAX_QUANTITY = 100;

    private final OrderLineDao orderLineDao = new OrderLineDao();
    private final ProductDao productDao = new ProductDao();

    @FXML
    private Label dialogTitle;
    @FXML
    private ComboBox<Product> productComboBox;
    @FXML
    private TextField quantityField;
    // An error line under each field, like in the product form, and errorLabel for errors
    // that aren't about one field (the database)
    @FXML
    private Label productErrorLabel;
    @FXML
    private Label quantityErrorLabel;
    @FXML
    private Label errorLabel;
    @FXML
    private Button saveButton;
    @FXML
    private Button cancelButton;

    private Order order;
    // Stays null when a new line is being added
    private OrderLine selectedOrderLine;
    private boolean isSaved;
    // Stays null unless adding a product needs explaining (see getInformationMessage)
    private String informationMessage;

    /**
     * Called by JavaFX once the FXML file has been loaded: fills the product drop-down list.
     */
    @FXML
    public void initialize() {
        // Show "PROD001 - Laptop" instead of the object's memory address
        productComboBox.setConverter(ComboBoxConverters.forProducts());

        // An error goes away as soon as the user changes the field it is about
        hideErrorWhenChanged(productComboBox.valueProperty(), productErrorLabel);
        hideErrorWhenChanged(quantityField.textProperty(), quantityErrorLabel);

        try {
            List<Product> products = productDao.findAll();
            products.sort(Comparator.comparing(Product::getProductNo));
            productComboBox.getItems().setAll(products);
        } catch (DaoException e) {
            showError(errorLabel, e.getMessage());
        }
    }

    /**
     * Opens the window for adding a product to an order.
     *
     * @param order the order the product is added to
     */
    public void setOrder(Order order) {
        this.order = order;
        dialogTitle.setText("Add Product to " + order.getOrderNo());
    }

    /**
     * Opens the window for changing the quantity of an existing order line.
     *
     * @param order     the order the line belongs to
     * @param orderLine the line to change
     */
    public void setOrderLine(Order order, OrderLine orderLine) {
        this.order = order;
        this.selectedOrderLine = orderLine;

        dialogTitle.setText("Change Quantity");
        saveButton.setText("Save Changes");

        // Only the quantity can be changed, so the product is shown but locked
        productComboBox.setValue(orderLine.getProduct());
        productComboBox.setDisable(true);
        quantityField.setText(String.valueOf(orderLine.getQuantity()));
    }

    /**
     * Tells the Orders tab whether to reload the order after the window has closed.
     *
     * @return true if a line was added or changed, false if the user cancelled
     */
    public boolean isSaved() {
        return isSaved;
    }

    /**
     * Tells the Orders tab what to say to the user after the window has closed, when adding
     * a product did something the user might not expect: the quantity of an existing line
     * went up, or the product got a second line because its price has changed.
     *
     * @return the message, or an empty Optional when there is nothing to say
     */
    public Optional<String> getInformationMessage() {
        return Optional.ofNullable(informationMessage);
    }

    @FXML
    private void handleSave() {
        hideAllErrors();

        Product product = productComboBox.getValue();
        if (product == null) {
            showError(productErrorLabel, "Please choose a product.");
        }

        // Read the quantity even when no product is chosen, so both errors can show at once
        Optional<Integer> quantity = readQuantity();
        if (product == null || quantity.isEmpty()) {
            return; // the errors are shown under the fields
        }

        try {
            if (selectedOrderLine == null) {
                // Adding a new product to the order
                boolean added = addToOrder(product, quantity.get());
                if (!added) {
                    return; // addToOrder has already shown an error
                }
            } else {
                // Changing the quantity of an existing line
                orderLineDao.updateQuantity(order.getOrderId(), selectedOrderLine.getLineNumber(),
                        quantity.get());
            }

            isSaved = true;
            closeWindow();
        } catch (DaoException e) {
            showError(errorLabel, e.getMessage());
        }
    }

    @FXML
    private void handleCancel() {
        closeWindow();
    }

    // Adds the product to the order. If the order already has a line for the product at the
    // product's current price, that line's quantity goes up instead. A line keeps the price
    // from when it was added, so if the price has changed since, the product gets a new line
    // at the new price. Returns false, after showing an error, if the line would get more
    // than MAX_QUANTITY.
    private boolean addToOrder(Product product, int quantity) throws DaoException {
        // Read the lines again, so the check uses what is in the database right now
        List<OrderLine> lines = orderLineDao.findByOrder(order.getOrderId());

        Optional<OrderLine> lineAtCurrentPrice = findLineAtCurrentPrice(lines, product);
        if (lineAtCurrentPrice.isPresent()) {
            OrderLine line = lineAtCurrentPrice.get();
            int newQuantity = line.getQuantity() + quantity;

            if (newQuantity > MAX_QUANTITY) {
                showError(quantityErrorLabel, product.getProductNo() + " already has " + line.getQuantity()
                        + " on line " + line.getLineNumber() + ". Adding " + quantity + " would make "
                        + newQuantity + ", and a line can have at most " + MAX_QUANTITY + ".");
                return false;
            }

            orderLineDao.updateQuantity(order.getOrderId(), line.getLineNumber(), newQuantity);
            informationMessage = product.getProductNo() + " was already on line " + line.getLineNumber()
                    + " at the same price, so its quantity went from " + line.getQuantity()
                    + " to " + newQuantity + ".";
            return true;
        }

        int lineNumber = orderLineDao.findNextLineNumber(order.getOrderId());
        // The line gets the product's current price as its unit price
        OrderLine orderLine = new OrderLine(lineNumber, quantity, product.getProductPrice(), product);
        orderLineDao.insert(order.getOrderId(), orderLine);

        // Without this message, a second line for the same product would look like a mistake
        if (containsProduct(lines, product)) {
            informationMessage = "The price of " + product.getProductNo() + " has changed since it was"
                    + " first added to this order, so it was added as a new line (line " + lineNumber
                    + ") at the new price.";
        }
        return true;
    }

    // Finds the order's line for this product at the product's current price, if there is one.
    // compareTo instead of equals: for BigDecimal, equals says 10.0 and 10.00 are different.
    private Optional<OrderLine> findLineAtCurrentPrice(List<OrderLine> lines, Product product) {
        for (OrderLine line : lines) {
            boolean sameProduct = line.getProduct().getProductId() == product.getProductId();
            if (sameProduct && line.getUnitPrice().compareTo(product.getProductPrice()) == 0) {
                return Optional.of(line);
            }
        }
        return Optional.empty();
    }

    // True if any of the lines is for this product, whatever its price
    private boolean containsProduct(List<OrderLine> lines, Product product) {
        for (OrderLine line : lines) {
            if (line.getProduct().getProductId() == product.getProductId()) {
                return true;
            }
        }
        return false;
    }

    // Reads the quantity field. Shows an error under it and returns an empty Optional if it
    // isn't a whole number from MIN_QUANTITY to MAX_QUANTITY.
    private Optional<Integer> readQuantity() {
        int quantity;
        try {
            quantity = Integer.parseInt(quantityField.getText().trim());
        } catch (NumberFormatException e) {
            showError(quantityErrorLabel, "Please enter the quantity as a whole number.");
            return Optional.empty();
        }

        if (quantity < MIN_QUANTITY || quantity > MAX_QUANTITY) {
            showError(quantityErrorLabel, "The quantity must be between " + MIN_QUANTITY + " and " + MAX_QUANTITY + ".");
            return Optional.empty();
        }
        return Optional.of(quantity);
    }

    // Errors are shown inside the window, under the field they are about, the same way as
    // in the product form
    private void showError(Label label, String message) {
        label.setText("⚠  " + message);
        label.setVisible(true);
        label.setManaged(true);
        fitWindowToContent();
    }

    private void hideError(Label label) {
        if (label.isVisible()) {
            label.setVisible(false);
            label.setManaged(false);
            fitWindowToContent();
        }
    }

    private void hideAllErrors() {
        hideError(productErrorLabel);
        hideError(quantityErrorLabel);
        hideError(errorLabel);
    }

    // Hides the label's error as soon as the field's value changes
    private void hideErrorWhenChanged(ObservableValue<?> fieldValue, Label label) {
        fieldValue.addListener((observable, oldValue, newValue) -> hideError(label));
    }

    // The window doesn't grow by itself when an error line appears, and the buttons at the
    // bottom would be cut off. Before the window has opened there is nothing to resize.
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
