package cu.uho.workers.controller.file;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import cu.uho.workers.i18n.I18n;

/**
 * Pure logic of the file dialog (no JavaFX controls): lists the visible
 * children of a folder and formats sizes.
 */
final class FileListing {

	static final String EXTENSION = ".dat";

	/** One row of the file table, with the attributes read once when listing. */
	record Entry(Path path, boolean directory, long size, Instant modified) {

		String name() {
			return path.getFileName().toString();
		}

	}

	private FileListing() {
	}

	/** Roots of the file system: "/" on Linux and Mac, one per drive on Windows. */
	static List<Path> roots() {
		var roots = new ArrayList<Path>();
		FileSystems.getDefault().getRootDirectories().forEach(roots::add);
		return roots;
	}

	/**
	 * Visible children of a folder: folders first, then files with the extension.
	 */
	static List<Entry> list(Path dir) throws IOException {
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

	/**
	 * Deletes a file with the application extension. Folders and any other kind of
	 * file are refused (returns false) so a bug or a wrong selection can never wipe
	 * something else. The deletion is permanent.
	 */
	static boolean deleteFile(Path file) throws IOException {
		if (Files.isDirectory(file) || !file.getFileName().toString().endsWith(EXTENSION)) {
			return false;
		}
		Files.delete(file);
		return true;
	}

	static String humanSize(long bytes) {
		if (bytes < 1024) {
			return bytes + " B";
		}
		double kb = bytes / 1024.0;
		return kb < 1024 ? I18n.decimal(kb, 1) + " KB" : I18n.decimal(kb / 1024, 1) + " MB";
	}

}
