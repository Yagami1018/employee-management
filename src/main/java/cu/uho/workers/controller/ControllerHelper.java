package cu.uho.workers.controller;

import java.io.File;
import java.io.IOException;
import java.util.Locale;
import java.util.Optional;

import cu.uho.workers.i18n.I18n;
import cu.uho.workers.model.Worker;
import cu.uho.workers.service.WorkerService;
import javafx.application.ColorScheme;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Label;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

public final class ControllerHelper {

	private static final ColorScheme COLOR_SCHEME_SYSTEM = Platform.getPreferences().getColorScheme();
	private static Theme currentTheme = COLOR_SCHEME_SYSTEM == ColorScheme.LIGHT ? Theme.LIGHT : Theme.DARK;
	private static Window window;
	private static String statusKey;
	private static Object[] statusArgs = new Object[0];

	private ControllerHelper() {
	}

	public static Theme getCurrentTheme() {
		return currentTheme;
	}

	public static void show(Node n, boolean on) {
		n.setVisible(on);
		n.setManaged(on);
	}

	static void makeReadOnly(Node... nodes) {
		for (Node node : nodes) {
			node.setMouseTransparent(true);
			node.setFocusTraversable(false);
		}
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

	public static void installCloseGuard(Stage stage, WorkerService service) {
		stage.setOnCloseRequest(e -> {
			if (service.modifiedProperty().get() && !Dialogs.confirm(I18n.get("confirm.close"))) {
				e.consume();
			}
		});
	}

	public static Optional<Worker> openForm(Worker toEdit) {
		try {
			var loader = new FXMLLoader(ControllerHelper.class.getResource("/cu/uho/workers/view/worker-form.fxml"),
					I18n.getBundle());
			Parent root = loader.load();
			switchTheme(root);
			WorkerFormController form = loader.getController();
			form.setWorker(toEdit);

			var stage = new Stage();
			stage.setTitle(I18n.get(toEdit == null ? "form.title.add" : "form.title.edit"));
			stage.initOwner(window);
			stage.initModality(Modality.WINDOW_MODAL);
			stage.setScene(new Scene(root));
			lockMinSize(stage);
			stage.showAndWait();
			return form.getResult();
		} catch (IOException e) {
			Dialogs.show(AlertType.ERROR, e.getMessage());
			return Optional.empty();
		}
	}

	public static void showDetails(Worker toShow) {
		try {
			var loader = new FXMLLoader(ControllerHelper.class.getResource("/cu/uho/workers/view/details.fxml"),
					I18n.getBundle());
			Parent root = loader.load();
			switchTheme(root);
			DetailsController details = loader.getController();
			details.setWorker(toShow);

			var stage = new Stage();
			stage.setTitle(I18n.get("details.title"));
			stage.initOwner(window);
			stage.initModality(Modality.WINDOW_MODAL);
			stage.setScene(new Scene(root));
			lockMinSize(stage);
			stage.showAndWait();
		} catch (IOException e) {
			Dialogs.show(AlertType.ERROR, e.getMessage());
		}
	}

	public static File chooseFile(boolean forSaving) {
		try {
			var loader = new FXMLLoader(ControllerHelper.class.getResource("/cu/uho/workers/view/file-dialog.fxml"),
					I18n.getBundle());
			Parent root = loader.load();
			switchTheme(root);
			FileDialogController dialog = loader.getController();
			dialog.setup(forSaving);

			var stage = new Stage();
			stage.setTitle(I18n.get(forSaving ? "file.save.title" : "file.load.title"));
			stage.initOwner(window);
			stage.initModality(Modality.WINDOW_MODAL);
			stage.setScene(new Scene(root));
			stage.setMinWidth(480);
			stage.setMinHeight(320);
			stage.showAndWait();
			return dialog.getResult();
		} catch (IOException e) {
			Dialogs.show(AlertType.ERROR, e.getMessage());
			return null;
		}
	}

	public static void setWindow(Window window) {
		ControllerHelper.window = window;
	}

	public static boolean switchLanguage(Locale locale) {
		if (I18n.getLocale() != locale) {
			I18n.setLocale(locale);
			return true;
		}
		return false;
	}

	public static void switchTheme(Parent parent, Theme theme) {
		if (currentTheme != theme) {
			ControllerHelper.currentTheme = theme;
			parent.getStyleClass().removeAll(Theme.LIGHT.getStyleClass(), Theme.DARK.getStyleClass());
			parent.getStyleClass().add(theme.getStyleClass());
		}
	}

	public static void switchTheme(Parent parent) {
		parent.getStyleClass().removeAll(Theme.LIGHT.getStyleClass(), Theme.DARK.getStyleClass());
		parent.getStyleClass().add(currentTheme.getStyleClass());
	}

	public static void reloadWindow(WorkerService service) {
		try {
			var scene = new Scene(MainController.createView(service));
			switchTheme(scene.getRoot());
			var stage = (Stage) window;
			stage.setTitle(I18n.get("app.title"));
			stage.setScene(scene);
		} catch (IOException e) {
			Dialogs.show(AlertType.ERROR, e.getMessage());
		}
	}

	public static String line(String labelKey, Object value) {
		return I18n.get(labelKey) + ": " + value;
	}

	public static void setStatus(Label lbl, String key, Object... args) {
		statusKey = key;
		statusArgs = args;
		showStatus(lbl);
	}

	public static void showStatus(Label lbl) {
		lbl.setText(statusKey == null ? I18n.get("label.status.ready") : I18n.format(statusKey, statusArgs));
	}

}
