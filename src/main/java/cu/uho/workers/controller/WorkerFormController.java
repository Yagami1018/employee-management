package cu.uho.workers.controller;

import java.util.Optional;

import cu.uho.workers.model.Worker;

public class WorkerFormController {
    private Worker result;

    public void setWorker(Worker worker) {
    }

    public Optional<Worker> getResult() {
        return Optional.ofNullable(result);
    }
}
