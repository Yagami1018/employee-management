package cu.uho.workers.controller;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.time.format.TextStyle;
import java.util.Comparator;
import java.util.function.Predicate;

import cu.uho.workers.controller.FileListing.Entry;
import cu.uho.workers.i18n.I18n;
import cu.uho.workers.model.Category;
import cu.uho.workers.model.Manager;
import cu.uho.workers.model.Worker;
import javafx.beans.property.ReadOnlyDoubleWrapper;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

/**
 * Setup of the workers and managers tables: columns mapping, filtering and
 * sorting.
 * The FilteredList of each table lives inside these methods, so
 * MainController does not need to keep them as fields.
 */
final class TableSetup {

    private TableSetup() {
    }

    /**
     * Maps each column to one field of the worker base class, wrapping them in
     * ReadOnly(String|Double)Wrappers, and uses a cell factory to format the
     * average into
     * 2 floating point decimals.
     */
    static <S extends TableColumn<Worker, String>, N extends TableColumn<Worker, Number>> void setupWorkersColumns(
            S idCol, S nameCol, S ageCol, S sexCol, S addressCol, S categoryCol, N averageCol) {
        idCol.setCellValueFactory(w -> new ReadOnlyStringWrapper(w.getValue().getId()));
        nameCol.setCellValueFactory(w -> new ReadOnlyStringWrapper(w.getValue().getName()));
        ageCol.setCellValueFactory(w -> new ReadOnlyStringWrapper(String.valueOf(w.getValue().getAge())));
        sexCol.setCellValueFactory(w -> new ReadOnlyStringWrapper(I18n.label(w.getValue().getSex())));
        addressCol.setCellValueFactory(w -> new ReadOnlyStringWrapper(w.getValue().getAddress()));
        categoryCol.setCellValueFactory(w -> new ReadOnlyStringWrapper(I18n.label(w.getValue().getCategory())));
        averageCol.setCellValueFactory(w -> new ReadOnlyDoubleWrapper(w.getValue().getAverage()));

        averageCol.setCellFactory(_ -> new TableCell<>() {

            @Override
            protected void updateItem(Number v, boolean isEmpty) {
                super.updateItem(v, isEmpty);
                setText(isEmpty || v == null ? null : I18n.decimal(v.doubleValue(), 2));
            };

        });
    }

    /**
     * Fills the category Combo Box (first entry is "all" using a null category),
     * wraps the workers list into a FilteredList and them into a SortedList that
     * follows the table's column comparator. The filter reacts to the category
     * selection and to the text of the search field.
     */
    static void setupWorkersFilter(TableView<Worker> workerTV, ObservableList<Worker> workers,
            ComboBox<CategoryFilter> categoryFilterCB, TextField searchTF) {
        categoryFilterCB.getItems().add(new CategoryFilter(null));

        for (Category category : Category.values()) {
            categoryFilterCB.getItems().add(new CategoryFilter(category));
        }
        categoryFilterCB.getSelectionModel().selectFirst();

        var filtered = new FilteredList<>(workers, w -> true);
        var sorted = new SortedList<>(filtered);
        sorted.comparatorProperty().bind(workerTV.comparatorProperty());
        workerTV.setItems(sorted);

        Runnable applyFilter = () -> {
            CategoryFilter selected = categoryFilterCB.getSelectionModel().getSelectedItem();
            Category category = selected == null ? null : selected.category();
            String text = searchTF.getText() == null ? "" : searchTF.getText().strip().toLowerCase();

            Predicate<Worker> matchesCategory = worker -> worker.getCategory() == category;
            Predicate<Worker> matchesName = worker -> worker.getName().toLowerCase().contains(text);
            Predicate<Worker> matchesId = worker -> worker.getId().contains(text);

            filtered.setPredicate(worker -> (category == null || matchesCategory.test(worker))
                    && (text.isEmpty() || matchesName.or(matchesId).test(worker)));
        };

        categoryFilterCB.valueProperty().addListener((_, _, _) -> applyFilter.run());
        searchTF.textProperty().addListener((_, _, _) -> applyFilter.run());
    }

    /**
     * Maps the managers columns, shows only managers in cadre reserve and keeps
     * the result label updated with how many there are.
     */
    static <C extends TableColumn<Manager, String>> void setupManagersTable(TableView<Manager> managerTV, C managersCol,
            C managedAreasCol, ObservableList<Manager> managers, Label resultLbl) {
        managersCol.setCellValueFactory(m -> new ReadOnlyStringWrapper(m.getValue().getName()));
        managedAreasCol.setCellValueFactory(m -> new ReadOnlyStringWrapper(m.getValue().getManagedArea()));

        var filtered = new FilteredList<>(managers, Manager::isInCadreReserve);
        var sorted = new SortedList<>(filtered);
        sorted.comparatorProperty().bind(managerTV.comparatorProperty());
        managerTV.setItems(sorted);

        filtered.addListener((ListChangeListener<Manager>) change -> {
            int inReserve = change.getList().size();
            resultLbl.setText(inReserve != 0 ? I18n.format("result.reserve.total", inReserve)
                    : I18n.get("result.reserve.none"));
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

    static void setupFileTable(TableView<Entry> table, ObservableList<Entry> entries,
            TableColumn<Entry, Entry> nameCol, TableColumn<Entry, Instant> modifiedCol,
            TableColumn<Entry, Long> sizeCol) {
        var formatter = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT)
                .withLocale(I18n.getLocale()).withZone(ZoneId.systemDefault());
        Comparator<Entry> foldersFirst = Comparator.comparing(Entry::directory, Comparator.reverseOrder());
        Comparator<Entry> byName = Comparator.comparing(e -> e.name().toLowerCase());

        nameCol.setCellValueFactory(r -> new ReadOnlyObjectWrapper<>(r.getValue()));
        nameCol.setComparator(byName);
        nameCol.setCellFactory(_ -> new TableCell<>() {

            @Override
            protected void updateItem(Entry e, boolean empty) {
                super.updateItem(e, empty);
                setText(empty || e == null ? null : e.name());
                setStyle(!empty && e != null && e.directory() ? "-fx-font-weight: bold;" : "");
            }

        });

        modifiedCol.setCellValueFactory(r -> new ReadOnlyObjectWrapper<>(r.getValue().modified()));
        modifiedCol.setCellFactory(_ -> new TableCell<>() {

            @Override
            protected void updateItem(Instant v, boolean empty) {
                super.updateItem(v, empty);
                setText(empty || v == null ? null : formatter.format(v));
            }

        });

        // Folders have no size: -1 marks them
        sizeCol.setCellValueFactory(
                r -> new ReadOnlyObjectWrapper<>(r.getValue().directory() ? -1L : r.getValue().size()));
        sizeCol.setCellFactory(_ -> new TableCell<>() {

            @Override
            protected void updateItem(Long v, boolean empty) {
                super.updateItem(v, empty);
                setText(empty || v == null || v < 0 ? null : FileListing.humanSize(v));
            }

        });

        table.setItems(entries);
        table.setSortPolicy(tv -> {
            Comparator<Entry> chosen = tv.getComparator();
            Comparator<Entry> order = chosen == null ? foldersFirst.thenComparing(byName)
                    : foldersFirst.thenComparing(chosen).thenComparing(byName);
            FXCollections.sort(entries, order);
            return true;
        });
    }

}
