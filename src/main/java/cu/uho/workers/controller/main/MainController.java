package cu.uho.workers.controller.main;

import static cu.uho.workers.controller.common.ControllerHelper.line;
import static cu.uho.workers.controller.common.ControllerHelper.setStatus;
import static cu.uho.workers.controller.common.ControllerHelper.showStatus;
import static cu.uho.workers.controller.common.ControllerHelper.switchLanguage;
import static cu.uho.workers.controller.common.ThemeManager.switchTheme;
import static cu.uho.workers.controller.common.WindowManager.reloadWindow;
import static cu.uho.workers.controller.file.FileDialogController.chooseFile;
import static cu.uho.workers.controller.form.DetailsController.showDetails;
import static cu.uho.workers.controller.form.WorkerFormController.openForm;
import static cu.uho.workers.controller.main.QueryPanel.setupWorkerSelector;
import static cu.uho.workers.controller.main.QueryPanel.showAgeAverage;
import static cu.uho.workers.controller.main.QueryPanel.showAnirAverage;
import static cu.uho.workers.controller.main.QueryPanel.showRank;
import static cu.uho.workers.controller.main.QueryPanel.showShiftsCount;
import static cu.uho.workers.controller.main.QueryPanel.toggleReserveManagers;
import static cu.uho.workers.controller.main.TableSetup.setupManagersTable;
import static cu.uho.workers.controller.main.TableSetup.setupWorkersColumns;
import static cu.uho.workers.controller.main.TableSetup.setupWorkersFilter;

import java.io.IOException;

import cu.uho.workers.controller.common.Dialogs;
import cu.uho.workers.controller.common.Theme;
import cu.uho.workers.i18n.I18n;
import cu.uho.workers.model.Manager;
import cu.uho.workers.model.Worker;
import cu.uho.workers.service.DuplicateWorkerException;
import cu.uho.workers.service.WorkerService;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Spinner;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.WindowEvent;

public class MainController {

	// #region Static Fields
	/**
	 * This method creates the scene graph from the view and and returns it to be
	 * used for the Stage (Window).
	 *
	 * @param service
	 *                    the worker service that provides the workers list and
	 *                    methods to query data from it, ensuring that business
	 *                    logic stays untangled from the controller.
	 * @return the root node (Parent) containing a hierarchy of children nodes,
	 *         similar to a DOM (Document Object Model) of a HTML.
	 * @throws IOException
	 */
	public static Parent createView(WorkerService service) throws IOException {
		FXMLLoader loader = new FXMLLoader(MainController.class.getResource("/cu/uho/workers/view/main-view.fxml"),
				I18n.getBundle());
		loader.setControllerFactory(_ -> new MainController(service));
		Parent root = loader.load();
		switchTheme(root);
		return root;
	}

	// #endregion Static Fields

	// #region Instance Fields
	@FXML private MenuItem saveMI, saveAsMI, redoMI, undoMI, newMI, editMI, deleteMI, detailsMI;
	@FXML private TextField searchTF;
	@FXML private TableView<Worker> workerTV;
	@FXML private ComboBox<CategoryFilter> categoryFilterCB;
	@FXML private TableColumn<Worker, String> idCol, nameCol, ageCol, sexCol, addressCol, categoryCol;
	@FXML private TableColumn<Worker, Number> averageCol;
	@FXML private Button newBtn, editBtn, deleteBtn, detailsBtn, managerTViewToggleBtn, redoBtn, undoBtn;
	@FXML private Label statusLbl, shiftsResultLbl, workersAgeResultLbl;
	@FXML private Label workersRankResultLbl, anirAverageResultLbl, managersCadreReserveResultLbl;
	@FXML private TableView<Manager> managerTV;
	@FXML private TableColumn<Manager, String> managersCol, managedAreasCol;
	@FXML private ComboBox<Worker> workersCB;
	@FXML private Spinner<Integer> ageGroupSpinner;
	private final WorkerService service;
	private ObservableList<Worker> workers = FXCollections.observableArrayList();
	private ObservableList<Manager> managers = FXCollections.observableArrayList();
	// #endregion Instance Fields

	private MainController(WorkerService service) {
		this.service = service;
	}

	@FXML
	private void initialize() {
		setupWorkerSelector(workersCB, workers);
		setupWorkersColumns(idCol, nameCol, ageCol, sexCol, addressCol, categoryCol, averageCol);
		setupWorkersFilter(workerTV, workers, categoryFilterCB, searchTF);
		setupManagersTable(managerTV, managersCol, managedAreasCol, managers, managersCadreReserveResultLbl);
		BooleanBinding noSelection = workerTV.getSelectionModel().selectedItemProperty().isNull();
		refresh();
		undoBtn.disableProperty().bind(service.canUndoProperty().not());
		redoBtn.disableProperty().bind(service.canRedoProperty().not());
		undoMI.disableProperty().bind(service.canUndoProperty().not());
		redoMI.disableProperty().bind(service.canRedoProperty().not());
		saveMI.disableProperty().bind(service.currentFileProperty().isNull().or(Bindings.isEmpty(workers))
				.or(service.modifiedProperty().not()));
		saveAsMI.disableProperty().bind(Bindings.isEmpty(workers));
		editBtn.disableProperty().bind(noSelection);
		editMI.disableProperty().bind(noSelection);
		deleteBtn.disableProperty().bind(noSelection);
		deleteMI.disableProperty().bind(noSelection);
		detailsBtn.disableProperty().bind(noSelection);
		detailsMI.disableProperty().bind(noSelection);
		showStatus(statusLbl);
	}

	private void refresh() {
		workers.setAll(service.getAll());
		managers.setAll(service.getManagers());
		workerTV.refresh();
	}

	// #region CRUD
	@FXML
	private void onNewWorker() {
		openForm(null).ifPresent(w -> {
			try {
				service.add(w);
				refresh();
				setStatus(statusLbl, "label.status.added", w.getName());
			} catch (DuplicateWorkerException e) {
				Dialogs.show(AlertType.ERROR, I18n.format("enum.ValidationError.DUPLICATED_WORKER_ID", e.getId()));
			}
		});
	}

	@FXML
	private void onEditWorker() {
		Worker oldWorker = workerTV.getSelectionModel().getSelectedItem();
		openForm(oldWorker).ifPresent(newWorker -> {
			service.replace(oldWorker, newWorker);
			refresh();
			setStatus(statusLbl, "label.status.updated", oldWorker.getName());
		});
	}

	@FXML
	private void onDeleteWorker() {
		if (!Dialogs.confirm(I18n.get("confirm.deletion"))) {
			return;
		}
		var selected = workerTV.getSelectionModel().getSelectedItem();
		service.remove(selected);
		refresh();
		setStatus(statusLbl, "label.status.deleted", selected.getName());
	}

	@FXML
	private void onDetailsWorker() {
		showDetails(workerTV.getSelectionModel().getSelectedItem());
	}
	// #endregion CRUD

	// #region File Menu
	@FXML
	private void onSave() {
		try {
			service.save();
			setStatus(statusLbl, "label.status.saved", service.getOpened().toString());
		} catch (IOException e) {
			Dialogs.show(AlertType.ERROR, I18n.get("error.file.save"));
		}
	}

	@FXML
	private void onSaveAs(ActionEvent event) {
		var f = chooseFile(true);
		if (f == null) {
			return;
		}
		try {
			service.save(f.toPath());
			service.currentFileProperty().set(f);
			setStatus(statusLbl, "label.status.saved", f.getPath());
		} catch (IOException e) {
			Dialogs.show(AlertType.ERROR, I18n.get("error.file.save"));
		}
	}

	@FXML
	private void onLoad() {
		var f = chooseFile(false);
		if (f == null) {
			return;
		}
		try {
			service.load(f.toPath());
			refresh();
			service.currentFileProperty().set(f);
			setStatus(statusLbl, "label.status.loaded", f.getPath());
		} catch (IOException | ClassNotFoundException e) {
			Dialogs.show(AlertType.ERROR, e.getMessage());
		}
	}

	@FXML
	private void onClose() {
		var window = workerTV.getScene().getWindow();
		window.fireEvent(new WindowEvent(window, WindowEvent.WINDOW_CLOSE_REQUEST));
	}

	// #endregion File Menu

	// #region Options Menu
	@FXML
	private void onSpanish() {
		if (switchLanguage(I18n.SPANISH)) {
			reloadWindow(service);
		}
	}

	@FXML
	private void onEnglish() {
		if (switchLanguage(I18n.ENGLISH)) {
			reloadWindow(service);
		}
	}

	@FXML
	private void onDark() {
		switchTheme(workerTV.getScene().getRoot(), Theme.DARK);
	}

	@FXML
	private void onLight() {
		switchTheme(workerTV.getScene().getRoot(), Theme.LIGHT);
	}

	// #endregion Options Menu

	// #region Help Menu
	@FXML
	private void onAbout() {
		var authors = String.join("\n", "\nHector Alejandro Cuza Leyva", "Thomas", "Alberto");
		var text = String.join("\n",
				line("help.about.description.key", I18n.get("help.about.description.value")),
				"Java: 25 LTS",
				"JavaFX: 25",
				"Version: 1.0\n",
				line("help.about.authors", authors),
				"\nCuba, UHO Oscar Lucero Moya");
		Dialogs.show(AlertType.INFORMATION, text);
	}

	// #endregion Help Menu

	// #region Queries
	@FXML
	private void onCalculateAge() {
		showAgeAverage(service, ageGroupSpinner.getValue(), workersAgeResultLbl);
	}

	@FXML
	private void onCountShifts() {
		showShiftsCount(service, shiftsResultLbl);
	}

	@FXML
	private void onShowRank() {
		showRank(service, workersCB.getSelectionModel().getSelectedItem(), workersRankResultLbl);
	}

	@FXML
	private void onCalculateAverageANIR() {
		showAnirAverage(service, anirAverageResultLbl);
	}

	@FXML
	private void onConsultReserveManagers() {
		toggleReserveManagers(managerTViewToggleBtn, managerTV, managers, managersCadreReserveResultLbl);
	}
	// #endregion Queries

	@FXML
	private void onRedo() {
		service.redo();
		refresh();
		setStatus(statusLbl, "label.status.redone");
	}

	@FXML
	private void onUndo() {
		service.undo();
		refresh();
		setStatus(statusLbl, "label.status.undone");
	}

}
