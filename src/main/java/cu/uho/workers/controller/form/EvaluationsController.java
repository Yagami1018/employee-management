package cu.uho.workers.controller.form;

import static cu.uho.workers.controller.common.ControllerHelper.show;

import java.time.Month;
import java.time.Year;
import java.time.format.TextStyle;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.IntStream;

import cu.uho.workers.controller.common.Dialogs;
import cu.uho.workers.i18n.I18n;
import cu.uho.workers.model.InvalidWorkerDataException;
import cu.uho.workers.model.ValidationError;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.VBox;

/**
 * The evaluations zone of a worker: year selector, a table with the 12 months
 * and, when editable, the field and buttons to change a month. It is included
 * with fx:include in the worker form and in the details window, so both share
 * one implementation. The window that includes it only does
 * {@link #setEvaluations(Map)} to show a worker and {@link #getEvaluations()}
 * to read what the user entered; {@link #setEditable(boolean)} hides the
 * editing controls for a read only view.
 */
public class EvaluationsController {

	@FXML private Spinner<Integer> yearSpinner;
	@FXML private TableView<Evaluation> evaluationsTV;
	@FXML private TableColumn<Evaluation, String> monthsCol;
	@FXML private TableColumn<Evaluation, Double> evaluationsCol;
	@FXML private VBox editorBox;
	@FXML private TextField evaluationTF;
	@FXML private Button editEvaluationBtn, removeEvaluationBtn;

	private static final int MIN_YEAR = 2000;

	/** The 12 rows shown: always every month, evaluation null = not evaluated. */
	private final ObservableList<Evaluation> rows = FXCollections.observableArrayList();
	/** Evaluations of every year, only the evaluated months are stored. */
	private final Map<Integer, EnumMap<Month, Double>> draft = new HashMap<>();

	@FXML
	private void initialize() {
		monthsCol.setCellValueFactory(r -> new ReadOnlyStringWrapper(
				r.getValue().month().getDisplayName(TextStyle.FULL, I18n.getLocale())));
		evaluationsCol.setCellValueFactory(r -> new ReadOnlyObjectWrapper<>(r.getValue().evaluation()));

		monthsCol.setCellFactory(_ -> new TableCell<>() {

			@Override
			protected void updateItem(String m, boolean empty) {
				super.updateItem(m, empty);
				if (empty || m == null) {
					setText(null);
				} else {
					var first = m.charAt(0);
					setText(Character.isUpperCase(first) ? m : Character.toUpperCase(first) + m.substring(1));
				}
			}

		});
		evaluationsCol.setCellFactory(_ -> new TableCell<>() {

			@Override
			protected void updateItem(Double v, boolean empty) {
				super.updateItem(v, empty);
				setText(empty || v == null ? null : I18n.decimal(v, 2));
			}

		});
		evaluationsTV.setItems(rows);

		int current = Year.now().getValue();
		yearSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(MIN_YEAR, current, current));
		yearSpinner.valueProperty().addListener((_, _, _) -> loadRows());
		loadRows();

		setupEditor();
	}

	// #region Public API for the window that includes this view
	/** Shows the evaluations of a worker, every year; replaces what was there. */
	public void setEvaluations(Map<Integer, ? extends Map<Month, Double>> evaluations) {
		draft.clear();
		evaluations.forEach((year, months) -> {
			var copy = new EnumMap<Month, Double>(Month.class);
			copy.putAll(months);
			draft.put(year, copy);
		});
		loadRows();
	}

	/** A copy of what is entered, year by year. Months not evaluated are absent. */
	public Map<Integer, Map<Month, Double>> getEvaluations() {
		Map<Integer, Map<Month, Double>> copy = new HashMap<>();
		draft.forEach((year, months) -> {
			if (!months.isEmpty()) {
				copy.put(year, new EnumMap<>(months));
			}
		});
		return copy;
	}

	/** False hides the field and buttons: the table is only for reading. */
	public void setEditable(boolean editable) {
		show(editorBox, editable);
	}
	// #endregion Public API

	// #region Edition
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
			if (evaluation > 100) {
				throw new InvalidWorkerDataException(ValidationError.EVALUATION_OUT_OF_BOUNDS);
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

	/** Rebuilds the 12 rows of the selected year from the draft. */
	private void loadRows() {
		Map<Month, Double> saved = draft.getOrDefault(yearSpinner.getValue(), new EnumMap<>(Month.class));
		rows.clear();
		for (Month month : Month.values()) {
			rows.add(new Evaluation(month, saved.get(month)));
		}
	}

	/**
	 * Wires the table with its field and buttons: the selected month fills the
	 * field, the arrow keys move between months from the field, and the buttons
	 * follow the state of the selected row.
	 */
	private void setupEditor() {
		var model = evaluationsTV.getSelectionModel();
		var selected = model.selectedItemProperty();

		// Buttons follow the selected row: edit/add text, remove only if there is a
		// value
		editEvaluationBtn.disableProperty().bind(selected.isNull());
		editEvaluationBtn.textProperty().bind(Bindings.createStringBinding(() -> I18n
				.get(selected.get() != null && selected.get().evaluation() != null ? "button.edit" : "button.add"),
				selected));
		removeEvaluationBtn.disableProperty().bind(
				Bindings.createBooleanBinding(() -> selected.get() == null || selected.get().evaluation() == null,
						selected));

		// Selecting a month puts its value in the field (empty if not evaluated).
		// runLater: the table takes the focus after the click, so the request must
		// wait.
		selected.addListener((_, _, row) -> {
			evaluationTF.setText(row == null || row.evaluation() == null ? "" : String.valueOf(row.evaluation()));
			if (row != null) {
				Platform.runLater(() -> {
					evaluationTF.requestFocus();
					evaluationTF.selectAll();
				});
			}
		});

		// Up/down in the field move the table selection. The filter runs before the
		// field handles the key, so the cursor does not move inside the text.
		evaluationTF.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
			int i = model.getSelectedIndex();
			int last = rows.size() - 1;
			switch (e.getCode()) {
				case UP -> model.clearAndSelect(Math.max(i - 1, 0));
				case DOWN -> model.clearAndSelect(Math.min(i + 1, last));
				default -> {
					return;
				}
			}
			e.consume();
			evaluationsTV.scrollTo(model.getSelectedIndex());
		});

		// Focusing the field with no month selected picks the first month without
		// evaluation, or January if every month already has one
		evaluationTF.focusedProperty().addListener((_, _, focused) -> {
			if (!focused || model.getSelectedIndex() >= 0) {
				return;
			}
			int first = IntStream.range(0, rows.size()).filter(k -> rows.get(k).evaluation() == null).findFirst()
					.orElse(0);
			model.clearAndSelect(first);
		});
	}
	// #endregion Edition

}
