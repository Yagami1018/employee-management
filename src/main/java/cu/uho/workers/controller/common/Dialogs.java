package cu.uho.workers.controller.common;

import cu.uho.workers.App;
import cu.uho.workers.i18n.I18n;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.ButtonType;
import javafx.scene.image.Image;
import javafx.stage.Stage;

public final class Dialogs {

    private static Alert a;
    private static ButtonType yes, no;

    private Dialogs() {
    }

    public static void show(AlertType type, String msg) {
        createAlert(type, msg).showAndWait();
    }

    public static boolean confirm(String prompt) {
        yes = new ButtonType(I18n.get("button.yes"), ButtonData.YES);
        no = new ButtonType(I18n.get("button.no"), ButtonData.NO);
        return createAlert(AlertType.CONFIRMATION, prompt, yes, no).showAndWait().filter(b -> b == yes).isPresent();
    }

    private static Alert createAlert(AlertType type, String msg) {
        a = new Alert(type, msg);
        a.getDialogPane().setStyle(ThemeManager.getCurrentTheme().getBase());
        a.setTitle(null);
        a.setHeaderText(null);
        var stage = (Stage) a.getDialogPane().getScene().getWindow();
        for (int res : App.ICON_RESOLUTIONS) {
            stage.getIcons().add(new Image(Dialogs.class.getResourceAsStream(App.ICON_PATH.formatted(res))));
        }
        return a;
    }

    private static Alert createAlert(AlertType type, String msg, ButtonType btn1, ButtonType btn2) {
        createAlert(type, msg);
        a.getButtonTypes().setAll(btn1, btn2);
        return a;
    }

}
