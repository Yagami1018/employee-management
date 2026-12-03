package cu.uho.workers.document;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

import cu.uho.workers.model.Manager;
import cu.uho.workers.model.Worker;
import cu.uho.workers.service.DuplicateWorkerException;
import cu.uho.workers.service.WorkerService;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;

/**
 * The workers the user is working on right now: which file they came from,
 * whether there are unsaved changes and the undo / redo history. All edits go
 * through here so each one is recorded; the rules and queries stay in
 * WorkerService (see {@link #service()}).
 * <p>
 * The history only holds changes not saved yet: saving or loading empties it.
 * That makes "modified" simply "there is something to undo".
 * <p>
 * It works because a Worker is never changed after it enters the document:
 * editing one replaces it with a new object, so a copy of the list is enough to
 * restore an earlier state.
 */
public class WorkerDocument {

	private final WorkerService service;
	private final ReadOnlyObjectWrapper<Path> currentFile = new ReadOnlyObjectWrapper<>();
	private final ReadOnlyBooleanWrapper modified = new ReadOnlyBooleanWrapper(false);
	private final ReadOnlyBooleanWrapper canUndo = new ReadOnlyBooleanWrapper(false);
	private final ReadOnlyBooleanWrapper canRedo = new ReadOnlyBooleanWrapper(false);
	private final Deque<List<Worker>> undoStack = new ArrayDeque<>();
	private final Deque<List<Worker>> redoStack = new ArrayDeque<>();

	public WorkerDocument(WorkerService service) {
		this.service = service;
	}

	/** For the queries and anything else that does not change the document. */
	public WorkerService service() {
		return service;
	}

	// #region State, read only for the views
	public ReadOnlyObjectProperty<Path> currentFileProperty() {
		return currentFile.getReadOnlyProperty();
	}

	public ReadOnlyBooleanProperty modifiedProperty() {
		return modified.getReadOnlyProperty();
	}

	public ReadOnlyBooleanProperty canUndoProperty() {
		return canUndo.getReadOnlyProperty();
	}

	public ReadOnlyBooleanProperty canRedoProperty() {
		return canRedo.getReadOnlyProperty();
	}

	public List<Worker> getAll() {
		return service.getAll();
	}

	public List<Manager> getManagers() {
		return service.getManagers();
	}
	// #endregion State

	// #region Edits: each one that changes something is recorded
	public void add(Worker worker) throws DuplicateWorkerException {
		List<Worker> before = snapshot();
		service.add(worker); // if it throws, nothing is recorded
		commit(before);
	}

	public void replace(Worker oldWorker, Worker newWorker) {
		List<Worker> before = snapshot();
		if (service.replace(oldWorker, newWorker)) {
			commit(before);
		}
	}

	public void remove(Worker worker) {
		List<Worker> before = snapshot();
		if (service.remove(worker)) {
			commit(before);
		}
	}
	// #endregion Edits

	// #region History
	public void undo() {
		travel(undoStack, redoStack);
	}

	public void redo() {
		travel(redoStack, undoStack);
	}

	private void travel(Deque<List<Worker>> from, Deque<List<Worker>> to) {
		if (from.isEmpty()) {
			return;
		}
		to.push(snapshot());
		service.setAll(from.pop());
		updateFlags();
	}

	private List<Worker> snapshot() {
		return List.copyOf(service.getAll());
	}

	/**
	 * Records the state before an edit; a new edit cancels what could be redone.
	 */
	private void commit(List<Worker> before) {
		undoStack.push(before);
		redoStack.clear();
		updateFlags();
	}

	private void clearHistory() {
		undoStack.clear();
		redoStack.clear();
		updateFlags();
	}

	private void updateFlags() {
		canUndo.set(!undoStack.isEmpty());
		canRedo.set(!redoStack.isEmpty());
		modified.set(!undoStack.isEmpty());
	}
	// #endregion History

	// #region Files
	/** Saves to the current file. There must be one (check currentFileProperty). */
	public void save() throws IOException {
		service.save(currentFile.get());
		clearHistory();
	}

	public void saveAs(Path path) throws IOException {
		currentFile.set(service.save(path)); // the service may add the extension
		clearHistory();
	}

	public void load(Path path) throws IOException, ClassNotFoundException {
		service.load(path);
		currentFile.set(path);
		clearHistory();
	}

	// #endregion Files
}
