package cu.uho.workers.controller;

import static cu.uho.workers.controller.ControllerHelper.chooseFile;
import static cu.uho.workers.controller.ControllerHelper.line;
import static cu.uho.workers.controller.ControllerHelper.openForm;
import static cu.uho.workers.controller.ControllerHelper.reloadWindow;
import static cu.uho.workers.controller.ControllerHelper.setStatus;
import static cu.uho.workers.controller.ControllerHelper.showStatus;
import static cu.uho.workers.controller.ControllerHelper.switchLanguage;
import static cu.uho.workers.controller.ControllerHelper.switchTheme;
import static cu.uho.workers.controller.ControllerHelper.yesNo;
import static cu.uho.workers.controller.QueryPanel.setupWorkerSelector;
import static cu.uho.workers.controller.QueryPanel.showAgeAverage;
import static cu.uho.workers.controller.QueryPanel.showAnirAverage;
import static cu.uho.workers.controller.QueryPanel.showRank;
import static cu.uho.workers.controller.QueryPanel.showShiftsCount;
import static cu.uho.workers.controller.QueryPanel.toggleReserveManagers;
import static cu.uho.workers.controller.TableSetup.setupManagersTable;
import static cu.uho.workers.controller.TableSetup.setupWorkersColumns;
import static cu.uho.workers.controller.TableSetup.setupWorkersFilter;

import java.io.IOException;

import cu.uho.workers.i18n.I18n;
import cu.uho.workers.model.Laborer;
import cu.uho.workers.model.Manager;
import cu.uho.workers.model.Technician;
import cu.uho.workers.model.Worker;
import cu.uho.workers.service.DuplicateWorkerException;
import cu.uho.workers.service.WorkerService;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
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
		return loader.load();
	}

	// #endregion Static Fields

	// #region Instance Fields
	private final WorkerService service;
	private ObservableList<Worker> workers = FXCollections.observableArrayList();
	private ObservableList<Manager> managers = FXCollections.observableArrayList();
	@FXML private MenuItem saveMI, saveAsMI;
	@FXML private TextField searchTF;
	@FXML private TableView<Worker> workerTV;
	@FXML private ComboBox<CategoryFilter> categoryFilterCB;
	@FXML private TableColumn<Worker, String> idCol, nameCol, ageCol, sexCol, addressCol, categoryCol;
	@FXML private TableColumn<Worker, Number> averageCol;
	@FXML private Button newBtn, editBtn, deleteBtn, detailsBtn, managerTViewToggleBtn;
	@FXML private Label statusLbl, shiftsResultLbl, workersAgeResultLbl;
	@FXML private Label workersRankResultLbl, anirAverageResultLbl, managersCadreReserveResultLbl;
	@FXML private TableView<Manager> managerTV;
	@FXML private TableColumn<Manager, String> managersCol, managedAreasCol;
	@FXML private ComboBox<Worker> workersCB;
	@FXML private Spinner<Integer> ageGroupSpinner;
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
		workers.addListener((ListChangeListener<Worker>) c -> service.modifiedProperty().set(true));
		saveMI.disableProperty().bind(service.currentFileProperty().isNull().or(Bindings.isEmpty(workers))
				.or(service.modifiedProperty().not()));
		saveAsMI.disableProperty().bind(Bindings.isEmpty(workers));
		editBtn.disableProperty().bind(noSelection);
		deleteBtn.disableProperty().bind(noSelection);
		detailsBtn.disableProperty().bind(noSelection);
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
		Worker w = workerTV.getSelectionModel().getSelectedItem();
		String specific = switch (w) {
			case Laborer l -> line("details.salaryGroup", l.getSalaryGroup()) + "\n"
					+ line("details.rotatingShifts", yesNo(l.hasRotatingShifts()));
			case Technician t -> line("details.anirMember", yesNo(t.isAnirMember())) + "\n"
					+ line("details.postgraduateStudies", yesNo(t.hasPostGraduateStudies()));
			case Manager m -> line("details.managedArea", m.getManagedArea()) + "\n"
					+ line("details.cadreReserve", yesNo(m.isInCadreReserve()));
		};
		String text = String.join("\n",
				line("table.col.id", w.getId()),
				line("table.col.name", w.getName()),
				line("table.col.sex", I18n.label(w.getSex())),
				line("table.col.age", w.getAge()),
				line("table.col.address", w.getAddress()),
				line("table.col.category", I18n.label(w.getCategory())),
				specific,
				line("details.evaluations", w.getEvaluations()),
				line("table.col.average", I18n.decimal(w.getAverage(), 2)));
		Dialogs.show(AlertType.INFORMATION, text);
	}
	// #endregion CRUD

	// #region File Menu
	@FXML
	private void onSave() {
		try {
			service.save();
			service.modifiedProperty().set(false);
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
			service.modifiedProperty().set(false);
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
			service.modifiedProperty().set(false);
			service.currentFileProperty().set(f);
			setStatus(statusLbl, "label.status.loaded", f.getPath());
		} catch (IOException | ClassNotFoundException e) {
			Dialogs.show(AlertType.ERROR, e.getMessage());
		}
	}

	@FXML
	private void onClose() {
		if (service.modifiedProperty().get()) {
			if (!Dialogs.confirm(I18n.get("confirm.close"))) {
				return;
			}
		}
		Platform.exit();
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
		toggleReserveManagers(managerTViewToggleBtn, managerTV, managers, anirAverageResultLbl);
	}
	// #endregion Queries

}
