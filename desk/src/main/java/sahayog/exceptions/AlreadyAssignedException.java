package sahayog.exceptions;

/** Thrown when another coordinator assigned the incident first. */
public class AlreadyAssignedException extends Exception {
    public AlreadyAssignedException(int incidentId) {
        super("Incident " + incidentId + " was already assigned or is not verified any more.");
    }
}
