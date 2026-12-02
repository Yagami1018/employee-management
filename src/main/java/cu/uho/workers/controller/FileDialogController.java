package cu.uho.workers.controller;

import static cu.uho.workers.controller.ControllerHelper.show;
import static cu.uho.workers.controller.FileListing.EXTENSION;
import static cu.uho.workers.controller.FileListing.list;
import static cu.uho.workers.controller.FileListing.roots;
import static cu.uho.workers.controller.TableSetup.setupFileTable;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.time.Instant;

import cu.uho.workers.controller.FileListing.Entry;
import cu.uho.workers.i18n.I18n;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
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
		setupFileTable(table, entries, nameCol, modifiedCol, sizeCol);

		// The drive selector only makes sense when there is more than one root
		var roots = roots();
		rootsCB.getItems().setAll(roots);
		show(rootsCB, roots.size() > 1);

		Favorites.setup(favoritesLV, this::open);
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
		table.setOnKeyPressed(ev -> {
			if (ev.getCode() == KeyCode.ENTER) {
				activate(table.getSelectionModel().getSelectedItem());
				ev.consume();
			}
		});
	}

	/**
	 * Configures the dialog for saving or opening and shows the starting folder.
	 */
	public void setup(boolean forSaving) {
		this.forSaving = forSaving;
		acceptBtn.setText(I18n.get(forSaving ? "file.accept.save" : "file.accept.open"));
		open(Files.isDirectory(lastDirectory) ? lastDirectory : Path.of(System.getProperty("user.home")));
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

}
