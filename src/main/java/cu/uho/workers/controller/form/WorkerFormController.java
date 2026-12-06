package cu.uho.workers.controller.form;

import static cu.uho.workers.controller.common.ControllerHelper.show;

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
import javafx.fxml.FXML;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.RadioButton;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class WorkerFormController {

	@FXML private ComboBox<Category> categoryCB;
	@FXML private TextField idTF, nameTF, managedAreaTF;
	@FXML private TextArea addressTA;
	@FXML private ToggleGroup genderGroup;
	@FXML private RadioButton femaleRB, maleRB;
	@FXML private CheckBox anirMemberChk, postgraduateStudiesChk, rotatingShiftsChk, inCadreReserveChk;
	@FXML private Spinner<Integer> salaryGroupSpinner;
	@FXML private VBox technicianPane;
	@FXML private GridPane laborerPane, managerPane;
	@FXML private EvaluationsController evaluationsController;
	private Worker result;

	@FXML
	private void initialize() {
		categoryCB.getItems().addAll(Category.values());
		categoryCB.setConverter(I18n.enumConverter());
		categoryCB.valueProperty().addListener((_, _, newSelect) -> showPanel(newSelect));
		categoryCB.getSelectionModel().selectFirst();
	}

	private void showPanel(Category category) {
		show(laborerPane, category == Category.LABORER);
		show(technicianPane, category == Category.TECHNICIAN);
		show(managerPane, category == Category.MANAGER);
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

		evaluationsController.setEvaluations(w.getEvaluations());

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
			evaluationsController.getEvaluations()
					.forEach((y, months) -> months.forEach((m, v) -> w.setEvaluation(y, m, v)));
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
