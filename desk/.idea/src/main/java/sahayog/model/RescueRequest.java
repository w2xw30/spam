package sahayog.model;

import java.util.List;

public class RescueRequest extends HelpRequest {
    public RescueRequest(int peopleCount) {
        super(peopleCount);
    }

    @Override
    public int priorityScore() {
        return 40;   // lives at risk right now
    }

    @Override
    public List<SupplyNeed> requiredResources() {
        return List.of(new SupplyNeed("Rescue kit", 1), new SupplyNeed("Stretcher", 1),
                new SupplyNeed("First aid kit", 1));
    }

    @Override
    public String getType() {
        return "Rescue";
    }
}
