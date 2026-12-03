package cu.uho.workers.controller.form;

import java.time.format.TextStyle;
import java.util.stream.IntStream;

import cu.uho.workers.i18n.I18n;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.ObservableList;
import javafx.scene.control.Button;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyEvent;

/**
 * Wires the evaluations table with its text field and buttons: the selected
 * month fills the field, the arrow keys move between months from the field, and
 * the buttons follow the state of the selected row.
 */
final class EvaluationsEditor {

    private EvaluationsEditor() {
    }

    static void setupEvaluations(TableView<Evaluation> table, TextField field, Button editBtn, Button removeBtn) {
        var model = table.getSelectionModel();
        var selected = model.selectedItemProperty();

        // Buttons follow the selected row: edit/add text, remove only if there is a
        // value.
        editBtn.disableProperty().bind(selected.isNull());
        editBtn.textProperty()
                .bind(Bindings.createStringBinding(() -> I18n.get(
                        selected.get() != null && selected.get().evaluation() != null ? "button.edit" : "button.add"),
                        selected));
        removeBtn.disableProperty().bind(Bindings
                .createBooleanBinding(() -> selected.get() == null || selected.get().evaluation() == null, selected));

        /*
         * Selecting a month puts its value in the field (empty if not evaluated).
         * runLater: the table takes the focus after the click, so the request must
         * wait.
         */
        selected.addListener((_, _, row) -> {
            field.setText(row == null || row.evaluation() == null ? "" : String.valueOf(row.evaluation()));
            if (row != null) {
                Platform.runLater(() -> {
                    field.requestFocus();
                    field.selectAll();
                });
            }
        });

        /*
         * Up/down in the field move the table selection. The filter runs before the
         * field handles the key, so the cursor does not move inside the text.
         */
        field.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            int i = model.getSelectedIndex();
            int last = table.getItems().size() - 1;
            switch (e.getCode()) {
                case UP -> model.clearAndSelect(Math.max(i - 1, 0));
                case DOWN -> model.clearAndSelect(Math.min(i + 1, last));
                default -> {
                    return;
                }
            }
            e.consume();
            table.scrollTo(model.getSelectedIndex());
        });
        /*
         * Focusing the field with no month selects the first month without
         * evaluation, or January if every month already has one
         */
        field.focusedProperty().addListener((_, _, focused) -> {
            if (!focused || model.getSelectedIndex() >= 0) {
                return;
            }
            ObservableList<Evaluation> items = table.getItems();
            int first = IntStream.range(0, items.size()).filter(k -> items.get(k).evaluation() == null).findFirst()
                    .orElse(0);
            model.clearAndSelect(first);
        });
    }

    static void setupEvaluationsColumns(TableColumn<Evaluation, String> monthCol,
            TableColumn<Evaluation, Double> evaluationCol) {
        monthCol.setCellValueFactory(
                r -> new ReadOnlyStringWrapper(r.getValue().month().getDisplayName(TextStyle.FULL, I18n.getLocale())));
        evaluationCol.setCellValueFactory(r -> new ReadOnlyObjectWrapper<>(r.getValue().evaluation()));

        monthCol.setCellFactory(_ -> new TableCell<>() {

            @Override
            protected void updateItem(String month, boolean empty) {
                super.updateItem(month, empty);
                if (month == null || empty) {
                    setText("");
                    return;
                }
                char firstLetter = month.charAt(0);
                if (Character.isLowerCase(firstLetter)) {
                    month = Character.toUpperCase(firstLetter) + month.substring(1);
                }
                setText(month);
            };

        });
        evaluationCol.setCellFactory(_ -> new TableCell<>() {

            @Override
            protected void updateItem(Double v, boolean empty) {
                super.updateItem(v, empty);
                setText(v == null || empty ? null : I18n.decimal(v, 2));
            };

        });

    }

}
