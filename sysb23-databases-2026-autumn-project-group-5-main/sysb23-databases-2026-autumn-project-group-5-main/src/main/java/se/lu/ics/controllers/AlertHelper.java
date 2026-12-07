package se.lu.ics.controllers;
import javafx.scene.control.Alert;
import javafx.scene.layout.Region;

/**
 * Shows pop-up messages to the user. 
 * So error messages look the same everywhere.
 */
public class AlertHelper {

    public static void showError(String message) {
        showAlert(Alert.AlertType.ERROR, "Error", message);
    }

    public static void showInformation(String message) {
        showAlert(Alert.AlertType.INFORMATION, "Information", message);
    }

    private static void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        alert.showAndWait();
    }
}
