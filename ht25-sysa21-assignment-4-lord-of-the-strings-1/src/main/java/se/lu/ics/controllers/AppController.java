package se.lu.ics.controllers;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import se.lu.ics.model.AppModel;

public class AppController {
    private final Stage primaryStage;
    private final AppModel appModel;

    public AppController(Stage primaryStage, AppModel appModel) {
        this.primaryStage = primaryStage;
        this.appModel = appModel;
    }

    public void showMainView() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/MainView.fxml"));
            Parent root = loader.load();

            Scene scene = new Scene(root);

            scene.getStylesheets().add(getClass().getResource("/fxml/style.css").toExternalForm());

            MainViewController mainController = loader.getController();
            mainController.setAppModel(appModel);

            primaryStage.setScene(scene);
            primaryStage.setTitle("Bank application");
            primaryStage.show();
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
