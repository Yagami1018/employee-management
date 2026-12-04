package cu.uho.workers.controller.main;

import static cu.uho.workers.controller.common.ControllerHelper.show;

import cu.uho.workers.document.WorkerDocument;
import cu.uho.workers.i18n.I18n;
import cu.uho.workers.model.Manager;
import cu.uho.workers.model.Worker;
import cu.uho.workers.service.WorkerService;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.util.StringConverter;

/**
 * Controller of the "Queries" tab. Its view (queries-view.fxml) is included in
 * main-view.fxml with fx:include, so these widgets belong to this controller
 * and MainController never sees them; it only hands over the data in
 * {@link #setup(WorkerService, ObservableList, ObservableList)}.
 */
public class QueriesController {

	@FXML private Spinner<Integer> ageGroupSpinner;
	@FXML private ComboBox<Worker> workersCB;
	@FXML private Button managerTViewToggleBtn;
	@FXML private Label workersAgeResultLbl, shiftsResultLbl, workersRankResultLbl;
	@FXML private Label anirAverageResultLbl, managersCadreReserveResultLbl;
	@FXML private TableView<Manager> managerTV;
	@FXML private TableColumn<Manager, String> managersCol, managedAreasCol;

	private WorkerDocument document;
	private FilteredList<Manager> reserve;

	/** Runs when this FXML finishes loading, before the data exists. */
	@FXML
	private void initialize() {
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
		managersCol.setCellValueFactory(m -> new ReadOnlyStringWrapper(m.getValue().getName()));
		managedAreasCol.setCellValueFactory(m -> new ReadOnlyStringWrapper(m.getValue().getManagedArea()));
	}

	/**
	 * Called by MainController once it has the data. The lists are the same
	 * observable ones the main window refreshes, so everything here stays in sync.
	 */
	public void setup(WorkerDocument document, ObservableList<Worker> workers, ObservableList<Manager> managers) {
		this.document = document;
		workersCB.setItems(workers);

		// Only managers in cadre reserve are listed
		reserve = new FilteredList<>(managers, Manager::isInCadreReserve);
		var sorted = new SortedList<>(reserve);
		sorted.comparatorProperty().bind(managerTV.comparatorProperty());
		managerTV.setItems(sorted);
		reserve.addListener((ListChangeListener<Manager>) _ -> updateReserveLabel());
	}

	@FXML
	private void onCalculateAge() {
		int group = ageGroupSpinner.getValue();
		int ageAverage = document.service().laborersAgeAverageQuery(group);
		workersAgeResultLbl.setText(ageAverage == 0 ? I18n.format("result.age.none", group)
				: I18n.format("result.age", ageAverage));
	}

	@FXML
	private void onCountShifts() {
		int count = document.service().laborersShiftingCountQuery();
		shiftsResultLbl.setText(I18n.format(count == 0 ? "result.shifts.none" : "result.shifts", count));
	}

	@FXML
	private void onShowRank() {
		Worker w = workersCB.getSelectionModel().getSelectedItem();
		if (w == null) {
			workersRankResultLbl.setText(I18n.get("result.rank.select"));
			return;
		}
		int ranking = document.service().workersRankingQuery(w);
		int categorySize = document.service().workersSameCategoryCount(w);
		workersRankResultLbl.setText(I18n.format("result.rank", ranking, categorySize,
				I18n.label(w.getCategory()).toLowerCase(), w.getAverage()));
	}

	@FXML
	private void onCalculateAverageANIR() {
		double anirAverage = document.service().averageANIRQuery();
		anirAverageResultLbl
				.setText(anirAverage == 0 ? I18n.get("result.anir.none") : I18n.format("result.anir", anirAverage));
	}

	/** Shows or hides the table. The table itself tells which state it is in. */
	@FXML
	private void onConsultReserveManagers() {
		boolean wasShowing = managerTV.isVisible();
		show(managerTV, !wasShowing);
		managerTViewToggleBtn.setText(I18n.get(wasShowing ? "query.consult" : "query.hide"));
		if (!wasShowing) {
			updateReserveLabel();
		}
	}

	private void updateReserveLabel() {
		int inReserve = reserve.size();
		managersCadreReserveResultLbl.setText(inReserve != 0 ? I18n.format("result.reserve.total", inReserve)
				: I18n.get("result.reserve.none"));
	}

}
