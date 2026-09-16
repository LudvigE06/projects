package se.lu.ics.controllers;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import se.lu.ics.model.AppModel;
import se.lu.ics.model.BankAccount;
import se.lu.ics.model.Person;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.Initializable;
import java.net.URL;
import java.util.ResourceBundle;

public class MainViewController implements Initializable {
    private AppModel appModel;

    @FXML
    private ListView<Person> personListView;

    @FXML
    private ListView<BankAccount> accountListView;

    @FXML
    private TextField personIdField;

    @FXML
    private TextField personNameField;

    @FXML
    private TextField personAgeField;

    @FXML
    private TextField accountNumberField;

    @FXML
    private TextField amountField;

    @FXML
    private TextArea outputTextArea;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        // Listener for person selection changes
        personListView.getSelectionModel().selectedItemProperty().addListener((obs, oldPersonSelected, newPersonSelected) -> {
            refreshAccountList(newPersonSelected);
        });
    }

    private void refreshPersonList() {
        if (appModel == null)
            return;
        ObservableList<Person> items = FXCollections.observableArrayList(appModel.getpersonrRegister().getAllPersons());
        personListView.setItems(items);
    }

    private void refreshAccountList(Person person) {
        if (person == null) {
            accountListView.setItems(FXCollections.observableArrayList());
            return;
        }
        ObservableList<BankAccount> accounts = FXCollections.observableArrayList(person.getAccounts());
        accountListView.setItems(accounts);
    }

    public void setAppModel(AppModel appModel) {
        this.appModel = appModel;
        refreshPersonList();
    }

    private void clearPersonInputFields() {
        personIdField.clear();
        personNameField.clear();
        personAgeField.clear();
    }

    // --- FXML event handlers ---
    @FXML
    private void onAddPerson(ActionEvent event) {
        String id = personIdField.getText();
        String name = personNameField.getText();
        String ageText = personAgeField.getText();
        if (id == null || id.isBlank() || name == null || name.isBlank() || ageText == null || ageText.isBlank()) {
            outputTextArea.appendText("Please fill id, name and age for the person.\n");
            return;
        }
        int age;
        try {
            age = Integer.parseInt(ageText);
        } catch (NumberFormatException e) {
            outputTextArea.appendText("Invalid age.\n");
            return;
        }
        Person p = new Person(name, age);
        p.setId(id);
        appModel.getpersonrRegister().addPerson(p);
        refreshPersonList();
        outputTextArea.appendText("Added person: " + p + "\n");
        clearPersonInputFields();
    }

    @FXML
    private void onRemovePerson(ActionEvent event) {
        Person selected = personListView.getSelectionModel().getSelectedItem();
        if (selected == null) {
            outputTextArea.appendText("No person selected to remove.\n");
            return;
        }
        appModel.getpersonrRegister().removePerson(selected);
        refreshPersonList();
        refreshAccountList(null);
        outputTextArea.appendText("Removed person: " + selected + "\n");
    }

    @FXML
    private void onFindPerson(ActionEvent event) {
        String id = personIdField.getText();
        if (id == null || id.isBlank()) {
            outputTextArea.appendText("Enter id to find.\n");
            return;
        }
        Person found = appModel.getpersonrRegister().findPerson(id);
        if (found == null) {
            outputTextArea.appendText("Person not found: " + id + "\n");
        } else {
            personListView.getSelectionModel().select(found);
            refreshAccountList(found);
            outputTextArea.appendText("Found person: " + found + "\n");
        }
    }

    @FXML
    private void onAddAccount(ActionEvent event) {
        Person selected = personListView.getSelectionModel().getSelectedItem();
        if (selected == null) {
            outputTextArea.appendText("Select a person to add account to.\n");
            return;
        }

        if (selected.getAge() < 18) {
            outputTextArea.appendText("Person must be at least 18 to open a bank account.\n");
            return;
        }

        if (selected.getNumberOfAccounts() >= 3) {
            outputTextArea.appendText("Person cannot have more than 3 accounts.\n");
            return;
        }

        String accNum = accountNumberField.getText();
        if (accNum == null || accNum.isBlank()) {
            outputTextArea.appendText("Enter account number.\n");
            return;

        }
        BankAccount account = new BankAccount(accNum);
        selected.addAccount(account);
        refreshAccountList(selected);
        outputTextArea.appendText("Added account " + account + " to " + selected + "\n");
        accountNumberField.clear();
    }

    @FXML
    private void onDeposit(ActionEvent event) {
        BankAccount selected = accountListView.getSelectionModel().getSelectedItem();
        String amountText = amountField.getText();
        if (amountText == null || amountText.isBlank()) {
            outputTextArea.appendText("Enter amount.\n");
            return;
        }
        double amount;
        try {
            amount = Double.parseDouble(amountText);
        } catch (NumberFormatException e) {
            outputTextArea.appendText("Invalid amount.\n");
            return;
        }
        if (selected == null) {
            outputTextArea.appendText("Select an account to deposit to.\n");
            return;
        }
        String result = selected.deposit(amount);
            outputTextArea.appendText(result + "\n");
            accountListView.refresh();
            amountField.clear();
            return;
    }

    @FXML
    private void onWithdraw(ActionEvent event) {
        BankAccount selected = accountListView.getSelectionModel().getSelectedItem();
        String amountText = amountField.getText();
        if (amountText == null || amountText.isBlank()) {
            outputTextArea.appendText("Enter amount.\n");
            return;
        }
        double amount;
        try {
            amount = Double.parseDouble(amountText);
        } catch (NumberFormatException e) {
            outputTextArea.appendText("Invalid amount.\n");
            return;
        }
        if (selected == null) {
            outputTextArea.appendText("Select an account to withdraw from.\n");
            return;
        }
        String result = selected.withdraw(amount);
            outputTextArea.appendText(result + "\n");
            accountListView.refresh();
            amountField.clear();
            return;
    }

    @FXML
    private void onShowTotalForPerson(ActionEvent event) {
        Person selected = personListView.getSelectionModel().getSelectedItem();
        if (selected == null) {
            outputTextArea.appendText("Select a person to show total for.\n");
            return;
        }
        outputTextArea.appendText("Total for " + selected + ": " + selected.calculateTotalBalance() + "\n");
    }

    @FXML
    private void onShowTotalAll(ActionEvent event) {
        double total = appModel.getpersonrRegister().calculateTotalBalance();
        outputTextArea.appendText("Total (all persons): " + total + "\n");
    }

    @FXML
    private void onPrintAccountsForPerson(ActionEvent event) {
        Person selected = personListView.getSelectionModel().getSelectedItem();
        if (selected == null) {
            outputTextArea.appendText("Select a person to print accounts for.\n");
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Accounts for ").append(selected).append(":\n");
        for (BankAccount b : selected.getAccounts()) {
            sb.append(" - ").append(b).append("\n");
        }
        outputTextArea.appendText(sb.toString());
    }

    @FXML
    private void onPrintAllPersons(ActionEvent event) {
        StringBuilder sb = new StringBuilder();
        for (Person p : appModel.getpersonrRegister().getAllPersons()) {
            sb.append(p).append(" (accounts: ").append(p.getNumberOfAccounts()).append(")\n");
        }
        outputTextArea.appendText(sb.toString());
    }

    @FXML
    private void onClearOutput(ActionEvent event) {
        outputTextArea.clear();
    }
}