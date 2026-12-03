package cu.uho.workers.controller.common;

import java.io.IOException;

import cu.uho.workers.controller.main.MainController;
import cu.uho.workers.document.WorkerDocument;
import cu.uho.workers.i18n.I18n;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert.AlertType;
import javafx.stage.Stage;
import javafx.stage.Window;

public final class WindowManager {

    private static Window window;

    public static Window getWindow() {
        return window;
    }

    public static void setWindow(Window window) {
        WindowManager.window = window;
    }

    public static void lockMinSize(Stage stage) {
        Runnable apply = () -> {
            Scene scene = stage.getScene();
            Parent root = scene.getRoot();
            stage.setMinWidth(root.prefWidth(-1) + stage.getWidth() - scene.getWidth());
            stage.setMinHeight(root.prefHeight(-1) + stage.getHeight() - scene.getHeight());
        };
        if (stage.isShowing()) {
            Platform.runLater(apply);
        } else {
            stage.setOnShown(_ -> Platform.runLater(apply));
        }
    }

    public static void reloadWindow(WorkerDocument document) {
        try {
            var scene = new Scene(MainController.createView(document));
            ThemeManager.switchTheme(scene.getRoot());
            var stage = (Stage) window;
            stage.setTitle(I18n.get("app.title"));
            stage.setScene(scene);
        } catch (IOException e) {
            Dialogs.show(AlertType.ERROR, e.getMessage());
        }
    }

    public static void installCloseGuard(Stage stage, WorkerDocument service) {
        stage.setOnCloseRequest(e -> {
            if (service.modifiedProperty().get() && !Dialogs.confirm(I18n.get("confirm.close"))) {
                e.consume();
            }
        });
    }

}