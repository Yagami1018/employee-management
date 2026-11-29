package cu.uho.workers.model;

public class InvalidWorkerDataException extends IllegalArgumentException {

	private static final long serialVersionUID = 0L;
	private final ValidationError error;
	private final int idLength;

	public InvalidWorkerDataException(ValidationError error) {
		super(error.name());
		this.error = error;
		this.idLength = 0;
	}

	public InvalidWorkerDataException(int idLength) {
		super(ValidationError.INVALID_ID_FORMAT.name());
		this.error = ValidationError.INVALID_ID_FORMAT;
		this.idLength = idLength;
	}

	public ValidationError getError() {
		return error;
	}

	public int getIdLength() {
		return idLength;
	}

}
