package sahayog.model;

public class ShelterRequest extends HelpRequest {
    public ShelterRequest(int peopleCount) {
        super(peopleCount);
    }

    @Override
    public int priorityScore() {
        return 15;
    }

    @Override
    public String getType() {
        return "Shelter";
    }
}
