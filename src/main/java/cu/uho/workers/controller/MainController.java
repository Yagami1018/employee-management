package cu.uho.workers.controller;

import cu.uho.workers.i18n.I18n;
import cu.uho.workers.model.Worker;
import cu.uho.workers.model.enums.Category;
import cu.uho.workers.service.DuplicateWorkerException;
import cu.uho.workers.service.WorkerService;
import java.io.IOException;
import java.util.Optional;
import java.util.function.Predicate;
import javafx.application.Platform;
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
import javafx.scene.Scene;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Modality;
import javafx.stage.Stage;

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
	@FXML private TextField searchTF;
	@FXML private TableView<Worker> workerTV;
	@FXML private ComboBox<CategoryFilter> categoryFilterCB;
	@FXML private TableColumn<Worker, String> idCol, nameCol, ageCol, sexCol, addressCol, categoryCol;
	@FXML private TableColumn<Worker, Number> averageCol;
	@FXML private Button newBtn, editBtn, deleteBtn, detailsBtn;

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
		BooleanBinding noSelection = workerTV.getSelectionModel().selectedItemProperty().isNull();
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
		if (ControllerHelper.Dialogs.confirm(I18n.get("confirm.close"))) {
			Platform.exit();
		}
	}

	@FXML
	private void onDark() {
		ControllerHelper.switchTheme(workerTV.getScene().getRoot(), Theme.DARK);
	}

	@FXML
	private void onEnglish() {
		if (ControllerHelper.switchLanguage(I18n.ENGLISH)) {
			ControllerHelper.restartWindow(service, workerTV);
		}
	}

	@FXML
	private void onLight() {
		ControllerHelper.switchTheme(workerTV.getScene().getRoot(), Theme.LIGHT);
	}

	@FXML
	private void onNewWorker() {
		openForm(null).ifPresent(w -> {
			try {
				service.add(w);
				refresh();
			} catch (DuplicateWorkerException e) {
				ControllerHelper.Dialogs.show(AlertType.ERROR, I18n.format(I18n.label(e.getError()), e.getId()));
			}
		});
	}

	@FXML
	private void onSpanish() {
		if (ControllerHelper.switchLanguage(I18n.SPANISH)) {
			ControllerHelper.restartWindow(service, workerTV);
		}
	}

	private Optional<Worker> openForm(Worker toEdit) {
		try {
			var loader = new FXMLLoader(getClass().getResource("/cu/uho/workers/view/worker-form.fxml"),
					I18n.getBundle());
			Parent root = loader.load();
			ControllerHelper.switchTheme(root);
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
			ControllerHelper.Dialogs.show(AlertType.ERROR, e.getMessage());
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
			protected void updateItem(Number value, boolean isEmpty) {
				super.updateItem(value, isEmpty);
				setText(isEmpty || value == null ? null : "%.2f".formatted(value));
			};

		});
	}

	@FXML
	private void onDeleteWorker(ActionEvent event) {
		if (!ControllerHelper.Dialogs.confirm(I18n.get("confirm.deletion"))) {
			return;
		}
		var selected = workerTV.getSelectionModel().getSelectedItem();
		service.remove(selected);
		refresh();
	}

	@FXML
	private void onEditWorker() {
		Worker oldWorker = workerTV.getSelectionModel().getSelectedItem();
		openForm(oldWorker).ifPresent(newWorker -> {
			service.replace(oldWorker, newWorker);
			refresh();
		});
	}

	@FXML
	private void onDetailsWorker(ActionEvent event) {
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

}
