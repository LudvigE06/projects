package se.lu.ics.controllers;

import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.TabPane;

public class HomeViewController {

    @FXML
    private Node homeRoot;

    private void openTab(int index) {
        Node node = homeRoot;

        while (node != null && !(node instanceof TabPane)) {
            node = node.getParent();
        }

        if (node instanceof TabPane tabPane) {
            tabPane.getSelectionModel().select(index);
        }
    }

    @FXML
    private void handleOpenCustomers() {
        openTab(1);
    }

    @FXML
    private void handleOpenProducts() {
        openTab(2);
    }

    @FXML
    private void handleOpenOrders() {
        openTab(3);
    }
}