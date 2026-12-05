package sahayog.model;

public enum Urgency {
    CRITICAL(4), HIGH(3), MEDIUM(2), LOW(1);

    private final int weight;

    Urgency(int weight) {
        this.weight = weight;
    }

    public int getWeight() {
        return weight;
    }

    public static Urgency fromDb(String value) {
        return Urgency.valueOf(value.toUpperCase());
    }

    public String label() {
        return name().charAt(0) + name().substring(1).toLowerCase();
    }
}
