package se.lu.ics.controllers;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import javafx.stage.Window;
import se.lu.ics.data.CustomerDao;
import se.lu.ics.data.DaoException;
import se.lu.ics.data.LoyaltyLevelDao;
import se.lu.ics.models.Customer;
import se.lu.ics.models.LoyaltyLevel;

/**
 * Dialog for registering a new customer or editing an existing one.
 */
public class CustomerDialogController {
    // CustomerNo is CHAR(11) in the database
    private static final int MAX_CUSTOMER_NO_LENGTH = 11;

    @FXML
    private Label dialogTitle;

    @FXML
    private TextField customerNoField;

    @FXML
    private Label customerNoErrorLabel;

    @FXML
    private TextField customerNameField;

    @FXML
    private Label customerNameErrorLabel;

    @FXML
    private TextField customerAddressField;

    @FXML
    private Label customerAddressErrorLabel;

    @FXML
    private ComboBox<LoyaltyLevel> loyaltyLevelComboBox;

    @FXML
    private Label loyaltyLevelErrorLabel;

    @FXML
    private Label errorLabel;

    @FXML
    private Button saveButton;

    @FXML
    private Button cancelButton;

    private final LoyaltyLevelDao loyaltyLevelDao = new LoyaltyLevelDao();
    private final CustomerDao customerDao = new CustomerDao();
    private Customer selectedCustomer;
    private boolean saved = false;

    @FXML
    private void initialize() {
        customerNoField.textProperty().addListener(
                (observable, oldText, newText) -> hideError(customerNoErrorLabel));
        customerNameField.textProperty().addListener(
                (observable, oldText, newText) -> hideError(customerNameErrorLabel));
        customerAddressField.textProperty().addListener(
                (observable, oldText, newText) -> hideError(customerAddressErrorLabel));
        loyaltyLevelComboBox.valueProperty().addListener(
                (observable, oldLevel, newLevel) -> hideError(loyaltyLevelErrorLabel));

        try {
            loyaltyLevelComboBox.setItems(
                    FXCollections.observableArrayList(loyaltyLevelDao.findAll()));
        } catch (DaoException e) {
            showError(errorLabel, e.getMessage());
        }
    }

    /**
     * Fills the dialog with an existing customer for editing.
     */
    public void setCustomer(Customer customer) {
        this.selectedCustomer = customer;

        dialogTitle.setText("Edit Customer");
        saveButton.setText("Save Changes");

        customerNoField.setText(customer.getCustomerNo());
        customerNameField.setText(customer.getName());
        customerAddressField.setText(customer.getAddress());

        for (LoyaltyLevel level : loyaltyLevelComboBox.getItems()) {
            if (level.getLoyaltyLevelNo().equals(customer.getLoyaltyLevel().getLoyaltyLevelNo())) {
                loyaltyLevelComboBox.setValue(level);
                break;
            }
        }
    }

    /**
     * Tells the Customers tab whether to reload the table after the dialog has
     * closed.
     */
    public boolean isSaved() {
        return saved;
    }

    @FXML
    private void handleSave() {
        hideAllErrors();

        String customerNo = customerNoField.getText().trim();
        String customerName = customerNameField.getText().trim();
        String address = customerAddressField.getText().trim();
        LoyaltyLevel loyaltyLevel = loyaltyLevelComboBox.getValue();

        boolean hasError = false;

        if (customerNo.isEmpty()) {
            showError(customerNoErrorLabel, "Please enter a customer ID.");
            hasError = true;
        } else if (customerNo.length() > MAX_CUSTOMER_NO_LENGTH) {
            showError(customerNoErrorLabel,
                    "The customer ID can be at most " + MAX_CUSTOMER_NO_LENGTH + " characters.");
            hasError = true;
        }

        if (customerName.isEmpty()) {
            showError(customerNameErrorLabel, "Please enter the customer's name.");
            hasError = true;
        }

        if (address.isEmpty()) {
            showError(customerAddressErrorLabel, "Please enter the customer's address.");
            hasError = true;
        }

        if (loyaltyLevel == null) {
            showError(loyaltyLevelErrorLabel, "Please select a loyalty level.");
            hasError = true;
        }

        if (hasError) {
            return;
        }

        try {
            if (selectedCustomer == null) {
                customerDao.insert(
                        new Customer(0, customerNo, customerName, address, loyaltyLevel));
            } else {
                customerDao.update(new Customer(
                        selectedCustomer.getCustomerId(), customerNo, customerName, address, loyaltyLevel));
            }
            saved = true;
            closeDialog();

        } catch (DaoException e) {
            // Database errors are shown below the form, since they don't always belong to
            // one field
            showError(errorLabel, e.getMessage());
        }
    }

    @FXML
    private void handleCancel() {
        closeDialog();
    }

    private void showError(Label label, String message) {
        label.setText("⚠ " + message);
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
        hideError(customerNoErrorLabel);
        hideError(customerNameErrorLabel);
        hideError(customerAddressErrorLabel);
        hideError(loyaltyLevelErrorLabel);
        hideError(errorLabel);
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

    private void closeDialog() {
        Stage stage = (Stage) saveButton.getScene().getWindow();
        stage.close();
    }
}