package cu.uho.workers.service;

import java.io.File;
import java.io.IOException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

import cu.uho.workers.i18n.I18n;
import cu.uho.workers.model.Laborer;
import cu.uho.workers.model.Manager;
import cu.uho.workers.model.Technician;
import cu.uho.workers.model.ValidationError;
import cu.uho.workers.model.Worker;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.SimpleObjectProperty;

public class WorkerService {

	private Path opened;
	private final ObjectInputFilter filter = ObjectInputFilter.Config.createFilter(
			"cu.uho.workers.model.*;java.util.ArrayList;java.lang.Object;"
					+ "java.util.HashMap;java.util.EnumMap;java.util.Map$Entry;"
					+ "java.lang.Number;java.lang.Integer;java.lang.Double;java.lang.Enum;java.time.Month;!*");
	private final List<Worker> workers = new ArrayList<>();
	private final List<Manager> managers = new ArrayList<>();
	private final ObjectProperty<File> currentFile = new SimpleObjectProperty<>(null);
	private final ReadOnlyBooleanWrapper modified = new ReadOnlyBooleanWrapper(false);
	private final ReadOnlyBooleanWrapper canUndo = new ReadOnlyBooleanWrapper(false);
	private final ReadOnlyBooleanWrapper canRedo = new ReadOnlyBooleanWrapper(false);
	private final Deque<List<Worker>> undoStack = new ArrayDeque<>();
	private final Deque<List<Worker>> redoStack = new ArrayDeque<>();

	public Path getOpened() {
		return opened;
	}

	public ReadOnlyBooleanProperty modifiedProperty() {
		return modified;
	}

	public ReadOnlyBooleanProperty canUndoProperty() {
		return canUndo;
	}

	public ReadOnlyBooleanProperty canRedoProperty() {
		return canRedo;
	}

	public ObjectProperty<File> currentFileProperty() {
		return currentFile;
	}

	// #region CRUD
	/**
	 * Management of workers using Crud operations (GET, POST, PUT, DELETE):
	 * {@link #getAll()} handles GET, {@link #add(Worker)} handles
	 * POST, {@link #replace(Worker, Worker)} handles PUT and
	 * {@link #remove(Worker)} handles DELETE.
	 * 
	 * @return a unmodifiable view of the Workers list
	 */
	public List<Worker> getAll() {
		return Collections.unmodifiableList(workers);
	}

	public List<Manager> getManagers() {
		managers.clear();
		workers.stream().filter(Manager.class::isInstance).map(Manager.class::cast).forEach(managers::add);
		return Collections.unmodifiableList(managers);
	}

	public void add(Worker worker) throws DuplicateWorkerException {
		boolean hasDuplicatedId = workers.stream().map(Worker::getId).anyMatch(w -> w.equals(worker.getId()));
		if (hasDuplicatedId) {
			throw new DuplicateWorkerException(ValidationError.DUPLICATED_WORKER_ID, worker.getId());
		}
		record();
		workers.add(worker);
	}

	public void remove(Worker w) {
		if (!workers.contains(w)) {
			return;
		}
		record();
		workers.remove(w);
	}

	public void replace(Worker oldWorker, Worker newWorker) {
		int i = workers.indexOf(oldWorker);
		if (i >= 0) {
			record();
			workers.set(i, newWorker);
		}
	}
	// #endregion CRUD

	// #region Serialization
	public void save(Path path) throws IOException {
		if (!path.toString().endsWith(".dat")) {
			path = Path.of(path.toString() + ".dat");
		}
		try (var out = new ObjectOutputStream(Files.newOutputStream(path))) {
			out.writeObject(new ArrayList<>(workers));
			opened = path;
			clearHistory();
		}
	}

	public void save() throws IOException {
		try (var out = new ObjectOutputStream(Files.newOutputStream(opened))) {
			out.writeObject(new ArrayList<>(workers));
			clearHistory();
		}
	}

	public void load(Path path) throws IOException, ClassNotFoundException {
		List<Worker> loaded = new ArrayList<>();
		var inputError = I18n.get("error.file.invalidContent");
		try (var in = new ObjectInputStream(Files.newInputStream(path))) {
			in.setObjectInputFilter(filter);
			if (!(in.readObject() instanceof List<?> content)) {
				throw new IOException(inputError);
			}
			for (Object element : content) {
				if (!(element instanceof Worker w)) {
					throw new IOException(inputError);
				}
				loaded.add(w);
			}
			workers.clear();
			workers.addAll(loaded);
			opened = path;
			clearHistory();
		}
	}
	// #endregion Serialization

	// #region predefined queries
	public int laborersAgeAverageQuery(int selectedGroup) {
		return (int) workers.stream().filter(Laborer.class::isInstance).map(Laborer.class::cast)
				.filter(l -> l.getSalaryGroup() == selectedGroup).mapToInt(Worker::getAge).average().orElse(0.0);
	}

	public int laborersShiftingCountQuery() {
		return (int) workers.stream().filter(Laborer.class::isInstance).map(Laborer.class::cast)
				.filter(Laborer::hasRotatingShifts).count();
	}

	public int workersRankingQuery(Worker w) {
		return 1 + (int) workers.stream().filter(o -> o.getClass() == w.getClass()).mapToDouble(Worker::getAverage)
				.filter(o -> o > w.getAverage()).count();
	}

	public int workersSameCategoryCount(Worker w) {
		return (int) workers.stream().filter(o -> o.getClass() == w.getClass()).count();
	}

	public double averageANIRQuery() {
		return workers.stream().filter(Technician.class::isInstance).map(Technician.class::cast)
				.filter(Technician::isAnirMember).mapToDouble(Worker::getAverage).average().orElse(0.0);
	}
	// #endregion predefined queries

	// #region history
	private void record() {
		undoStack.push(List.copyOf(workers));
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

	public void undo() {
		travel(undoStack, redoStack);
	}

	public void redo() {
		travel(redoStack, undoStack);
	}

	private <D extends Deque<List<Worker>>> void travel(D from, D to) {
		if (from.isEmpty()) {
			return;
		}
		to.push(List.copyOf(workers));
		workers.clear();
		workers.addAll(from.pop());
		updateFlags();
	}

	// #endregion history
}
