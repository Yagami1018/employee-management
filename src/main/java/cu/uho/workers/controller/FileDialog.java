package cu.uho.workers.controller;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import cu.uho.workers.i18n.I18n;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

/**
 * Own file chooser, built with JavaFX controls so it follows the application
 * theme (the native FileChooser is drawn by the operating system and ignores
 * CSS). Only folders and files with the application extension are shown.
 * Usage: {@code File f = FileDialog.show(window, forSaving);}, the result is
 * null if the user cancels.
 */
final class FileDialog {

	private static final String EXTENSION = ".dat";
	private static Path lastDirectory = Path.of(System.getProperty("user.home"));

	/** One row of the table, with the attributes read once when listing. */
	private record Entry(Path path, boolean directory, long size, Instant modified) {

		String name() {
			return path.getFileName().toString();
		}
	}

	private final boolean forSaving;
	private final Stage stage = new Stage();
	private final ObservableList<Entry> entries = FXCollections.observableArrayList();
	private final TableView<Entry> table = new TableView<>(entries);
	private final TextField pathTF = new TextField();
	private final TextField nameTF = new TextField();
	private Path current;
	private File result;

	private FileDialog(Window owner, boolean forSaving) {
		this.forSaving = forSaving;

		// Top bar: go up, go home and the path of the current folder
		var upBtn = new Button(I18n.get("file.up"));
		upBtn.setOnAction(_ -> {
			if (current != null && current.getParent() != null) {
				open(current.getParent());
			}
		});
		var homeBtn = new Button(I18n.get("file.home"));
		homeBtn.setOnAction(_ -> open(Path.of(System.getProperty("user.home"))));
		pathTF.setOnAction(_ -> goTo(pathTF.getText()));
		var top = new HBox(8, upBtn, homeBtn, pathTF);
		HBox.setHgrow(pathTF, Priority.ALWAYS);

		setupTable();

		// Bottom: file name and buttons
		nameTF.setOnAction(_ -> accept());
		var nameRow = new HBox(8, new Label(I18n.get("file.name")), nameTF);
		nameRow.setAlignment(Pos.CENTER_LEFT);
		HBox.setHgrow(nameTF, Priority.ALWAYS);
		var acceptBtn = new Button(I18n.get(forSaving ? "file.accept.save" : "file.accept.open"));
		acceptBtn.setDefaultButton(true);
		acceptBtn.setOnAction(_ -> accept());
		var cancelBtn = new Button(I18n.get("file.cancel"));
		cancelBtn.setCancelButton(true);
		cancelBtn.setOnAction(_ -> stage.close());
		var buttons = new HBox(8, acceptBtn, cancelBtn);
		buttons.setAlignment(Pos.CENTER_RIGHT);
		var bottom = new VBox(8, nameRow, buttons);

		// BorderPane(center, top, right, bottom, left)
		var root = new BorderPane(table, top, null, bottom, null);
		root.setPadding(new Insets(10));
		BorderPane.setMargin(top, new Insets(0, 0, 8, 0));
		BorderPane.setMargin(bottom, new Insets(8, 0, 0, 0));

		// Same stylesheets and theme as the main window
		if (owner != null && owner.getScene() != null) {
			root.getStylesheets().addAll(owner.getScene().getRoot().getStylesheets());
		}
		ControllerHelper.switchTheme(root);
		root.setStyle(ControllerHelper.getCurrentTheme().getBase());

		stage.initOwner(owner);
		stage.initModality(Modality.WINDOW_MODAL);
		stage.setTitle(I18n.get(forSaving ? "file.save.title" : "file.load.title"));
		stage.setScene(new Scene(root, 640, 420));
		stage.setMinWidth(480);
		stage.setMinHeight(320);

		open(Files.isDirectory(lastDirectory) ? lastDirectory : Path.of(System.getProperty("user.home")));
	}

	/** Opens the dialog and waits for it; returns the chosen file or null. */
	static File show(Window owner, boolean forSaving) {
		var dialog = new FileDialog(owner, forSaving);
		dialog.stage.showAndWait();
		return dialog.result;
	}

	private void setupTable() {
		var formatter = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT).withLocale(I18n.getLocale())
				.withZone(ZoneId.systemDefault());

		var nameCol = new TableColumn<Entry, Entry>(I18n.get("file.col.name"));
		nameCol.setCellValueFactory(r -> new ReadOnlyObjectWrapper<>(r.getValue()));
		nameCol.setCellFactory(_ -> new TableCell<>() {

			@Override
			protected void updateItem(Entry e, boolean empty) {
				super.updateItem(e, empty);
				setText(empty || e == null ? null : e.name());
				setStyle(!empty && e != null && e.directory() ? "-fx-font-weight: bold;" : "");
			}
		});
		nameCol.setPrefWidth(320);

		var modifiedCol = new TableColumn<Entry, String>(I18n.get("file.col.modified"));
		modifiedCol.setCellValueFactory(r -> new ReadOnlyStringWrapper(formatter.format(r.getValue().modified())));
		modifiedCol.setPrefWidth(150);

		var sizeCol = new TableColumn<Entry, String>(I18n.get("file.col.size"));
		sizeCol.setCellValueFactory(
				r -> new ReadOnlyStringWrapper(r.getValue().directory() ? "" : humanSize(r.getValue().size())));
		sizeCol.setPrefWidth(80);

		table.getColumns().add(nameCol);
		table.getColumns().add(modifiedCol);
		table.getColumns().add(sizeCol);
		table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
		table.setPlaceholder(new Label(I18n.get("file.empty")));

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

	/** Folder: enter it. File: choose it. */
	private void activate(Entry e) {
		if (e == null) {
			return;
		}
		if (e.directory()) {
			open(e.path());
		} else {
			nameTF.setText(e.name());
			accept();
		}
	}

	/** Called when the user types a path in the path field. */
	private void goTo(String text) {
		try {
			Path dir = Path.of(text.strip());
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

	private void open(Path dir) {
		Path target = dir.toAbsolutePath().normalize();
		try {
			entries.setAll(list(target));
			current = target;
			lastDirectory = target;
			pathTF.setText(target.toString());
		} catch (IOException _) {
			Dialogs.show(AlertType.ERROR, I18n.format("file.error.read", target));
			if (current != null) {
				pathTF.setText(current.toString());
			}
		}
	}

	private void accept() {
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
		stage.close();
	}

	/** Visible children of a folder: folders first, then files with the extension. */
	private static List<Entry> list(Path dir) throws IOException {
		var rows = new ArrayList<Entry>();
		try (Stream<Path> children = Files.list(dir)) {
			for (Path p : (Iterable<Path>) children::iterator) {
				try {
					if (Files.isHidden(p)) {
						continue;
					}
					boolean directory = Files.isDirectory(p);
					if (!directory && !p.getFileName().toString().endsWith(EXTENSION)) {
						continue;
					}
					var attrs = Files.readAttributes(p, BasicFileAttributes.class);
					rows.add(new Entry(p, directory, attrs.size(), attrs.lastModifiedTime().toInstant()));
				} catch (IOException _) {
					// unreadable entry (broken link, no permission): skip it
				}
			}
		} catch (UncheckedIOException e) {
			throw e.getCause();
		}
		rows.sort(Comparator.comparing(Entry::directory, Comparator.reverseOrder())
				.thenComparing(e -> e.name().toLowerCase()));
		return rows;
	}

	private static String humanSize(long bytes) {
		if (bytes < 1024) {
			return bytes + " B";
		}
		double kb = bytes / 1024.0;
		return kb < 1024 ? I18n.decimal(kb, 1) + " KB" : I18n.decimal(kb / 1024, 1) + " MB";
	}
}
