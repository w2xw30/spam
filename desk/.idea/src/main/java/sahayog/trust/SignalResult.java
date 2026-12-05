package sahayog.trust;

/** What one signal decided: its name, the points (+ or -) and a reason a person can read. */
public class SignalResult {
    private final String name;
    private final int points;
    private final String reason;

    public SignalResult(String name, int points, String reason) {
        this.name = name;
        this.points = points;
        this.reason = reason;
    }

    public String getName() { return name; }
    public int getPoints() { return points; }
    public String getReason() { return reason; }
}
