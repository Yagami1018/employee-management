package cu.uho.workers.controller.form;

import static cu.uho.workers.controller.common.ControllerHelper.show;
import static cu.uho.workers.controller.form.EvaluationsEditor.setupEvaluations;
import static cu.uho.workers.controller.form.EvaluationsEditor.setupEvaluationsColumns;

import java.time.Month;
import java.time.Year;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import cu.uho.workers.controller.common.ControllerHelper;
import cu.uho.workers.controller.common.Dialogs;
import cu.uho.workers.i18n.I18n;
import cu.uho.workers.model.Category;
import cu.uho.workers.model.InvalidWorkerDataException;
import cu.uho.workers.model.Laborer;
import cu.uho.workers.model.Manager;
import cu.uho.workers.model.Sex;
import cu.uho.workers.model.Technician;
import cu.uho.workers.model.ValidationError;
import cu.uho.workers.model.Worker;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.RadioButton;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class WorkerFormController {

	private static final int MIN_YEAR = 2000;

	@FXML private ComboBox<Category> categoryCB;
	@FXML private TextField idTF, nameTF, evaluationTF, managedAreaTF;
	@FXML private TextArea addressTA;
	@FXML private ToggleGroup genderGroup;
	@FXML private RadioButton femaleRB, maleRB;
	@FXML private TableView<Evaluation> evaluationsTV;
	@FXML private CheckBox anirMemberChk, postgraduateStudiesChk, rotatingShiftsChk, inCadreReserveChk;
	@FXML private Spinner<Integer> salaryGroupSpinner, yearSpinner;
	@FXML private VBox technicianPane;
	@FXML private GridPane laborerPane, managerPane;
	@FXML private TableColumn<Evaluation, String> monthsCol;
	@FXML private TableColumn<Evaluation, Double> evaluationsCol;
	@FXML private Button editEvaluationBtn, removeEvaluationBtn;
	private final ObservableList<Evaluation> rows = FXCollections.observableArrayList();
	private final Map<Integer, EnumMap<Month, Double>> draft = new HashMap<>();
	private Worker result;

	@FXML
	private void initialize() {
		categoryCB.getItems().addAll(Category.values());
		categoryCB.setConverter(I18n.enumConverter());
		categoryCB.valueProperty().addListener((_, _, newSelect) -> showPanel(newSelect));
		categoryCB.getSelectionModel().selectFirst();
		setupEvaluationsColumns(monthsCol, evaluationsCol);
		evaluationsTV.setItems(rows);
		int current = Year.now().getValue();
		yearSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(MIN_YEAR, current, current));
		yearSpinner.valueProperty().addListener((_, _, _) -> loadRows());
		loadRows();
		setupEvaluations(evaluationsTV, evaluationTF, editEvaluationBtn, removeEvaluationBtn);
	}

	private void showPanel(Category category) {
		show(laborerPane, category == Category.LABORER);
		show(technicianPane, category == Category.TECHNICIAN);
		show(managerPane, category == Category.MANAGER);
	}

	private void loadRows() {
		Map<Month, Double> saved = draft.getOrDefault(yearSpinner.getValue(), new EnumMap<>(Month.class));
		rows.clear();
		for (Month m : Month.values()) {
			rows.add(new Evaluation(m, saved.get(m)));
		}
	}

	public void setWorker(Worker w) {
		if (w == null) {
			return;
		}

		categoryCB.getSelectionModel().select(w.getCategory());
		categoryCB.setDisable(true);
		idTF.setText(w.getId());
		idTF.setDisable(true);
		nameTF.setText(w.getName());
		(w.getSex() == Sex.MALE ? maleRB : femaleRB).setSelected(true);
		addressTA.setText(w.getAddress());

		draft.clear();
		w.getEvaluations().forEach((y, months) -> {
			var copy = new EnumMap<Month, Double>(Month.class);
			copy.putAll(months);
			draft.put(y, copy);
		});
		loadRows();

		switch (w) {
			case Laborer l -> {
				salaryGroupSpinner.getValueFactory().setValue(l.getSalaryGroup());
				rotatingShiftsChk.setSelected(l.hasRotatingShifts());
			}
			case Manager m -> {
				inCadreReserveChk.setSelected(m.isInCadreReserve());
				managedAreaTF.setText(m.getManagedArea());
			}
			case Technician t -> {
				anirMemberChk.setSelected(t.isAnirMember());
				postgraduateStudiesChk.setSelected(t.hasPostGraduateStudies());
			}
		}

	}

	public Optional<Worker> getResult() {
		return Optional.ofNullable(result);
	}

	@FXML
	private void onEditEvaluation() {
		int i = evaluationsTV.getSelectionModel().getSelectedIndex();
		if (i < 0) {
			return;
		}
		try {
			double evaluation = Double.parseDouble(evaluationTF.getText().strip().replace(",", "."));
			if (!Double.isFinite(evaluation)) {
				throw new NumberFormatException();
			}
			if (evaluation < 0) {
				throw new InvalidWorkerDataException(ValidationError.NEGATIVE_EVALUATION);
			}
			Month month = rows.get(i).month();
			draft.computeIfAbsent(yearSpinner.getValue(), _ -> new EnumMap<>(Month.class)).put(month, evaluation);
			int next = Math.min(i + 1, rows.size() - 1);
			rows.set(i, new Evaluation(month, evaluation));
			evaluationsTV.getSelectionModel().clearAndSelect(next);
		} catch (NumberFormatException _) {
			Dialogs.show(AlertType.ERROR, I18n.get("error.invalidEvaluation"));
		} catch (InvalidWorkerDataException e) {
			Dialogs.show(AlertType.ERROR, I18n.label(e.getError()));
		}
	}

	@FXML
	private void onRemoveEvaluation() {
		int i = evaluationsTV.getSelectionModel().getSelectedIndex();
		if (i < 0) {
			return;
		}
		Month month = rows.get(i).month();
		var months = draft.get(yearSpinner.getValue());
		if (months != null) {
			months.remove(month);
		}
		rows.set(i, new Evaluation(month, null));
	}

	@FXML
	private void onAccept() {
		Category category = categoryCB.getSelectionModel().getSelectedItem();
		String id = idTF.getText();
		String name = nameTF.getText();
		Sex gender = femaleRB.isSelected() ? Sex.FEMALE : (maleRB.isSelected() ? Sex.MALE : null);
		String address = addressTA.getText();

		try {
			Worker w = switch (category) {
				case LABORER -> new Laborer(id, name, gender, address, salaryGroupSpinner.getValue(),
						rotatingShiftsChk.isSelected());
				case TECHNICIAN -> new Technician(id, name, gender, address, anirMemberChk.isSelected(),
						postgraduateStudiesChk.isSelected());
				case MANAGER ->
					new Manager(id, name, gender, address, managedAreaTF.getText(), inCadreReserveChk.isSelected());
			};
			draft.forEach((y, months) -> months.forEach((m, v) -> w.setEvaluation(y, m, v)));
			result = w;
			close();
		} catch (InvalidWorkerDataException e) {
			if (e.getError() == ValidationError.INVALID_ID_FORMAT) {
				Dialogs.show(AlertType.ERROR, I18n.label(e.getIdLength()));
			} else {
				Dialogs.show(AlertType.ERROR, I18n.label(e.getError()));
			}
		}
	}

	public static Optional<Worker> openForm(Worker toEdit) {
		return ControllerHelper
				.showModal("worker-form.fxml", I18n.get(toEdit == null ? "form.title.add" : "form.title.edit"),
						(WorkerFormController c) -> c.setWorker(toEdit))
				.flatMap(WorkerFormController::getResult);
	}

	@FXML
	private void onCancel() {
		close();
	}

	private void close() {
		((Stage) categoryCB.getScene().getWindow()).close();
	}

}
