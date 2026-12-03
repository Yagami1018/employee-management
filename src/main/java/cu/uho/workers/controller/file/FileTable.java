package cu.uho.workers.controller.file;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Comparator;

import cu.uho.workers.controller.file.FileListing.Entry;
import cu.uho.workers.i18n.I18n;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

public final class FileTable {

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
