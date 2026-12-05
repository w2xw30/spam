package sahayog.exceptions;

/** Thrown when someone tries a status change that is not allowed, e.g. NEW -> RESOLVED. */
public class InvalidStatusException extends Exception {
    public InvalidStatusException(String message) {
        super(message);
    }
}
