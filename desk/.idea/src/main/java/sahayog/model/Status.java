package sahayog.model;

import java.util.List;

/** Incident status and the allowed changes (same rules as Incident::NEXT_STATUS in PHP). */
public enum Status {
    NEW, VERIFIED, ASSIGNED, ON_THE_WAY, RESOLVED, FAKE;

    public List<Status> allowedNext() {
        switch (this) {
            case NEW:        return List.of(VERIFIED, FAKE);
            case VERIFIED:   return List.of(ASSIGNED, RESOLVED, FAKE);
            case ASSIGNED:   return List.of(ON_THE_WAY, RESOLVED);
            case ON_THE_WAY: return List.of(RESOLVED);
            case FAKE:       return List.of(NEW);
            default:         return List.of();   // RESOLVED is final
        }
    }

    public boolean canMoveTo(Status next) {
        return allowedNext().contains(next);
    }

    public boolean isOpen() {
        return this != RESOLVED && this != FAKE;
    }

    /** Value stored in MySQL, e.g. "on_the_way". */
    public String toDb() {
        return name().toLowerCase();
    }

    public static Status fromDb(String value) {
        return Status.valueOf(value.toUpperCase());
    }

    /** Text shown on screen, e.g. "On the way". */
    public String label() {
        String text = name().replace('_', ' ').toLowerCase();
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }
}
