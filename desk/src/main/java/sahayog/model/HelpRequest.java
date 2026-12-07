package sahayog.model;

/**
 * One kind of help an incident needs (abstraction). An incident can need several, e.g. rescue + medical.
 * Each subclass gives its own priority (inheritance + polymorphism).
 */
public abstract class HelpRequest {
    private final int peopleCount;

    protected HelpRequest(int peopleCount) {
        this.peopleCount = Math.max(peopleCount, 1);
    }

    public int getPeopleCount() {
        return peopleCount;
    }

    /** Higher = more important. Used by the triage queue. */
    public abstract int priorityScore();

    public abstract String getType();

    @Override
    public String toString() {
        return getType();
    }

    /** Turns a need word from the database ("rescue", "food", ...) into the right object. */
    public static HelpRequest fromNeed(String need, int people) {
        switch (need.trim().toLowerCase()) {
            case "rescue":  return new RescueRequest(people);
            case "medical": return new MedicalRequest(people);
            case "food":    return new FoodRequest(people);
            case "shelter": return new ShelterRequest(people);
            default:        return new GeneralRequest(people);
        }
    }
}
