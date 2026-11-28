package cu.uho.workers.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import cu.uho.workers.model.Worker;
import cu.uho.workers.model.enums.ValidationError;

public class WorkerService {

	private final List<Worker> workers = new ArrayList<>();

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

	public void add(Worker worker) throws DuplicateWorkerException {
		boolean hasDuplicatedId = workers.stream().map(Worker::getId).anyMatch(w -> w.equals(worker.getId()));
		if (hasDuplicatedId) {
			throw new DuplicateWorkerException(ValidationError.DUPLICATED_WORKER_ID, worker.getId());
		}
		workers.add(worker);
	}

	public void replace(Worker oldWorker, Worker newWorker) {
		int i = workers.indexOf(oldWorker);
		if (i >= 0) {
			workers.set(i, newWorker);
		}
	}

	public void remove(Worker w) {
		workers.remove(w);
	}
	// #endregion CRUD

}
