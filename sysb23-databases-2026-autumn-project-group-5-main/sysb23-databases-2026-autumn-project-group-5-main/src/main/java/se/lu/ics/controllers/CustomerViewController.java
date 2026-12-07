package se.lu.ics.controllers;

import java.io.IOException;
import java.util.List;

import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Label;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Modality;
import javafx.stage.Stage;
import se.lu.ics.data.CustomerDao;
import se.lu.ics.data.DaoException;
import se.lu.ics.models.Customer;
import se.lu.ics.models.CustomerSpending;

/**
 * Customers tab: register, find, update and remove customers.
 * Layout: src/main/resources/fxml/CustomerView.fxml
 */
public class CustomerViewController {
    private final CustomerDao customerDao = new CustomerDao();

    @FXML
    private TableView<Customer> customerTable;

    @FXML
    private TableColumn<Customer, String> customerNoColumn;

    @FXML
    private TableColumn<Customer, String> customerNameColumn;

    @FXML
    private TableColumn<Customer, String> customerAddressColumn;

    @FXML
    private TableColumn<Customer, String> customerLoyaltyLevelColumn;

    @FXML
    private Button addCustomerButton;

    @FXML
    private TextField searchField;

    @FXML
    private Label searchErrorLabel;

    @FXML
    public void initialize() {
        // Listener to clear search-error label.
        searchField.textProperty().addListener(
                (observable, oldText, newText) -> hideSearchError());
        customerNoColumn.setCellValueFactory(new PropertyValueFactory<>("customerNo"));
        customerNameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        customerAddressColumn.setCellValueFactory(new PropertyValueFactory<>("address"));
        customerLoyaltyLevelColumn.setCellValueFactory(new PropertyValueFactory<>("loyaltyLevel"));

        loadCustomers();
    }

    private void loadCustomers() {
        try {
            List<Customer> customers = customerDao.findAll();
            customerTable.setItems(FXCollections.observableArrayList(customers));
        } catch (DaoException e) {
            e.printStackTrace();
            AlertHelper.showError(e.getMessage());
        }
    }

    @FXML
    private void handleAddCustomer() {
        openCustomerDialog("Add Customer", null);
    }

    @FXML
    private void handleSearch(ActionEvent event) {
        String customerNo = searchField.getText().trim();

        if (customerNo.isEmpty()) {
            showSearchError("Please enter a customer number to search for.");
            return;
        }

        try {
            customerTable.getItems().setAll(customerDao.findByCustomerNo(customerNo));

        } catch (DaoException e) {
            e.printStackTrace();
            AlertHelper.showError(e.getMessage());
        }
    }

    @FXML
    private void handleShowAll(ActionEvent event) {
        searchField.clear();
        loadCustomers();
    }

    @FXML
    private void handleEditCustomer(ActionEvent event) {
        Customer selectedCustomer = customerTable.getSelectionModel().getSelectedItem();

        if (selectedCustomer == null) {
            AlertHelper.showInformation("Please select a customer to edit.");
            return;
        }

        openCustomerDialog("Edit Customer", selectedCustomer);
    }

    @FXML
    private void handleDeleteCustomer(ActionEvent event) {
        Customer selectedCustomer = customerTable.getSelectionModel().getSelectedItem();

        if (selectedCustomer == null) {
            AlertHelper.showInformation("Please select a customer to delete.");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Delete Customer");
        confirm.setHeaderText("Delete " + selectedCustomer.getCustomerNo() + "?");
        confirm.setContentText("This cannot be undone.");

        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }

        try {
            customerDao.delete(selectedCustomer.getCustomerId());
            loadCustomers();
        } catch (DaoException e) {
            e.printStackTrace();
            AlertHelper.showError(e.getMessage());
        }
    }

    @FXML
    private void handleTopSpenders(ActionEvent event) {
        try {
            List<CustomerSpending> topSpenders = customerDao.findTopSpenders();

            if (topSpenders.isEmpty()) {
                AlertHelper.showInformation("No orders found.");
                return;
            }

            StringBuilder text = new StringBuilder(
                    topSpenders.size() == 1 ? "Top spender:\n" : "Top spenders (tied):\n");

            for (CustomerSpending spending : topSpenders) {
                Customer customer = spending.getCustomer();
                text.append(customer.getCustomerNo())
                        .append(" – ")
                        .append(customer.getName())
                        .append(": ")
                        .append(spending.getAmountSpent())
                        .append(" kr\n");
            }

            AlertHelper.showInformation(text.toString());

        } catch (DaoException e) {
            e.printStackTrace();
            AlertHelper.showError(e.getMessage());
        }
    }

    @FXML
    private void handleShowOrders() {
        Customer customer = customerTable.getSelectionModel().getSelectedItem();
        if (customer == null) {
            AlertHelper.showError("Select a customer first.");
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/CustomerOrdersDialog.fxml"));
            Parent root = loader.load();
            CustomerOrdersDialogController dialog = loader.getController();
            dialog.setCustomer(customer);

            Stage dialogStage = new Stage();
            dialogStage.setTitle("Orders for " + customer.getName());
            dialogStage.initModality(Modality.APPLICATION_MODAL);
            dialogStage.initOwner(customerTable.getScene().getWindow());
            dialogStage.setScene(new Scene(root));
            dialogStage.showAndWait();

        } catch (IOException e) {
            AlertHelper.showError("Could not open the orders window.");
        }
    }

    private void openCustomerDialog(String title, Customer selectedCustomer) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/CustomerDialog.fxml"));
            Parent root = loader.load();

            CustomerDialogController controller = loader.getController();
            if (selectedCustomer != null) {
                controller.setCustomer(selectedCustomer);
            }

            Stage dialogStage = new Stage();
            dialogStage.setTitle(title);
            dialogStage.initModality(Modality.APPLICATION_MODAL);
            dialogStage.initOwner(addCustomerButton.getScene().getWindow());
            dialogStage.setScene(new Scene(root));
            dialogStage.setResizable(false);
            dialogStage.showAndWait();

            if (controller.isSaved()) {
                loadCustomers();
            }
        } catch (IOException e) {
            e.printStackTrace();
            AlertHelper.showError("Could not open the customer form.");
        }
    }

    private void showSearchError(String message) {
        searchErrorLabel.setText("⚠ " + message);
        searchErrorLabel.setVisible(true);
        searchErrorLabel.setManaged(true);
    }

    private void hideSearchError() {
        searchErrorLabel.setVisible(false);
        searchErrorLabel.setManaged(false);
    }
}