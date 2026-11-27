package cu.uho.workers.controller;

import java.util.Optional;

import cu.uho.workers.i18n.I18n;
import cu.uho.workers.model.Worker;
import cu.uho.workers.model.enums.Category;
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
        if (w == null)
            return;
    }

    public Optional<Worker> getResult() {
        return Optional.ofNullable(result);
    }

    @FXML
    private void onAddEvaluation(ActionEvent event) {
    }

    @FXML
    private void onRemoveEvaluation(ActionEvent event) {
    }

    @FXML
    private void onAccept(ActionEvent event) {
    }

    @FXML
    private void onCancel() {
        ((Stage) categoryCB.getScene().getWindow()).close();
    }

}
