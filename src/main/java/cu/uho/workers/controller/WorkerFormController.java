package cu.uho.workers.controller;

import java.util.Optional;

import cu.uho.workers.i18n.I18n;
import cu.uho.workers.model.Laborer;
import cu.uho.workers.model.Manager;
import cu.uho.workers.model.Technician;
import cu.uho.workers.model.Worker;
import cu.uho.workers.model.enums.Category;
import cu.uho.workers.model.enums.Sex;
import cu.uho.workers.model.enums.ValidationError;
import cu.uho.workers.model.errors.InvalidWorkerDataException;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListView;
import javafx.scene.control.RadioButton;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class WorkerFormController {

	@FXML private ComboBox<Category> categoryCB;
	@FXML private TextField idTF, addressTF, nameTF, evaluationTF, managedAreaTF;
	@FXML private ToggleGroup genderGroup;
	@FXML private RadioButton femaleRB, maleRB;
	@FXML private ListView<Double> evaluationsLV;
	@FXML private CheckBox anirMemberChk, postgraduateStudiesChk, rotatingShiftsChk, inCadreReserveChk;
	@FXML private Spinner<Integer> salaryGroupSpinner;
	@FXML private VBox technicianPane;
	@FXML private GridPane laborerPane, managerPane;

	private final ObservableList<Double> evaluations = FXCollections.observableArrayList();
	private Worker result;

	@FXML
	private void initialize() {
		categoryCB.getItems().addAll(Category.values());
		categoryCB.setConverter(I18n.enumConverter());
		categoryCB.valueProperty().addListener((_, _, newSelect) -> showPanel(newSelect));
		categoryCB.getSelectionModel().selectFirst();
		evaluationsLV.setItems(evaluations);
	}

	private void showPanel(Category category) {
		show(laborerPane, category == Category.LABORER);
		show(technicianPane, category == Category.TECHNICIAN);
		show(managerPane, category == Category.MANAGER);
	}

	private void show(Node n, boolean on) {
		n.setVisible(on);
		n.setManaged(on);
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
		addressTF.setText(w.getAddress());
		evaluations.setAll(w.getEvaluations());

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
	private void onAddEvaluation() {
		try {
			double evaluation = Double.parseDouble(evaluationTF.getText().strip().replace(",", "."));
			if (evaluation < 0) {
				throw new InvalidWorkerDataException(ValidationError.NEGATIVE_EVALUATION);
			}
			evaluations.add(evaluation);
			evaluationTF.clear();
		} catch (NumberFormatException _) {
			ControllerHelper.Dialogs.show(AlertType.ERROR, I18n.get("error.invalidEvaluation"));
		} catch (InvalidWorkerDataException e) {
			ControllerHelper.Dialogs.show(AlertType.ERROR, I18n.label(e.getError()));
		}
	}

	@FXML
	private void onRemoveEvaluation(ActionEvent event) {
		var selected = evaluationsLV.getSelectionModel().getSelectedItem();
		evaluationsLV.getItems().remove(selected);
	}

	@FXML
	private void onAccept() {
		Category category = categoryCB.getSelectionModel().getSelectedItem();
		String id = idTF.getText();
		String name = nameTF.getText();
		Sex gender = femaleRB.isSelected() ? Sex.FEMALE : (maleRB.isSelected() ? Sex.MALE : null);
		String address = addressTF.getText();

		try {
			Worker w = switch (category) {
				case LABORER -> new Laborer(id, name, gender, address, salaryGroupSpinner.getValue(),
						rotatingShiftsChk.isSelected());
				case TECHNICIAN -> new Technician(id, name, gender, address, anirMemberChk.isSelected(),
						postgraduateStudiesChk.isSelected());
				case MANAGER ->
					new Manager(id, name, gender, address, managedAreaTF.getText(), inCadreReserveChk.isSelected());
			};
			evaluations.forEach(w::addEvaluation);
			result = w;
			close();
		} catch (InvalidWorkerDataException e) {
			if (e.getError() == ValidationError.INVALID_ID_FORMAT) {
				ControllerHelper.Dialogs.show(AlertType.ERROR, I18n.label(e.getIdLength()));
			} else {
				ControllerHelper.Dialogs.show(AlertType.ERROR, I18n.label(e.getError()));
			}
		}
	}

	@FXML
	private void onCancel() {
		close();
	}

	private void close() {
		((Stage) categoryCB.getScene().getWindow()).close();
	}

}
