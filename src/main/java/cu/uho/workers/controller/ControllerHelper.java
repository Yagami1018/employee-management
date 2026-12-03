package cu.uho.workers.controller;

import java.io.File;
import java.io.IOException;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;

import cu.uho.workers.i18n.I18n;
import cu.uho.workers.model.Worker;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Label;
import javafx.stage.Modality;
import javafx.stage.Stage;

public final class ControllerHelper {

	private static String statusKey;
	private static Object[] statusArgs = new Object[0];

	private ControllerHelper() {
	}

	public static void show(Node n, boolean on) {
		n.setVisible(on);
		n.setManaged(on);
	}

	public static void makeReadOnly(Node... nodes) {
		for (Node node : nodes) {
			node.setMouseTransparent(true);
			node.setFocusTraversable(false);
		}
	}

	private static <C> Optional<C> showModal(String fxml, String title, Consumer<C> init) {
		try {
			var loader = new FXMLLoader(ControllerHelper.class.getResource("/cu/uho/workers/view/" + fxml),
					I18n.getBundle());
			Parent root = loader.load();
			ThemeManager.switchTheme(root);
			C controller = loader.getController();
			init.accept(controller);

			var stage = new Stage();
			WindowManager.lockMinSize(stage);
			stage.setTitle(title);
			stage.initOwner(WindowManager.getWindow());
			stage.initModality(Modality.WINDOW_MODAL);
			stage.setScene(new Scene(root));
			stage.showAndWait();
			return Optional.of(controller);
		} catch (IOException e) {
			Dialogs.show(AlertType.ERROR, e.getMessage());
			return Optional.empty();
		}
	}

	public static Optional<Worker> openForm(Worker toEdit) {
		return showModal("worker-form.fxml", I18n.get(toEdit == null ? "form.title.add" : "form.title.edit"),
				(WorkerFormController c) -> c.setWorker(toEdit)).flatMap(WorkerFormController::getResult);
	}

	public static void showDetails(Worker toShow) {
		showModal("details.fxml", I18n.get("details.title"), (DetailsController c) -> c.setWorker(toShow));
	}

	public static File chooseFile(boolean forSaving) {
		return showModal("file-dialog.fxml", I18n.get(forSaving ? "file.save.title" : "file.load.title"),
				(FileDialogController c) -> c.setup(forSaving)).map(FileDialogController::getResult).orElse(null);
	}

	public static boolean switchLanguage(Locale locale) {
		if (I18n.getLocale() != locale) {
			I18n.setLocale(locale);
			return true;
		}
		return false;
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
