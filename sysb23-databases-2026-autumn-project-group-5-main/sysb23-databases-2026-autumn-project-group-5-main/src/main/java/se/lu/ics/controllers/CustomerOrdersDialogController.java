package se.lu.ics.controllers;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.Stage;
import se.lu.ics.data.DaoException;
import se.lu.ics.data.OrderDao;
import se.lu.ics.models.Customer;
import se.lu.ics.models.Order;

/**
 * Popup window showing all orders for one customer.
 * Layout: src/main/resources/fxml/CustomerOrdersDialog.fxml
 */
public class CustomerOrdersDialogController {

    private final OrderDao orderDao = new OrderDao();

    @FXML
    private Label dialogTitle;
    @FXML
    private Label customerInfoLabel;
    @FXML
    private Label orderCountLabel;
    @FXML
    private TableView<Order> orderTable;
    @FXML
    private TableColumn<Order, String> orderNoColumn;
    @FXML
    private TableColumn<Order, LocalDate> orderDateColumn;
    @FXML
    private TableColumn<Order, BigDecimal> totalColumn;
    @FXML
    private TableColumn<Order, BigDecimal> totalWithDiscountColumn;
    @FXML
    private Button closeButton;

    @FXML
    private void initialize() {
        orderNoColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getOrderNo()));
        orderDateColumn.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue().getOrderDate()));
        totalColumn.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue().getTotal()));
        totalWithDiscountColumn.setCellValueFactory(
                cell -> new SimpleObjectProperty<>(cell.getValue().getTotalWithDiscount()));
    }

    // Called by CustomerViewController before the window is shown
    public void setCustomer(Customer customer) {
        dialogTitle.setText("Orders for " + customer.getName());
        customerInfoLabel.setText(customer.getCustomerNo().trim() + " · "
                + customer.getLoyaltyLevel().getLevelName());

        try {
            List<Order> orders = orderDao.findByCustomer(customer.getCustomerId());
            orderTable.getItems().setAll(orders);
            orderCountLabel.setText("Number of orders: " + orders.size());
        } catch (DaoException e) {
            AlertHelper.showError(e.getMessage());
        }
    }

    @FXML
    private void handleClose() {
        Stage stage = (Stage) closeButton.getScene().getWindow();
        stage.close();
    }
}