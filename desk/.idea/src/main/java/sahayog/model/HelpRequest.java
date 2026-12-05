package sahayog.model;

import java.util.List;

/**
 * One kind of help that an incident needs. An incident can need several (e.g. rescue + medical).
 * Each subclass decides its own priority and which supplies it needs (polymorphism).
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

    /** Supply names (as in the supplies table) and how many are needed. */
    public abstract List<SupplyNeed> requiredResources();

    public abstract String getType();

    @Override
    public String toString() {
        return getType();
    }

    /** Factory: turns a need word from the database into the right object. */
    public static HelpRequest fromNeed(String need, int people) {
        switch (need.trim().toLowerCase()) {
            case "rescue":  return new RescueRequest(people);
            case "medical": return new MedicalRequest(people);
            case "food":    return new FoodRequest(people);
            case "shelter": return new ShelterRequest(people);
            default:        return new GeneralRequest(people);
        }
    }

    /** Small helper pair: supply name + quantity. */
    public static class SupplyNeed {
        private final String item;
        private final int quantity;

        public SupplyNeed(String item, int quantity) {
            this.item = item;
            this.quantity = quantity;
        }

        public String getItem() {
            return item;
        }

        public int getQuantity() {
            return quantity;
        }
    }
}
