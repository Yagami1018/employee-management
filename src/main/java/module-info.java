module cu.uho.workers {

    requires javafx.controls;
    requires javafx.fxml;
    requires jdk.localedata;
    requires transitive javafx.graphics;

    opens cu.uho.workers.controller.main to javafx.fxml;
    opens cu.uho.workers.controller.form to javafx.fxml;
    opens cu.uho.workers.controller.file to javafx.fxml;

    exports cu.uho.workers;

}
