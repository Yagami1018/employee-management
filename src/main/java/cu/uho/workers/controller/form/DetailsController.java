package cu.uho.workers.controller.form;

import static cu.uho.workers.controller.common.ControllerHelper.makeReadOnly;
import static cu.uho.workers.controller.common.ControllerHelper.show;

import java.time.Month;
import java.time.Year;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

import cu.uho.workers.controller.common.ControllerHelper;
import cu.uho.workers.i18n.I18n;
import cu.uho.workers.model.Category;
import cu.uho.workers.model.Laborer;
import cu.uho.workers.model.Manager;
import cu.uho.workers.model.Sex;
import cu.uho.workers.model.Technician;
import cu.uho.workers.model.Worker;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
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

public class DetailsController {

    @FXML private TextField managedAreaTF, categoryTF, idTF, nameTF, salaryGroupTF;
    @FXML private TextArea addressTA;
    @FXML private GridPane managerPane, laborerPane;
    @FXML private VBox technicianPane;
    @FXML private CheckBox postgraduateStudiesChk, anirMemberChk, inCadreReserveChk, rotatingShiftsChk;
    @FXML private TableView<Evaluation> evaluationsTV;
    @FXML private TableColumn<Evaluation, String> monthsCol;
    @FXML private TableColumn<Evaluation, Double> evaluationsCol;
    @FXML private Spinner<Integer> yearSpinner;
    @FXML private RadioButton femaleRB, maleRB;
    @FXML private ToggleGroup genderGroup;

    private final int MIN_YEAR = 2000;
    private final ObservableList<Evaluation> rows = FXCollections.observableArrayList();
    private final Map<Integer, EnumMap<Month, Double>> draft = new HashMap<>();

    @FXML
    private void initialize() {
        makeReadOnly(categoryTF, idTF, nameTF, addressTA, salaryGroupTF, managedAreaTF, femaleRB, maleRB, anirMemberChk,
                postgraduateStudiesChk, rotatingShiftsChk, inCadreReserveChk);
        EvaluationsEditor.setupEvaluationsColumns(monthsCol, evaluationsCol);
        evaluationsTV.setItems(rows);
        int current = Year.now().getValue();
        yearSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(MIN_YEAR, current, current));
        yearSpinner.valueProperty().addListener((_, _, _) -> loadRows());
        loadRows();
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

    @FXML
    private void onClose() {
        ((Stage) evaluationsTV.getScene().getWindow()).close();
    }

    public void setWorker(Worker w) {
        categoryTF.setText(I18n.label(w.getCategory()));
        idTF.setText(w.getId());
        nameTF.setText(w.getName());
        (w.getSex() == Sex.FEMALE ? femaleRB : maleRB).setSelected(true);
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
                salaryGroupTF.setText(String.valueOf(l.getSalaryGroup()));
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
        showPanel(w.getCategory());

    }

    public static void showDetails(Worker toShow) {
        ControllerHelper.showModal("details.fxml", I18n.get("details.title"), (DetailsController c) -> c.setWorker(toShow));
    }

}
