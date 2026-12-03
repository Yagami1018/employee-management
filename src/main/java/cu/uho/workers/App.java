package cu.uho.workers;

import static cu.uho.workers.controller.WindowManager.installCloseGuard;
import static cu.uho.workers.controller.WindowManager.lockMinSize;
import static cu.uho.workers.controller.WindowManager.setWindow;

import java.io.IOException;

import cu.uho.workers.controller.MainController;
import cu.uho.workers.i18n.I18n;
import cu.uho.workers.service.WorkerService;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class App extends Application {

	@Override
	public void start(Stage stage) throws IOException {
		var service = new WorkerService();
		var scene = new Scene(MainController.createView(service));
		stage.setScene(scene);
		setWindow(stage);
		installCloseGuard(stage, service);
		stage.setTitle(I18n.get("app.title"));
		stage.show();
		lockMinSize(stage);
	}

	public static void main(String[] args) {
		launch(args);
	}

}
