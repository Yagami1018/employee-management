package cu.uho.workers.controller.file;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Favorite folders of the file dialog: reading and writing the list, with no
 * JavaFX (the list widget lives in FileDialogController). They are stored one
 * path per line in a
 * text file in the user's home folder, so they survive between sessions.
 */
final class Favorites {

	private static final Path FILE = Path.of(System.getProperty("user.home"), ".workers-favorites.txt");

	private Favorites() {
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

}
