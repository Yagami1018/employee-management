package cu.uho.workers.controller.file;

import static cu.uho.workers.controller.common.ControllerHelper.show;
import static cu.uho.workers.controller.file.FileListing.EXTENSION;
import static cu.uho.workers.controller.file.FileListing.deleteFile;
import static cu.uho.workers.controller.file.FileListing.humanSize;
import static cu.uho.workers.controller.file.FileListing.list;
import static cu.uho.workers.controller.file.FileListing.roots;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Comparator;

import cu.uho.workers.controller.common.ControllerHelper;
import cu.uho.workers.controller.common.Dialogs;
import cu.uho.workers.controller.file.FileListing.Entry;
import cu.uho.workers.i18n.I18n;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.stage.Stage;

public class FileDialogController {

	@FXML private TextField pathTF, nameTF;
	@FXML private Button acceptBtn, removeFavBtn;
	@FXML private ComboBox<Path> rootsCB;
	@FXML private ListView<Path> favoritesLV;
	@FXML private TableView<Entry> table;
	@FXML private TableColumn<Entry, Entry> nameCol;
	@FXML private TableColumn<Entry, Instant> modifiedCol;
	@FXML private TableColumn<Entry, Long> sizeCol;

	/**
	 * Remembered between dialogs, so the next one opens where the last one ended.
	 */
	private static Path lastDirectory = Path.of(System.getProperty("user.home"));

	private final ObservableList<Entry> entries = FXCollections.observableArrayList();
	private boolean forSaving;
	private Path current;
	private File result;

	@FXML
	private void initialize() {
		setupTable();

		// The drive selector only makes sense when there is more than one root
		var roots = roots();
		rootsCB.getItems().setAll(roots);
		show(rootsCB, roots.size() > 1);

		setupFavorites();
		removeFavBtn.disableProperty().bind(favoritesLV.getSelectionModel().selectedItemProperty().isNull());

		// A file click copies its name to the name field
		table.getSelectionModel().selectedItemProperty().addListener((_, _, e) -> {
			if (e != null && !e.directory()) {
				nameTF.setText(e.name());
			}
		});
		// Double click works per row, so clicking on the empty area does nothing
		table.setRowFactory(_ -> {
			var row = new TableRow<Entry>();
			row.setOnMouseClicked(ev -> {
				if (ev.getButton() == MouseButton.PRIMARY && ev.getClickCount() == 2 && !row.isEmpty()) {
					activate(row.getItem());
				}
			});
			return row;
		});
	}

	/**
	 * Columns of the file table and its order. The sort policy always keeps the
	 * folders first, whatever column or direction the user picks.
	 */
	private void setupTable() {
		var formatter = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT).withLocale(I18n.getLocale())
				.withZone(ZoneId.systemDefault());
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
				setText(empty || v == null || v < 0 ? null : humanSize(v));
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

	/** Fills the favorites list and makes a click on one open its folder. */
	private void setupFavorites() {
		favoritesLV.getItems().setAll(Favorites.load());
		favoritesLV.setCellFactory(_ -> {
			var cell = new ListCell<Path>() {

				@Override
				protected void updateItem(Path p, boolean empty) {
					super.updateItem(p, empty);
					setText(empty || p == null ? null
							: (p.getFileName() != null ? p.getFileName().toString() : p.toString()));
					setTooltip(empty || p == null ? null : new Tooltip(p.toString()));
				}

			};
			// Per cell, so clicking on the empty area of the list does nothing
			cell.setOnMouseClicked(ev -> {
				if (ev.getButton() == MouseButton.PRIMARY && !cell.isEmpty()) {
					open(cell.getItem());
				}
			});
			return cell;
		});
	}

	/**
	 * Configures the dialog for saving or opening and shows the starting folder.
	 */
	public void setup(boolean forSaving) {
		this.forSaving = forSaving;
		acceptBtn.setText(I18n.get(forSaving ? "file.accept.save" : "file.accept.open"));
		open(Files.isDirectory(lastDirectory) ? lastDirectory : Path.of(System.getProperty("user.home")));
		// Backspace and Delete only work with the table focused, so start there when
		// opening; when saving the user wants to type a name. Later, because the
		// window is not shown yet.
		Node focus = forSaving ? nameTF : table;
		Platform.runLater(focus::requestFocus);
	}

	/** The chosen file, or null if the user cancelled. */
	public File getResult() {
		return result;
	}

	@FXML
	private void onUp() {
		if (current != null && current.getParent() != null) {
			open(current.getParent());
		}
	}

	@FXML
	private void onHome() {
		open(Path.of(System.getProperty("user.home")));
	}

	@FXML
	private void onPathEntered() {
		try {
			Path dir = Path.of(pathTF.getText().strip());
			if (Files.isDirectory(dir)) {
				open(dir);
				return;
			}
		} catch (InvalidPathException _) {
			// falls through: the text was not a valid path
		}
		if (current != null) {
			pathTF.setText(current.toString());
		}
	}

	/**
	 * Keys of the table. They are handled here and not in the text fields, where
	 * Backspace and Delete must keep editing the text.
	 */
	@FXML
	private void onTableKeyPressed(KeyEvent ev) {
		switch (ev.getCode()) {
			case ENTER -> activate(table.getSelectionModel().getSelectedItem());
			case BACK_SPACE -> onUp();
			case DELETE -> delete(table.getSelectionModel().getSelectedItem());
			default -> {
				return;
			}
		}
		ev.consume();
	}

	@FXML
	private void onRootSelected() {
		Path root = rootsCB.getValue();
		// Comparing avoids a loop: open() sets this value too, which fires this handler
		if (root != null && current != null && !root.equals(current.getRoot())) {
			open(root);
		}
	}

	@FXML
	private void onAddFavorite() {
		if (current != null && !favoritesLV.getItems().contains(current)) {
			favoritesLV.getItems().add(current);
			Favorites.save(favoritesLV.getItems());
		}
	}

	@FXML
	private void onRemoveFavorite() {
		Path selected = favoritesLV.getSelectionModel().getSelectedItem();
		if (selected != null) {
			favoritesLV.getItems().remove(selected);
			Favorites.save(favoritesLV.getItems());
		}
	}

	@FXML
	private void onAccept() {
		String name = nameTF.getText().strip();
		if (current == null || name.isEmpty() || name.contains("/") || name.contains("\\")) {
			return;
		}
		if (forSaving && !name.endsWith(EXTENSION)) {
			name += EXTENSION;
		}
		Path file = current.resolve(name);
		if (forSaving) {
			if (Files.exists(file) && !Dialogs.confirm(I18n.format("file.overwrite", name))) {
				return;
			}
		} else if (!Files.isRegularFile(file)) {
			Dialogs.show(AlertType.ERROR, I18n.format("file.notfound", name));
			return;
		}
		result = file.toFile();
		close();
	}

	@FXML
	private void onCancel() {
		close();
	}

	/** Folder: enter it. File: choose it. */
	private void activate(Entry e) {
		if (e == null) {
			return;
		}
		if (e.directory()) {
			open(e.path());
		} else {
			nameTF.setText(e.name());
			onAccept();
		}
	}

	/** Deletes a file after asking. Folders are never deleted. */
	private void delete(Entry e) {
		if (e == null || e.directory() || !Dialogs.confirm(I18n.format("file.delete.confirm", e.name()))) {
			return;
		}
		int index = table.getSelectionModel().getSelectedIndex();
		try {
			if (deleteFile(e.path())) {
				if (nameTF.getText().strip().equals(e.name())) {
					nameTF.clear();
				}
				open(current);
				if (!entries.isEmpty()) {
					table.getSelectionModel().select(Math.min(index, entries.size() - 1));
				}
			}
		} catch (IOException _) {
			Dialogs.show(AlertType.ERROR, I18n.format("file.delete.error", e.name()));
		}
	}

	private void open(Path dir) {
		Path target = dir.toAbsolutePath().normalize();
		try {
			entries.setAll(list(target));
			table.sort(); // keeps the order the user chose in the header
			current = target;
			lastDirectory = target;
			pathTF.setText(target.toString());
			rootsCB.setValue(target.getRoot());
		} catch (IOException _) {
			Dialogs.show(AlertType.ERROR, I18n.format("file.error.read", target));
			if (current != null) {
				pathTF.setText(current.toString());
				rootsCB.setValue(current.getRoot());
			}
		}
	}

	private void close() {
		((Stage) table.getScene().getWindow()).close();
	}

	public static File chooseFile(boolean forSaving) {
		return ControllerHelper
				.showModal("file-dialog.fxml", I18n.get(forSaving ? "file.save.title" : "file.load.title"),
						(FileDialogController c) -> c.setup(forSaving))
				.map(FileDialogController::getResult).orElse(null);
	}

}
