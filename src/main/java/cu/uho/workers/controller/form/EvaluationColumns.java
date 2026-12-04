package cu.uho.workers.controller.form;

import java.time.format.TextStyle;

import cu.uho.workers.i18n.I18n;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;

/**
 * Wires the evaluations table with its text field and buttons: the selected
 * month fills the field, the arrow keys move between months from the field, and
 * the buttons follow the state of the selected row.
 */
final class EvaluationColumns {

    private EvaluationColumns() {
    }

    static void setup(TableColumn<Evaluation, String> monthCol,
            TableColumn<Evaluation, Double> evaluationCol) {
        monthCol.setCellValueFactory(
                r -> new ReadOnlyStringWrapper(r.getValue().month().getDisplayName(TextStyle.FULL, I18n.getLocale())));
        evaluationCol.setCellValueFactory(r -> new ReadOnlyObjectWrapper<>(r.getValue().evaluation()));

        monthCol.setCellFactory(_ -> new CapitalizedTextCell());
        evaluationCol.setCellFactory(_ -> new DecimalCell(2));

    }

    private static final class CapitalizedTextCell extends TableCell<Evaluation, String> {

        @Override
        protected void updateItem(String month, boolean empty) {
            super.updateItem(month, empty);
            if (month == null || empty) {
                setText(null);
                return;
            }
            char first = month.charAt(0);
            setText(Character.isLowerCase(first)
                    ? Character.toUpperCase(first) + month.substring(1)
                    : month);
        }

    }

    private static final class DecimalCell extends TableCell<Evaluation, Double> {

        private final int decimals;

        DecimalCell(int decimals) {
            this.decimals = decimals;
        }

        @Override
        protected void updateItem(Double v, boolean empty) {
            super.updateItem(v, empty);
            setText(v == null || empty ? null : I18n.decimal(v, decimals));
        }

    }

}
