module javafx.bank {
    exports se.lu.ics.model;
    exports se.lu.ics;
    requires javafx.fxml;
    requires javafx.controls;
    requires transitive javafx.graphics;
    opens se.lu.ics.controllers to javafx.fxml;
}
