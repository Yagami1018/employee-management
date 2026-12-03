package cu.uho.workers.controller.main;

import static cu.uho.workers.controller.common.ControllerHelper.show;

import cu.uho.workers.document.WorkerDocument;
import cu.uho.workers.i18n.I18n;
import cu.uho.workers.model.Manager;
import cu.uho.workers.model.Worker;
import javafx.collections.ObservableList;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.util.StringConverter;

final class QueryPanel {

    private QueryPanel() {
    }

    static void setupWorkerSelector(ComboBox<Worker> workersCB, ObservableList<Worker> workers) {
        workersCB.setItems(workers);
        workersCB.setConverter(new StringConverter<Worker>() {

            @Override
            public Worker fromString(String arg0) {
                return null;
            }

            @Override
            public String toString(Worker w) {
                return w == null ? "" : String.format("%s (%s)", w.getName(), w.getId());
            }

        });
    }

    static void showAgeAverage(WorkerDocument document, int selectedGroup, Label result) {
        int ageAverage = document.service().laborersAgeAverageQuery(selectedGroup);
        String key = ageAverage == 0 ? "result.age.none" : "result.age";
        result.setText(I18n.format(key, ageAverage == 0 ? selectedGroup : ageAverage));
    }

    static void showShiftsCount(WorkerDocument document, Label result) {
        int count = document.service().laborersShiftingCountQuery();
        String key = count == 0 ? "result.shifts.none" : "result.shifts";
        result.setText(I18n.format(key, count));
    }

    static void showRank(WorkerDocument document, Worker w, Label result) {
        if (w == null) {
            result.setText(I18n.get("result.rank.select"));
            return;
        }
        int ranking = document.service().workersRankingQuery(w);
        int categorySize = document.service().workersSameCategoryCount(w);
        result.setText(I18n.format("result.rank", ranking, categorySize, I18n.label(w.getCategory()).toLowerCase(),
                w.getAverage()));
    }

    static void showAnirAverage(WorkerDocument document, Label result) {
        double anirAverage = document.service().averageANIRQuery();
        result.setText(anirAverage == 0 ? I18n.get("result.anir.none") : I18n.format("result.anir", anirAverage));
    }

    static void toggleReserveManagers(Button toggleBtn, TableView<Manager> managerTV, ObservableList<Manager> managers,
            Label result) {
        if (toggleBtn.getText().equals(I18n.get("query.consult"))) {
            show(managerTV, true);
            if (managers.isEmpty()) {
                result.setText(I18n.get("result.reserve.none"));
            }
            toggleBtn.setText(I18n.get("query.hide"));
        } else {
            show(managerTV, false);
            toggleBtn.setText(I18n.get("query.consult"));
        }
    }

}
