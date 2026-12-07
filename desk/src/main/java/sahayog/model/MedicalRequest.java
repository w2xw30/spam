package sahayog.model;

public class MedicalRequest extends HelpRequest {
    public MedicalRequest(int peopleCount) {
        super(peopleCount);
    }

    @Override
    public int priorityScore() {
        return 35;
    }

    @Override
    public String getType() {
        return "Medical";
    }
}
