package sahayog.model;

public class RescueRequest extends HelpRequest {
    public RescueRequest(int peopleCount) {
        super(peopleCount);
    }

    @Override
    public int priorityScore() {
        return 40;   // lives at risk right now
    }

    @Override
    public String getType() {
        return "Rescue";
    }
}
