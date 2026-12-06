package cu.uho.workers.controller.form;

import static cu.uho.workers.controller.common.ControllerHelper.show;

import cu.uho.workers.controller.common.ControllerHelper;
import cu.uho.workers.i18n.I18n;
import cu.uho.workers.model.Category;
import cu.uho.workers.model.Laborer;
import cu.uho.workers.model.Manager;
import cu.uho.workers.model.Sex;
import cu.uho.workers.model.Technician;
import cu.uho.workers.model.Worker;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.RadioButton;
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
    @FXML private RadioButton femaleRB, maleRB;
    @FXML private ToggleGroup genderGroup;
    @FXML private EvaluationsController evaluationsController;

    @FXML
    private void initialize() {
        makeReadOnly(categoryTF, idTF, nameTF, addressTA, salaryGroupTF, managedAreaTF, femaleRB, maleRB, anirMemberChk,
                postgraduateStudiesChk, rotatingShiftsChk, inCadreReserveChk);
        evaluationsController.setEditable(false);
    }

    private void showPanel(Category category) {
        show(laborerPane, category == Category.LABORER);
        show(technicianPane, category == Category.TECHNICIAN);
        show(managerPane, category == Category.MANAGER);
    }

    @FXML
    private void onClose() {
        ((Stage) idTF.getScene().getWindow()).close();
    }

    public void setWorker(Worker w) {
        categoryTF.setText(I18n.label(w.getCategory()));
        idTF.setText(w.getId());
        nameTF.setText(w.getName());
        (w.getSex() == Sex.FEMALE ? femaleRB : maleRB).setSelected(true);
        addressTA.setText(w.getAddress());

        evaluationsController.setEvaluations(w.getEvaluations());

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
        ControllerHelper.showModal("details.fxml", I18n.get("details.title"),
                (DetailsController c) -> c.setWorker(toShow));
    }

    private void makeReadOnly(Node... nodes) {
        for (Node node : nodes) {
            node.setMouseTransparent(true);
            node.setFocusTraversable(false);
        }
    }

}
