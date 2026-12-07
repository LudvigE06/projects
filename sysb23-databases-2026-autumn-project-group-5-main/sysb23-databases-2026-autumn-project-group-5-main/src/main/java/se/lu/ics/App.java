package se.lu.ics;

import javafx.application.Application;
import javafx.stage.Stage;
import se.lu.ics.controllers.AppController;

public class App extends Application {

    @Override
    public void start(Stage primaryStage) {
        AppController appController = new AppController(primaryStage);
        appController.showMainView();

    }

    public static void main(String[] args) {
        launch(args);

    }

}
