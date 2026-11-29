package cu.uho.workers.controller;

import static cu.uho.workers.controller.ControllerHelper.chooseFile;
import static cu.uho.workers.controller.ControllerHelper.line;
import static cu.uho.workers.controller.ControllerHelper.reloadWindow;
import static cu.uho.workers.controller.ControllerHelper.switchLanguage;
import static cu.uho.workers.controller.ControllerHelper.switchTheme;
import static cu.uho.workers.controller.ControllerHelper.yesNo;

import java.io.File;
import java.io.IOException;
import java.util.Optional;
import java.util.function.Predicate;

import cu.uho.workers.controller.ControllerHelper.Dialogs;
import cu.uho.workers.i18n.I18n;
import cu.uho.workers.model.Category;
import cu.uho.workers.model.Laborer;
import cu.uho.workers.model.Manager;
import cu.uho.workers.model.Technician;
import cu.uho.workers.model.Worker;
import cu.uho.workers.service.DuplicateWorkerException;
import cu.uho.workers.service.WorkerService;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyDoubleWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Spinner;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.StringConverter;

public class MainController {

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

	private final WorkerService service;
	private ObservableList<Worker> items = FXCollections.observableArrayList();
	private FilteredList<Worker> filtered;
	private BooleanProperty modified = new SimpleBooleanProperty(false);
	private ObjectProperty<File> currentFile = new SimpleObjectProperty<>(null);
	@FXML private MenuItem saveMI, saveAsMI;
	@FXML private TextField searchTF;
	@FXML private TableView<Worker> workerTV;
	@FXML private ComboBox<CategoryFilter> categoryFilterCB;
	@FXML private TableColumn<Worker, String> idCol, nameCol, ageCol, sexCol, addressCol, categoryCol;
	@FXML private TableColumn<Worker, Number> averageCol;
	@FXML private Button newBtn, editBtn, deleteBtn, detailsBtn;
	@FXML private Label statusLbl, shiftsResultLbl, workersAgeResultLbl;
	@FXML private Label workersRankResultLbl, anirAverageResultLbl, managersCadreReserveResultLbl;
	@FXML private TableView<Manager> managerTV;
	@FXML private TableColumn<Manager, String> managersCol, managedAreasCol;
	@FXML private ComboBox<Worker> workersCB;
	@FXML private Spinner<Integer> ageGroupSpinner;

	private MainController(WorkerService service) {
		this.service = service;
	}

	/**
	 * Method that applies filter to workers against category selection from the
	 * category filter Combo Box and text entered in the search text field.
	 */
	private void applyFilter() {
		CategoryFilter selected = categoryFilterCB.getSelectionModel().getSelectedItem();
		Category category = selected == null ? null : selected.category();
		String text = searchTF.getText() == null ? "" : searchTF.getText().strip().toLowerCase();

		Predicate<Worker> matchesCategory = worker -> worker.getCategory() == category;
		Predicate<Worker> matchesName = worker -> worker.getName().toLowerCase().contains(text);
		Predicate<Worker> matchesId = worker -> worker.getId().contains(text);

		filtered.setPredicate(worker -> (category == null || matchesCategory.test(worker))
				&& (text.isEmpty() || matchesName.or(matchesId).test(worker)));
	}

	@FXML
	private void initialize() {
		setupTable();
		setupFilter();
		setupQueries();
		BooleanBinding noSelection = workerTV.getSelectionModel().selectedItemProperty().isNull();
		items.addListener((ListChangeListener<Worker>) c -> modified.set(true));
		saveMI.disableProperty().bind(currentFile.isNull().or(Bindings.isEmpty(items)).or(modified.not()));
		saveAsMI.disableProperty().bind(Bindings.isEmpty(items));
		editBtn.disableProperty().bind(noSelection);
		deleteBtn.disableProperty().bind(noSelection);
		detailsBtn.disableProperty().bind(noSelection);
		refresh();
	}

	private void refresh() {
		items.setAll(service.getAll());
		workerTV.refresh();
	}

	@FXML
	private void onClose() {
		if (modified.get()) {
			if (!Dialogs.confirm(I18n.get("confirm.close"))) {
				return;
			}
		}
		Platform.exit();
	}

	@FXML
	private void onDark() {
		switchTheme(workerTV.getScene().getRoot(), Theme.DARK);
	}

	@FXML
	private void onEnglish() {
		if (switchLanguage(I18n.ENGLISH)) {
			reloadWindow(service);
		}
	}

	@FXML
	private void onLight() {
		switchTheme(workerTV.getScene().getRoot(), Theme.LIGHT);
	}

	@FXML
	private void onNewWorker() {
		openForm(null).ifPresent(w -> {
			try {
				service.add(w);
				refresh();
				statusLbl.setText(I18n.format("label.status.added", w.getName()));
			} catch (DuplicateWorkerException e) {
				Dialogs.show(AlertType.ERROR, I18n.format("enum.ValidationError.DUPLICATED_WORKER_ID", e.getId()));
			}
		});
	}

	@FXML
	private void onSpanish() {
		if (switchLanguage(I18n.SPANISH)) {
			reloadWindow(service);
		}
	}

	private Optional<Worker> openForm(Worker toEdit) {
		try {
			var loader = new FXMLLoader(getClass().getResource("/cu/uho/workers/view/worker-form.fxml"),
					I18n.getBundle());
			Parent root = loader.load();
			switchTheme(root);
			WorkerFormController form = loader.getController();
			form.setWorker(toEdit);

			var stage = new Stage();
			stage.setTitle(I18n.get(toEdit == null ? "form.title.add" : "form.title.edit"));
			stage.initOwner(workerTV.getScene().getWindow());
			stage.initModality(Modality.WINDOW_MODAL);
			stage.setScene(new Scene(root));
			stage.showAndWait();
			return form.getResult();
		} catch (IOException e) {
			Dialogs.show(AlertType.ERROR, e.getMessage());
			return Optional.empty();
		}
	}

	/**
	 * Method to initialize filters used at the Workers TableView,
	 * first add a null category to the Combo Box represent that workers from all
	 * categories matches, and next put all categories in the Combo Box,
	 * wraps the observable ArrayList into the FilteredList, then wraps again into a
	 * SortedList, which uses the Comparator provided with each column at
	 * the table View.
	 */
	private void setupFilter() {
		categoryFilterCB.getItems().add(new CategoryFilter(null));

		for (Category category : Category.values()) {
			categoryFilterCB.getItems().add(new CategoryFilter(category));
		}
		categoryFilterCB.getSelectionModel().selectFirst();
		filtered = new FilteredList<>(items, w -> true);

		SortedList<Worker> sorted = new SortedList<>(filtered);
		sorted.comparatorProperty().bind(workerTV.comparatorProperty());
		workerTV.setItems(sorted);

		categoryFilterCB.valueProperty().addListener((_, _, _) -> applyFilter());
		searchTF.textProperty().addListener((_, _, _) -> applyFilter());
	}

	private void setupQueries() {
		workersCB.setItems(items);
		workersCB.setConverter(new StringConverter<Worker>() {

			@Override
			public Worker fromString(String string) {
				return null;
			}

			@Override
			public String toString(Worker w) {
				return w == null ? "" : String.format("%s (%s)", w.getName(), w.getId());
			}

		});
	}

	/**
	 * Setup of the table columns, for each column map to one field of the worker
	 * base class, wrapping them in ReadOnly(String|Double)Wrappers, used
	 * setCellFactory to format the average into 2 floating point decimals.
	 */
	private void setupTable() {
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

	@FXML
	private void onDeleteWorker() {
		if (!Dialogs.confirm(I18n.get("confirm.deletion"))) {
			return;
		}
		var selected = workerTV.getSelectionModel().getSelectedItem();
		service.remove(selected);
		refresh();
		statusLbl.setText(I18n.format("label.status.deleted", selected.getName()));
	}

	@FXML
	private void onEditWorker() {
		Worker oldWorker = workerTV.getSelectionModel().getSelectedItem();
		openForm(oldWorker).ifPresent(newWorker -> {
			service.replace(oldWorker, newWorker);
			refresh();
			statusLbl.setText(I18n.format("label.status.updated", oldWorker.getName()));
		});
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
					+ line("details.cadreReserve", m.isInCadreReserve());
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

	/**
	 * CategoryFilter record used at the categoryFilterCB as a wrapper for
	 * enumerated categories, if the wrapped category is null then the value of
	 * categoryFilter is all, using toString for this behavior.
	 *
	 * @param category
	 *                     the category to be wrapped, if its null then the bundle
	 *                     will provide a name.
	 */
	private record CategoryFilter(Category category) {

		@Override
		public String toString() {
			return category == null ? I18n.get("combobox.category.all") : I18n.label(category);
		}

	}

	@FXML
	private void onSave() {
		try {
			service.save();
			modified.set(false);
			statusLbl.setText(I18n.format("label.status.saved", WorkerService.getOpened().toString()));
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
			modified.set(false);
			currentFile.set(f);
			statusLbl.setText(I18n.format("label.status.saved", f.getPath()));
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
			modified.set(false);
			currentFile.set(f);
			statusLbl.setText(I18n.format("label.status.loaded", f.getPath()));
		} catch (IOException | ClassNotFoundException e) {
			Dialogs.show(AlertType.ERROR, e.getMessage());
		}
	}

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

	@FXML
	private void onCalculateAge() {
		int selectedGroup = ageGroupSpinner.getValue();
		int ageAverage = service.laborersAgeAverageQuery(selectedGroup);
		String key = ageAverage == 0 ? "result.age.none" : "result.age";
		workersAgeResultLbl.setText(I18n.format(key, ageAverage == 0 ? selectedGroup : ageAverage));
	}

	@FXML
	private void onCountShifts() {
		int laborersWithRotativeShifts = service.laborersShiftingCountQuery();
		String key = laborersWithRotativeShifts == 0 ? "result.shifts.none" : "result.shifts";
		shiftsResultLbl.setText(I18n.format(key, laborersWithRotativeShifts));
	}

	@FXML
	private void onShowRank() {
		Worker w = workersCB.getSelectionModel().getSelectedItem();
		if (w == null) {
			workersRankResultLbl.setText(I18n.get("result.rank.select"));
			return;
		}
		int ranking = service.workersRankingQuery(w);
		int categorySize = service.workersSameCategoryCount(w);
		workersRankResultLbl
				.setText(I18n.format("result.rank", ranking, categorySize, I18n.label(w.getCategory()).toLowerCase(),
						w.getAverage()));
	}

	@FXML
	private void onCalculateAverageANIR() {
		double anirAverage = service.averageANIRQuery();
		anirAverageResultLbl
				.setText(anirAverage == 0 ? I18n.get("result.anir.none") : I18n.format("result.anir", anirAverage));
	}

	@FXML
	private void onConsultReserveManagers() {
	}

}
