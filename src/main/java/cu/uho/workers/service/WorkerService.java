package cu.uho.workers.service;

import java.io.IOException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import cu.uho.workers.i18n.I18n;
import cu.uho.workers.model.Laborer;
import cu.uho.workers.model.Manager;
import cu.uho.workers.model.Technician;
import cu.uho.workers.model.ValidationError;
import cu.uho.workers.model.Worker;

/**
 * Domain logic of the workers: the list, its rules, the queries and reading /
 * writing it to a file. It knows nothing about JavaFX, nor about which file is
 * open or whether there are unsaved changes: that session state belongs to
 * WorkerDocument.
 */
public class WorkerService {

	private static final String EXTENSION = ".dat";

	private final ObjectInputFilter filter = ObjectInputFilter.Config.createFilter(
			"cu.uho.workers.model.*;java.util.ArrayList;java.util.HashMap;java.util.EnumMap;java.util.Map$Entry;"
					+ "java.lang.Object;java.lang.Number;java.lang.Integer;java.lang.Double;java.lang.Enum;"
					+ "java.time.Month;!*");
	private final List<Worker> workers = new ArrayList<>();

	// #region CRUD
	/**
	 * Management of workers using Crud operations (GET, POST, PUT, DELETE):
	 * {@link #getAll()} handles GET, {@link #add(Worker)} handles POST,
	 * {@link #replace(Worker, Worker)} handles PUT and {@link #remove(Worker)}
	 * handles DELETE.
	 * 
	 * @return a unmodifiable view of the Workers list
	 */
	public List<Worker> getAll() {
		return Collections.unmodifiableList(workers);
	}

	/** A new list each time, so nobody sees it change under their feet. */
	public List<Manager> getManagers() {
		return workers.stream().filter(Manager.class::isInstance).map(Manager.class::cast).toList();
	}

	public void add(Worker worker) throws DuplicateWorkerException {
		boolean hasDuplicatedId = workers.stream().map(Worker::getId).anyMatch(w -> w.equals(worker.getId()));
		if (hasDuplicatedId) {
			throw new DuplicateWorkerException(ValidationError.DUPLICATED_WORKER_ID, worker.getId());
		}
		workers.add(worker);
	}

	/** @return true if the worker was there and has been removed */
	public boolean remove(Worker w) {
		return workers.remove(w);
	}

	/** @return true if the old worker was there and has been replaced */
	public boolean replace(Worker oldWorker, Worker newWorker) {
		int i = workers.indexOf(oldWorker);
		if (i < 0) {
			return false;
		}
		workers.set(i, newWorker);
		return true;
	}

	/** Replaces the whole list, used to restore an earlier state. */
	public void setAll(List<Worker> newWorkers) {
		workers.clear();
		workers.addAll(newWorkers);
	}
	// #endregion CRUD

	// #region Serialization
	/**
	 * Writes the workers to a file, adding the extension if it is missing.
	 * 
	 * @return the path really written
	 */
	public Path save(Path path) throws IOException {
		if (!path.toString().endsWith(EXTENSION)) {
			path = Path.of(path + EXTENSION);
		}
		try (var out = new ObjectOutputStream(Files.newOutputStream(path))) {
			out.writeObject(new ArrayList<>(workers));
		}
		return path;
	}

	/** Replaces the workers with the content of the file. */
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
		}
		setAll(loaded);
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
}
