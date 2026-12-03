package cu.uho.workers.controller.file;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.Tooltip;
import javafx.scene.input.MouseButton;

/**
 * Favorite folders of the file dialog. They are stored one path per line in a
 * text file in the user's home folder, so they survive between sessions.
 */
final class Favorites {

	private static final Path FILE = Path.of(System.getProperty("user.home"), ".workers-favorites.txt");

	private Favorites() {
	}

	/**
	 * Fills the list and makes a click on a favorite call onOpen with its folder.
	 */
	static void setup(ListView<Path> list, Consumer<Path> onOpen) {
		list.getItems().setAll(load());
		list.setCellFactory(_ -> {
			var cell = new ListCell<Path>() {

				@Override
				protected void updateItem(Path p, boolean empty) {
					super.updateItem(p, empty);
					setText(empty || p == null ? null : name(p));
					setTooltip(empty || p == null ? null : new Tooltip(p.toString()));
				}

			};
			// Per cell, so clicking on the empty area of the list does nothing
			cell.setOnMouseClicked(ev -> {
				if (ev.getButton() == MouseButton.PRIMARY && !cell.isEmpty()) {
					onOpen.accept(cell.getItem());
				}
			});
			return cell;
		});
	}

	/**
	 * Saved favorites that still exist. The first time (no file yet) it offers the
	 * home folder and the usual ones inside it.
	 */
	static List<Path> load() {
		var result = new ArrayList<Path>();
		if (Files.exists(FILE)) {
			try {
				for (String line : Files.readAllLines(FILE)) {
					addIfFolder(result, line);
				}
			} catch (IOException _) {
				// unreadable file: start with an empty list
			}
			return result;
		}
		Path home = Path.of(System.getProperty("user.home"));
		addIfFolder(result, home.toString());
		for (String sub : List.of("Desktop", "Documents", "Downloads")) {
			addIfFolder(result, home.resolve(sub).toString());
		}
		return result;
	}

	static void save(List<Path> favorites) {
		try {
			Files.write(FILE, favorites.stream().map(Path::toString).toList());
		} catch (IOException _) {
			// favorites are a convenience: failing to save them is not worth an alert
		}
	}

	private static void addIfFolder(List<Path> list, String text) {
		if (text.isBlank()) {
			return;
		}
		try {
			Path p = Path.of(text.strip());
			if (Files.isDirectory(p) && !list.contains(p)) {
				list.add(p);
			}
		} catch (InvalidPathException _) {
			// ignore a line that is not a valid path
		}
	}

	private static String name(Path p) {
		return p.getFileName() != null ? p.getFileName().toString() : p.toString();
	}

}
