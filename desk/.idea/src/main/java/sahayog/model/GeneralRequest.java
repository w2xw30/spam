package sahayog.model;

import java.util.List;

/** Used when the message did not say what kind of help is needed. */
public class GeneralRequest extends HelpRequest {
    public GeneralRequest(int peopleCount) {
        super(peopleCount);
    }

    @Override
    public int priorityScore() {
        return 5;
    }

    @Override
    public List<SupplyNeed> requiredResources() {
        return List.of();
    }

    @Override
    public String getType() {
        return "General";
    }
}
