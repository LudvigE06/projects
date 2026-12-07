package se.lu.ics.controllers;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.value.ObservableValue;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.stage.Stage;

import se.lu.ics.data.CustomerDao;
import se.lu.ics.data.DaoException;
import se.lu.ics.data.OrderDao;
import se.lu.ics.data.ProductDao;
import se.lu.ics.models.Customer;
import se.lu.ics.models.Order;
import se.lu.ics.models.OrderLine;
import se.lu.ics.models.Product;

/**
 * The "New Order" window: the user chooses a customer and a date, adds the products,
 * and "Create Order" saves the order and its lines together.
 * Layout: src/main/resources/fxml/OrderDialog.fxml
 */
public class OrderDialogController {
    // The quantity an order line can have (also a CHECK constraint in the database)
    private static final int MIN_QUANTITY = 1;
    private static final int MAX_QUANTITY = 100;

    private final OrderDao orderDao = new OrderDao();
    private final CustomerDao customerDao = new CustomerDao();
    private final ProductDao productDao = new ProductDao();

    @FXML
    private TextField orderNoField;
    @FXML
    private DatePicker orderDatePicker;
    @FXML
    private ComboBox<Customer> customerComboBox;
    @FXML
    private TextField productSearchField;
    @FXML
    private ListView<Product> productListView;
    @FXML
    private TextField quantityField;
    @FXML
    private TableView<OrderLine> orderLineTable;
    @FXML
    private TableColumn<OrderLine, String> productNoColumn;
    @FXML
    private TableColumn<OrderLine, String> productNameColumn;
    @FXML
    private TableColumn<OrderLine, Integer> quantityColumn;
    @FXML
    private TableColumn<OrderLine, BigDecimal> unitPriceColumn;
    @FXML
    private TableColumn<OrderLine, BigDecimal> lineTotalColumn;
    @FXML
    private Label totalLabel;
    @FXML
    private Button removeProductButton;
    @FXML
    private Button cancelButton;

    // One error line under each part of the window, like in the product form, and
    // errorLabel at the bottom for errors that aren't about one field (the database)
    @FXML
    private Label orderDateErrorLabel;
    @FXML
    private Label customerErrorLabel;
    @FXML
    private Label productErrorLabel;
    @FXML
    private Label quantityErrorLabel;
    @FXML
    private Label orderLinesErrorLabel;
    @FXML
    private Label errorLabel;

    // Every product, and the ones that match the search field. The list shows the matching ones.
    private final ObservableList<Product> allProducts = FXCollections.observableArrayList();
    private final FilteredList<Product> matchingProducts = new FilteredList<>(allProducts);

    // Stays null until an order has been created
    private String createdOrderNo;

    /**
     * Called by JavaFX once the FXML file has been loaded: fills in the order number and
     * today's date, and loads the customers for the drop-down list and the products for
     * the product list.
     */
    @FXML
    public void initialize() {
        productNoColumn.setCellValueFactory(
                cell -> new SimpleStringProperty(cell.getValue().getProduct().getProductNo()));
        productNameColumn.setCellValueFactory(
                cell -> new SimpleStringProperty(cell.getValue().getProduct().getProductName()));
        quantityColumn.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue().getQuantity()));
        unitPriceColumn.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue().getUnitPrice()));
        lineTotalColumn.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue().getLineTotal()));

        removeProductButton.disableProperty().bind(orderLineTable.getSelectionModel().selectedItemProperty().isNull());

        // Show "CUST001 - Alice Andersson" instead of the object's memory address
        customerComboBox.setConverter(ComboBoxConverters.forCustomers());

        setUpProductList();

        // A new order gets today's date
        orderDatePicker.setValue(LocalDate.now());

        // An error goes away as soon as the user changes the field it is about
        hideErrorWhenChanged(orderDatePicker.valueProperty(), orderDateErrorLabel);
        hideErrorWhenChanged(customerComboBox.valueProperty(), customerErrorLabel);
        hideErrorWhenChanged(productListView.getSelectionModel().selectedItemProperty(), productErrorLabel);
        hideErrorWhenChanged(quantityField.textProperty(), quantityErrorLabel);

        try {
            // The program creates the order number, so the user doesn't have to invent one
            orderNoField.setText(orderDao.findNextOrderNo());

            customerComboBox.getItems().setAll(customerDao.findAll());

            List<Product> products = productDao.findAll();
            products.sort(Comparator.comparing(Product::getProductNo));
            allProducts.setAll(products);
        } catch (DaoException e) {
            showError(errorLabel, e.getMessage());
        }
    }

    // The product list on the left: shows the products that match the search field, lets
    // the user choose several at once (Ctrl or Shift), and adds a product on double-click
    // or the chosen products on Enter.
    private void setUpProductList() {
        productListView.setItems(matchingProducts);
        productListView.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);

        // Filter the list on every key the user types in the search field
        productSearchField.textProperty().addListener(
                (observable, oldText, newText) -> filterProducts(newText));

        productListView.setCellFactory(list -> {
            ListCell<Product> cell = new ListCell<>() {
                @Override
                protected void updateItem(Product product, boolean empty) {
                    super.updateItem(product, empty);
                    // "PROD001 - Laptop (12999.00)", and nothing on the empty rows
                    if (empty || product == null) {
                        setText(null);
                    } else {
                        setText(product.getProductNo() + " - " + product.getProductName()
                                + " (" + product.getProductPrice() + ")");
                    }
                }
            };
            cell.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !cell.isEmpty()) {
                    // Add only the product that was double-clicked
                    productListView.getSelectionModel().clearAndSelect(cell.getIndex());
                    handleAddProduct();
                }
            });
            return cell;
        });

        productListView.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                handleAddProduct();
                // Without consume, Enter would also press "Create Order"
                event.consume();
            }
        });
    }

    // Shows only the products whose number or name contains the search text, in any letter case
    private void filterProducts(String searchText) {
        String text = searchText.trim().toLowerCase();
        matchingProducts.setPredicate(product -> text.isEmpty()
                || product.getProductNo().toLowerCase().contains(text)
                || (product.getProductName() != null
                        && product.getProductName().toLowerCase().contains(text)));
    }

    /**
     * Tells the Orders tab what happened after the window has closed.
     *
     * @return the new order's number, or an empty Optional if the user cancelled
     */
    public Optional<String> getCreatedOrderNo() {
        return Optional.ofNullable(createdOrderNo);
    }

    // Enter in the search field: choose the first matching product and move to the quantity,
    // so products can be added without the mouse: type, Enter, quantity, Enter.
    @FXML
    private void handleSearchEnter() {
        if (matchingProducts.isEmpty()) {
            return;
        }
        if (productListView.getSelectionModel().isEmpty()) {
            productListView.getSelectionModel().selectFirst();
        }
        quantityField.requestFocus();
        quantityField.selectAll();
    }

    // Adds the chosen products to the order, each with the quantity in the quantity field.
    // A product that is already in the order gets the quantity added to its row instead of
    // a second row. Nothing is saved yet: that happens in handleCreate.
    @FXML
    private void handleAddProduct() {
        hideError(productErrorLabel);
        hideError(quantityErrorLabel);

        // A copy, because clearing the selection below would also empty the original list
        List<Product> chosenProducts = new ArrayList<>(productListView.getSelectionModel().getSelectedItems());
        if (chosenProducts.isEmpty()) {
            showError(productErrorLabel, "Please choose a product in the list.");
        }

        // Read the quantity even when no product is chosen, so both errors can show at once
        Optional<Integer> quantity = readQuantity();
        if (chosenProducts.isEmpty() || quantity.isEmpty()) {
            return; // the errors are shown under the list and the quantity
        }

        // Check every product first, so either all of them are added or none
        for (Product product : chosenProducts) {
            Optional<OrderLine> existingLine = findLine(product);
            if (existingLine.isPresent()) {
                int newQuantity = existingLine.get().getQuantity() + quantity.get();
                if (newQuantity > MAX_QUANTITY) {
                    showError(quantityErrorLabel, product.getProductNo() + " already has "
                            + existingLine.get().getQuantity() + " in the order. Adding " + quantity.get()
                            + " would make " + newQuantity + ", and a line can have at most " + MAX_QUANTITY + ".");
                    return;
                }
            }
        }

        for (Product product : chosenProducts) {
            Optional<OrderLine> existingLine = findLine(product);
            if (existingLine.isPresent()) {
                OrderLine line = existingLine.get();
                line.setQuantity(line.getQuantity() + quantity.get());
            } else {
                // Line number 0 for now: the lines are numbered 1, 2, 3... when the order is
                // created, so removing a product from the list doesn't leave a gap.
                // The line gets the product's current price as its unit price.
                orderLineTable.getItems().add(new OrderLine(0, quantity.get(), product.getProductPrice(), product));
            }
        }
        // The table doesn't notice a changed quantity by itself
        orderLineTable.refresh();
        // The order has a product now, so "Please add at least one product" no longer applies
        hideError(orderLinesErrorLabel);

        // Ready for the next product: empty the search, nothing chosen, quantity back to 1
        productSearchField.clear();
        productListView.getSelectionModel().clearSelection();
        quantityField.setText("1");
        productSearchField.requestFocus();
        updateTotal();
    }

    // The order's row for this product, if it has been added already. All products are
    // loaded when the window opens, so a product has the same price in every row.
    private Optional<OrderLine> findLine(Product product) {
        for (OrderLine orderLine : orderLineTable.getItems()) {
            if (orderLine.getProduct().getProductId() == product.getProductId()) {
                return Optional.of(orderLine);
            }
        }
        return Optional.empty();
    }

    @FXML
    private void handleRemoveProduct() {
        OrderLine selectedLine = orderLineTable.getSelectionModel().getSelectedItem();
        orderLineTable.getItems().remove(selectedLine);
        updateTotal();
    }

    // Checks the whole window, then saves the order and its lines together
    @FXML
    private void handleCreate() {
        hideAllErrors();

        // Check every part first, so the user sees all the problems at once
        boolean hasError = false;

        Customer customer = customerComboBox.getValue();
        if (customer == null) {
            showError(customerErrorLabel, "Please choose a customer.");
            hasError = true;
        }

        LocalDate orderDate = orderDatePicker.getValue();
        if (orderDate == null) {
            showError(orderDateErrorLabel, "Please choose an order date.");
            hasError = true;
        } else if (orderDate.isAfter(LocalDate.now())) {
            showError(orderDateErrorLabel, "The order date can't be in the future.");
            hasError = true;
        }

        if (orderLineTable.getItems().isEmpty()) {
            showError(orderLinesErrorLabel, "Please add at least one product to the order.");
            hasError = true;
        }

        if (hasError) {
            return;
        }

        // Number the lines 1, 2, 3... Line numbers only have to be unique within this order.
        List<OrderLine> orderLines = new ArrayList<>();
        int lineNumber = 1;
        for (OrderLine line : orderLineTable.getItems()) {
            orderLines.add(new OrderLine(lineNumber, line.getQuantity(), line.getUnitPrice(), line.getProduct()));
            lineNumber++;
        }

        // 0 as orderId, because SQL Server creates the real OrderID when the row is inserted
        Order order = new Order(0, orderNoField.getText(), orderDate, customer);
        order.setOrderLines(orderLines);

        try {
            // Saves the order and all its lines in one transaction (see OrderDao)
            orderDao.insert(order);

            createdOrderNo = order.getOrderNo();
            closeWindow();
        } catch (DaoException e) {
            showError(errorLabel, e.getMessage());
        }
    }

    @FXML
    private void handleCancel() {
        closeWindow();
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

    // The total before any discount. The Orders tab shows the total after discount once
    // the order is saved.
    private void updateTotal() {
        BigDecimal total = BigDecimal.ZERO.setScale(2); // 0.00, so the total always has two decimals
        for (OrderLine orderLine : orderLineTable.getItems()) {
            total = total.add(orderLine.getLineTotal());
        }
        totalLabel.setText("Total: " + total);
    }

    // Errors are shown inside the window, under the part they are about, the same way as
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
        hideError(orderDateErrorLabel);
        hideError(customerErrorLabel);
        hideError(productErrorLabel);
        hideError(quantityErrorLabel);
        hideError(orderLinesErrorLabel);
        hideError(errorLabel);
    }

    // Hides the label's error as soon as the field's value changes
    private void hideErrorWhenChanged(ObservableValue<?> fieldValue, Label label) {
        fieldValue.addListener((observable, oldValue, newValue) -> hideError(label));
    }

    // The window doesn't change its size by itself when an error line appears or goes
    // away, so make it fit its content again. Before the window has opened there is no
    // window to resize yet.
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
