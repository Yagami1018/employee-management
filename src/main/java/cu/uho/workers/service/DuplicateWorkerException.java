package cu.uho.workers.service;

import cu.uho.workers.model.enums.ValidationError;

public class DuplicateWorkerException extends Exception {

    private final String id;
    private final ValidationError error;

    public DuplicateWorkerException(ValidationError error, String id) {
        super(error.name());
        this.id = id;
        this.error = error;
    }

    public ValidationError getError() {
        return error;
    }

    public String getId() {
        return id;
    }

}
