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

import java.io.IOException;
import java.util.function.Predicate;

import cu.uho.workers.controller.common.Dialogs;
import cu.uho.workers.controller.common.Theme;
import cu.uho.workers.document.WorkerDocument;
import cu.uho.workers.i18n.I18n;
import cu.uho.workers.model.Category;
import cu.uho.workers.model.Manager;
import cu.uho.workers.model.Worker;
import cu.uho.workers.service.DuplicateWorkerException;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.ReadOnlyDoubleWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TableCell;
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
	public static Parent createView(WorkerDocument document) throws IOException {
		FXMLLoader loader = new FXMLLoader(MainController.class.getResource("/cu/uho/workers/view/main-view.fxml"),
				I18n.getBundle());
		loader.setControllerFactory(type -> {
			if (type == MainController.class) {
				return new MainController(document);
			}
			try {
				return type.getDeclaredConstructor().newInstance();
			} catch (ReflectiveOperationException e) {
				throw new IllegalArgumentException(e);
			}
		});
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
	@FXML private Button newBtn, editBtn, deleteBtn, detailsBtn, redoBtn, undoBtn;
	@FXML private Label statusLbl;
	@FXML private QueriesController queriesController;
	private final WorkerDocument document;
	private ObservableList<Worker> workers = FXCollections.observableArrayList();
	private ObservableList<Manager> managers = FXCollections.observableArrayList();
	// #endregion Instance Fields

	private MainController(WorkerDocument document) {
		this.document = document;
	}

	@FXML
	private void initialize() {
		queriesController.setup(document, workers, managers);
		setupWorkersColumns();
		setupWorkersFilter();
		BooleanBinding noSelection = workerTV.getSelectionModel().selectedItemProperty().isNull();
		refresh();
		undoBtn.disableProperty().bind(document.canUndoProperty().not());
		redoBtn.disableProperty().bind(document.canRedoProperty().not());
		undoMI.disableProperty().bind(document.canUndoProperty().not());
		redoMI.disableProperty().bind(document.canRedoProperty().not());
		saveMI.disableProperty().bind(document.currentFileProperty().isNull().or(Bindings.isEmpty(workers))
				.or(document.modifiedProperty().not()));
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
		workers.setAll(document.getAll());
		managers.setAll(document.getManagers());
		workerTV.refresh();
	}

	// #region CRUD
	@FXML
	private void onNewWorker() {
		openForm(null).ifPresent(w -> {
			try {
				document.add(w);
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
			document.replace(oldWorker, newWorker);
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
		document.remove(selected);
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
			document.save();
			setStatus(statusLbl, "label.status.saved", document.currentFileProperty().getValue().toString());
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
			document.saveAs(f.toPath());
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
			document.load(f.toPath());
			refresh();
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
			reloadWindow(document);
		}
	}

	@FXML
	private void onEnglish() {
		if (switchLanguage(I18n.ENGLISH)) {
			reloadWindow(document);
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

	/**
	 * Maps each column to one field of the worker base class, wrapping them in
	 * ReadOnly(String|Double)Wrappers, and uses a cell factory to format the
	 * average into
	 * 2 floating point decimals.
	 */
	private void setupWorkersColumns() {
		idCol.setCellValueFactory(w -> new ReadOnlyStringWrapper(w.getValue().getId()));
		nameCol.setCellValueFactory(w -> new ReadOnlyStringWrapper(w.getValue().getName()));
		ageCol.setCellValueFactory(w -> new ReadOnlyStringWrapper(String.valueOf(w.getValue().getAge())));
		sexCol.setCellValueFactory(w -> new ReadOnlyStringWrapper(I18n.label(w.getValue().getSex())));
		addressCol.setCellValueFactory(w -> new ReadOnlyStringWrapper(w.getValue().getAddress()));
		categoryCol.setCellValueFactory(w -> new ReadOnlyStringWrapper(I18n.label(w.getValue().getCategory())));
		averageCol.setCellValueFactory(w -> new ReadOnlyDoubleWrapper(w.getValue().getAverage()));

		averageCol.setCellFactory(_ -> new TableCell<>() {

			@Override
			protected void updateItem(Number v, boolean isEmpty) {
				super.updateItem(v, isEmpty);
				setText(isEmpty || v == null ? null : I18n.decimal(v.doubleValue(), 2));
			};

		});
	}

	/**
	 * Fills the category Combo Box (first entry is "all" using a null category),
	 * wraps the workers list into a FilteredList and them into a SortedList that
	 * follows the table's column comparator. The filter reacts to the category
	 * selection and to the text of the search field.
	 */
	private void setupWorkersFilter() {

		categoryFilterCB.getItems().add(new CategoryFilter(null));

		for (Category category : Category.values()) {
			categoryFilterCB.getItems().add(new CategoryFilter(category));
		}
		categoryFilterCB.getSelectionModel().selectFirst();

		var filtered = new FilteredList<>(workers, w -> true);
		var sorted = new SortedList<>(filtered);
		sorted.comparatorProperty().bind(workerTV.comparatorProperty());
		workerTV.setItems(sorted);

		Runnable applyFilter = () -> {
			CategoryFilter selected = categoryFilterCB.getSelectionModel().getSelectedItem();
			Category category = selected == null ? null : selected.category();
			String text = searchTF.getText() == null ? "" : searchTF.getText().strip().toLowerCase();

			Predicate<Worker> matchesCategory = worker -> worker.getCategory() == category;
			Predicate<Worker> matchesName = worker -> worker.getName().toLowerCase().contains(text);
			Predicate<Worker> matchesId = worker -> worker.getId().contains(text);

			filtered.setPredicate(worker -> (category == null || matchesCategory.test(worker))
					&& (text.isEmpty() || matchesName.or(matchesId).test(worker)));
		};

		categoryFilterCB.valueProperty().addListener((_, _, _) -> applyFilter.run());
		searchTF.textProperty().addListener((_, _, _) -> applyFilter.run());
	}

	@FXML
	private void onRedo() {
		document.redo();
		refresh();
		setStatus(statusLbl, "label.status.redone");
	}

	@FXML
	private void onUndo() {
		document.undo();
		refresh();
		setStatus(statusLbl, "label.status.undone");
	}

}
