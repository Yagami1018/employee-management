package cu.uho.workers;

import static cu.uho.workers.controller.common.WindowManager.installCloseGuard;
import static cu.uho.workers.controller.common.WindowManager.lockMinSize;
import static cu.uho.workers.controller.common.WindowManager.setWindow;

import java.io.IOException;

import cu.uho.workers.controller.main.MainController;
import cu.uho.workers.document.WorkerDocument;
import cu.uho.workers.i18n.I18n;
import cu.uho.workers.service.WorkerService;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

public class App extends Application {

	public static final int[] ICON_RESOLUTIONS = { 16, 32, 48, 64, 128, 256 };
	public static final String ICON_PATH = "/cu/uho/workers/view/worker-%d.png";

	@Override
	public void start(Stage stage) throws IOException {
		var document = new WorkerDocument(new WorkerService());
		var scene = new Scene(MainController.createView(document));
		stage.setScene(scene);
		for (int s : ICON_RESOLUTIONS) {
			stage.getIcons().add(new Image(App.class.getResourceAsStream(ICON_PATH.formatted(s))));
		}
		setWindow(stage);
		installCloseGuard(stage, document);
		stage.setTitle(I18n.get("app.title"));
		stage.show();
		lockMinSize(stage);
	}

	public static void main(String[] args) {
		launch(args);
	}

}
