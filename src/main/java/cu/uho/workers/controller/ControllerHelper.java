package cu.uho.workers.controller;

import java.io.File;
import java.io.IOException;
import java.util.Locale;

import cu.uho.workers.i18n.I18n;
import cu.uho.workers.service.WorkerService;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.ButtonType;
import javafx.stage.FileChooser;
import javafx.stage.FileChooser.ExtensionFilter;
import javafx.stage.Stage;
import javafx.stage.Window;

public final class ControllerHelper {

	private static Theme currentTheme = Theme.LIGHT;
	private static Window window;

	public static boolean switchLanguage(Locale locale) {
		if (I18n.getLocale() != locale) {
			I18n.setLocale(locale);
			return true;
		}
		return false;
	}

	public static File chooseFile(boolean forSaving) {
		FileChooser fc = new FileChooser();
		fc.setTitle(I18n.get(forSaving ? "file.save.title" : "file.load.title"));
		fc.getExtensionFilters().add(new ExtensionFilter(I18n.get("file.filter"), "*.dat"));
		return forSaving ? fc.showSaveDialog(window) : fc.showOpenDialog(window);
	}

	/// @param window
	///                   the window to set
	public static void setWindow(Window window) {
		ControllerHelper.window = window;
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
			var stage = ((Stage) window);
			stage.setTitle(I18n.get("app.title"));
			stage.setScene(scene);
		} catch (IOException e) {
			Dialogs.show(AlertType.ERROR, e.getMessage());
		}
	}

	public static String line(String labelKey, Object value) {
		return I18n.get(labelKey) + ": " + value;
	}

	public static String yesNo(boolean bool) {
		return I18n.get(bool ? "answer.yes" : "answer.no");
	}

	private ControllerHelper() {
	}

	public static class Dialogs {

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
			a.getDialogPane().setStyle(currentTheme.getBase());
			a.setTitle(null);
			a.setHeaderText(null);
			return a;
		}

		private static Alert createAlert(AlertType type, String msg, ButtonType btn1, ButtonType btn2) {
			createAlert(type, msg);
			a.getButtonTypes().setAll(btn1, btn2);
			return a;
		}

	}

}
