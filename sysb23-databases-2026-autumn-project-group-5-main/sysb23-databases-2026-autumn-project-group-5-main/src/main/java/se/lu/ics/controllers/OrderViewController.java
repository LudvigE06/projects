package se.lu.ics.controllers;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Modality;
import javafx.stage.Stage;

import se.lu.ics.data.CustomerDao;
import se.lu.ics.data.DaoException;
import se.lu.ics.data.OrderDao;
import se.lu.ics.data.OrderLineDao;
import se.lu.ics.models.Customer;
import se.lu.ics.models.Order;
import se.lu.ics.models.OrderLine;
import se.lu.ics.models.Product;

/**
 * Orders tab: find orders, register new ones, and add, change or remove their
 * products.
 * Layout: src/main/resources/fxml/OrderView.fxml
 *
 * Like the Products tab, new data is typed into a separate window (OrderDialog
 * and OrderLineDialog), and the tab itself shows tables and the buttons that
 * act on them. The controller never writes SQL: it calls the DAO classes.
 */
public class OrderViewController {
    private final OrderDao orderDao = new OrderDao();
    private final OrderLineDao orderLineDao = new OrderLineDao();
    private final CustomerDao customerDao = new CustomerDao();

    // Search
    @FXML
    private TextField searchField;

    // Errors and information are shown in these two lines instead of in pop-ups:
    // messageLabel is under the search field, lineMessageLabel above the order lines
    @FXML
    private Label messageLabel;
    @FXML
    private Label lineMessageLabel;

    // Order table
    @FXML
    private TableView<Order> orderTable;
    @FXML
    private TableColumn<Order, String> orderNoColumn;
    @FXML
    private TableColumn<Order, LocalDate> orderDateColumn;
    @FXML
    private TableColumn<Order, String> customerNoColumn;
    @FXML
    private TableColumn<Order, String> customerNameColumn;
    @FXML
    private TableColumn<Order, BigDecimal> totalColumn;
    @FXML
    private TableColumn<Order, BigDecimal> totalWithDiscountColumn;
    @FXML
    private Label orderCountLabel;
    @FXML
    private Button deleteOrderButton;

    // Order line table
    @FXML
    private Label orderLinesTitle;
    @FXML
    private Button addLineButton;
    @FXML
    private TableView<OrderLine> orderLineTable;
    @FXML
    private TableColumn<OrderLine, Integer> lineNumberColumn;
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
    private Button editLineButton;
    @FXML
    private Button removeLineButton;

    /**
     * Called by JavaFX once the FXML file has been loaded: connects the table
     * columns to the model classes and shows all orders.
     */
    @FXML
    public void initialize() {
        // Tell each column which value to show. cell.getValue() is the Order (or
        // OrderLine) in that row; the property wrapper is what a TableColumn needs.
        orderNoColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getOrderNo()));
        orderDateColumn.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue().getOrderDate()));
        customerNoColumn.setCellValueFactory(
                cell -> new SimpleStringProperty(cell.getValue().getCustomer().getCustomerNo()));
        customerNameColumn.setCellValueFactory(
                cell -> new SimpleStringProperty(cell.getValue().getCustomer().getName()));
        totalColumn.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue().getTotal()));
        totalWithDiscountColumn.setCellValueFactory(
                cell -> new SimpleObjectProperty<>(cell.getValue().getTotalWithDiscount()));

        lineNumberColumn.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue().getLineNumber()));
        productNoColumn.setCellValueFactory(
                cell -> new SimpleStringProperty(cell.getValue().getProduct().getProductNo()));
        productNameColumn.setCellValueFactory(
                cell -> new SimpleStringProperty(cell.getValue().getProduct().getProductName()));
        quantityColumn.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue().getQuantity()));
        unitPriceColumn.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue().getUnitPrice()));
        lineTotalColumn.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue().getLineTotal()));

        // When the user selects another order, show that order's lines
        orderTable.getSelectionModel().selectedItemProperty()
                .addListener((observable, oldOrder, newOrder) -> showOrderLines(newOrder));

        // These buttons only work when something is selected, so they are greyed out
        // until then. This way the user can't click them by mistake.
        deleteOrderButton.disableProperty().bind(orderTable.getSelectionModel().selectedItemProperty().isNull());
        addLineButton.disableProperty().bind(orderTable.getSelectionModel().selectedItemProperty().isNull());
        editLineButton.disableProperty().bind(orderLineTable.getSelectionModel().selectedItemProperty().isNull());
        removeLineButton.disableProperty().bind(orderLineTable.getSelectionModel().selectedItemProperty().isNull());

        // A message about the last search goes away as soon as the user types something new
        searchField.textProperty().addListener((observable, oldText, newText) -> hideMessage(messageLabel));

        loadAllOrders();
    }

    // ---------- Find orders ----------

    // Shows every order again, for example after a search
    @FXML
    private void handleShowAllOrders() {
        searchField.clear();
        hideMessage(messageLabel);
        loadAllOrders();
    }

    // Searches by order number, customer ID or customer name. Part of any of them
    // is enough, so a customer ID shows all of that customer's orders.
    @FXML
    private void handleSearch() {
        hideMessage(messageLabel);

        String searchText = searchField.getText().trim();
        if (searchText.isEmpty()) {
            showError(messageLabel, "Type an order number, customer ID or customer name to search for.");
            return;
        }

        try {
            // An empty result shows the table's "No orders found" text
            orderTable.getItems().setAll(orderDao.search(searchText));
        } catch (DaoException e) {
            showError(messageLabel, e.getMessage());
        }
    }

    // Shows the latest order of the customer whose ID is typed in the search field
    @FXML
    private void handleShowLatestOrder() {
        hideMessage(messageLabel);

        try {
            Optional<Customer> foundCustomer = findCustomerFromSearchField();
            if (foundCustomer.isEmpty()) {
                return; // findCustomerFromSearchField has already shown an error
            }
            Customer customer = foundCustomer.get();

            Optional<Order> latestOrder = orderDao.findLatestByCustomer(customer.getCustomerId());
            if (latestOrder.isEmpty()) {
                orderTable.getItems().clear();
                showInformation(messageLabel, customer.getName() + " has no orders yet.");
                return;
            }

            orderTable.getItems().setAll(latestOrder.get());
            // Selecting it also shows its lines (see the listener in initialize)
            orderTable.getSelectionModel().select(latestOrder.get());
        } catch (DaoException e) {
            showError(messageLabel, e.getMessage());
        }
    }

    // Opens the "Filter by Products" window, then shows the orders that contain all
    // of the ticked products. When every product is ticked, it shows the orders
    // that contain every type of product.
    @FXML
    private void handleFilterByProducts() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/ProductFilterDialog.fxml"));
            Parent root = loader.load();
            ProductFilterDialogController dialog = loader.getController();

            showDialog(root, "Filter by Products");

            List<Product> products = dialog.getSelectedProducts();
            if (products.isEmpty()) {
                return; // the user cancelled
            }
            hideMessage(messageLabel);

            List<Order> orders;
            if (dialog.isEveryProductSelected()) {
                // Every product is ticked: find the orders that contain every type of product
                orders = orderDao.findOrdersWithEveryProduct();
            } else {
                List<Integer> productIds = new ArrayList<>();
                for (Product product : products) {
                    productIds.add(product.getProductId());
                }
                orders = orderDao.findOrdersWithProducts(productIds);
            }

            orderTable.getItems().setAll(orders);

            if (orders.isEmpty() && dialog.isEveryProductSelected()) {
                showInformation(messageLabel, "No order contains every product yet.");
            } else if (orders.isEmpty()) {
                showInformation(messageLabel, "No order contains all of the selected products.");
            }
        } catch (IOException e) {
            showError(messageLabel, "Could not open the Filter by Products window: " + e.getMessage());
        } catch (DaoException e) {
            showError(messageLabel, e.getMessage());
        }
    }

    // ---------- Register order ----------

    // Registers a new order. The customer, date and products are chosen in the New
    // Order window (OrderDialogController), which also saves the order.
    @FXML
    private void handleNewOrder() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/OrderDialog.fxml"));
            Parent root = loader.load();
            OrderDialogController dialog = loader.getController();

            showDialog(root, "New Order");

            Optional<String> createdOrderNo = dialog.getCreatedOrderNo();
            if (createdOrderNo.isEmpty()) {
                return; // the user cancelled
            }

            // Show all orders and select the new one, so the user sees it with its products
            searchField.clear();
            hideMessage(messageLabel);
            loadAllOrders();
            for (Order order : orderTable.getItems()) {
                if (order.getOrderNo().equals(createdOrderNo.get())) {
                    orderTable.getSelectionModel().select(order);
                    orderTable.scrollTo(order);
                }
            }
        } catch (IOException e) {
            showError(messageLabel, "Could not open the New Order window: " + e.getMessage());
        }
    }

    // Deletes the selected order together with its lines. Needed for orders without
    // any lines too, which can't be removed from the order line table.
    @FXML
    private void handleDeleteOrder() {
        Order order = orderTable.getSelectionModel().getSelectedItem();
        // The lower table shows this order's lines, so its size is the number of lines
        int numberOfLines = orderLineTable.getItems().size();
        String question = "Delete order " + order.getOrderNo() + " for " + order.getCustomer().getName() + "?";
        if (numberOfLines > 0) {
            question += " Its " + numberOfLines + " order line(s) will be deleted too.";
        }

        // Ask first, because a deleted order can't be brought back. This stays a pop-up:
        // it is a question the user has to answer, not an error.
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Delete order");
        confirmation.setHeaderText(null);
        confirmation.setContentText(question);
        Optional<ButtonType> answer = confirmation.showAndWait();
        if (answer.isEmpty() || answer.get() != ButtonType.OK) {
            return; // the user clicked Cancel or closed the window
        }

        try {
            orderDao.delete(order.getOrderId());
            // Remove only this row, so a search result stays as it was
            orderTable.getItems().remove(order);
            updateOrderCount();
        } catch (DaoException e) {
            showError(messageLabel, e.getMessage());
        }
    }

    // ---------- Change the selected order's lines ----------

    // Adds a product to the selected order. The product and quantity are chosen in
    // the OrderLineDialog window, which also saves the line.
    @FXML
    private void handleAddOrderLine() {
        Order order = orderTable.getSelectionModel().getSelectedItem();

        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/OrderLineDialog.fxml"));
            Parent root = loader.load();
            OrderLineDialogController dialog = loader.getController();
            dialog.setOrder(order);

            showDialog(root, "Add Product");

            if (dialog.isSaved()) {
                refreshOrder(order);
                // Says so when an existing line's quantity went up instead of a new line being
                // added, or why the product got a second line. After refreshOrder, because
                // selecting the order again hides the old message.
                dialog.getInformationMessage().ifPresent(message -> showInformation(lineMessageLabel, message));
            }
        } catch (IOException e) {
            showError(lineMessageLabel, "Could not open the Add Product window: " + e.getMessage());
        } catch (DaoException e) {
            showError(lineMessageLabel, e.getMessage());
        }
    }

    // Changes the quantity of the selected order line
    @FXML
    private void handleChangeQuantity() {
        Order order = orderTable.getSelectionModel().getSelectedItem();
        OrderLine orderLine = orderLineTable.getSelectionModel().getSelectedItem();

        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/OrderLineDialog.fxml"));
            Parent root = loader.load();
            OrderLineDialogController dialog = loader.getController();
            dialog.setOrderLine(order, orderLine);

            showDialog(root, "Change Quantity");

            if (dialog.isSaved()) {
                refreshOrder(order);
            }
        } catch (IOException e) {
            showError(lineMessageLabel, "Could not open the Change Quantity window: " + e.getMessage());
        } catch (DaoException e) {
            showError(lineMessageLabel, e.getMessage());
        }
    }

    // Removes the selected product (order line) from the order
    @FXML
    private void handleRemoveOrderLine() {
        Order order = orderTable.getSelectionModel().getSelectedItem();
        OrderLine orderLine = orderLineTable.getSelectionModel().getSelectedItem();

        // Ask first, because a removed line can't be brought back (a pop-up, like Delete Order)
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Remove order line");
        confirmation.setHeaderText(null);
        confirmation.setContentText("Remove " + orderLine.getProduct().getProductName()
                + " from order " + order.getOrderNo() + "?");
        Optional<ButtonType> answer = confirmation.showAndWait();
        if (answer.isEmpty() || answer.get() != ButtonType.OK) {
            return; // the user clicked Cancel or closed the window
        }

        try {
            orderLineDao.delete(order.getOrderId(), orderLine.getLineNumber());
            refreshOrder(order);
        } catch (DaoException e) {
            showError(lineMessageLabel, e.getMessage());
        }
    }

    // ---------- Private helpers ----------

    // Shows a window in front of the main window and waits until it is closed, the
    // same way the Products tab shows its product form
    private void showDialog(Parent root, String title) {
        Stage dialogStage = new Stage();
        dialogStage.setTitle(title);
        dialogStage.initModality(Modality.APPLICATION_MODAL);
        dialogStage.initOwner(orderTable.getScene().getWindow());
        dialogStage.setScene(new Scene(root));
        dialogStage.setResizable(false);
        dialogStage.showAndWait();
    }

    // Shows the selected order's lines, with their quantities, in the lower table
    private void showOrderLines(Order order) {
        orderLineTable.getItems().clear();
        // A message about the lines belongs to the order that was selected before
        hideMessage(lineMessageLabel);

        if (order == null) {
            orderLinesTitle.setText("Order lines");
            return; // nothing is selected
        }

        orderLinesTitle.setText("Order lines for " + order.getOrderNo() + " (" + order.getCustomer().getName() + ")");
        try {
            order.setOrderLines(orderLineDao.findByOrder(order.getOrderId()));
            orderLineTable.getItems().setAll(order.getOrderLines());
        } catch (DaoException e) {
            showError(lineMessageLabel, e.getMessage());
        }
    }

    // After a line is added, changed or removed, the order's total has changed in
    // the database. Read the order again and put it in the same table row.
    private void refreshOrder(Order order) throws DaoException {
        Optional<Order> updatedOrder = orderDao.findByOrderNo(order.getOrderNo());
        int row = orderTable.getItems().indexOf(order);

        if (updatedOrder.isPresent() && row >= 0) {
            orderTable.getItems().set(row, updatedOrder.get());
            // Selecting the row again also reloads its lines (see initialize)
            orderTable.getSelectionModel().clearSelection();
            orderTable.getSelectionModel().select(row);
        }
    }

    // Fills the order table with every order in the database
    private void loadAllOrders() {
        try {
            orderTable.getItems().setAll(orderDao.findAll());
            updateOrderCount();
        } catch (DaoException e) {
            showError(messageLabel, e.getMessage());
        }
    }

    // Shows how many orders there are in the system
    private void updateOrderCount() throws DaoException {
        orderCountLabel.setText("Orders in the system: " + orderDao.countOrders());
    }

    // Reads the search field as a customer ID and looks the customer up. Shows an
    // error and returns an empty Optional if the field is empty, no customer
    // matches, or the text matches several customers without an exact match.
    private Optional<Customer> findCustomerFromSearchField() throws DaoException {
        String customerNo = searchField.getText().trim();

        if (customerNo.isEmpty()) {
            showError(messageLabel, "Type a customer ID in the search field first, for example CUST001.");
            return Optional.empty();
        }

        // A partial search, so this can be zero, one or several customers
        List<Customer> customers = customerDao.findByCustomerNo(customerNo);
        if (customers.isEmpty()) {
            showError(messageLabel, "There is no customer with ID " + customerNo + ".");
            return Optional.empty();
        }

        // An exact match wins, so CUST001 still works when CUST0010 also exists
        for (Customer customer : customers) {
            if (customer.getCustomerNo().trim().equalsIgnoreCase(customerNo)) {
                return Optional.of(customer);
            }
        }
        if (customers.size() == 1) {
            return Optional.of(customers.get(0));
        }

        showError(messageLabel, "Several customers match " + customerNo + ". Type the full customer ID.");
        return Optional.empty();
    }

    // ---------- Messages ----------

    // Errors are shown in the tab instead of in a pop-up, so the user doesn't have to
    // click them away. They are red and start with ⚠, like the errors in the product form
    // (the error-label style in style.css).
    private void showError(Label label, String message) {
        label.getStyleClass().setAll("label", "error-label");
        label.setText("⚠  " + message);
        label.setVisible(true);
        label.setManaged(true);
    }

    // Information that isn't an error, for example why a quantity went up, in normal text
    private void showInformation(Label label, String message) {
        label.getStyleClass().setAll("label");
        label.setText(message);
        label.setVisible(true);
        label.setManaged(true);
    }

    // managed false as well, so the hidden line doesn't take up any space
    private void hideMessage(Label label) {
        label.setVisible(false);
        label.setManaged(false);
    }
}
