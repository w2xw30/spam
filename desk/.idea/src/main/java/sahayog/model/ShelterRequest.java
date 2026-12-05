package sahayog.model;

import java.util.List;

public class ShelterRequest extends HelpRequest {
    public ShelterRequest(int peopleCount) {
        super(peopleCount);
    }

    @Override
    public int priorityScore() {
        return 15;
    }

    @Override
    public List<SupplyNeed> requiredResources() {
        int tarps = (int) Math.ceil(getPeopleCount() / 5.0);
        return List.of(new SupplyNeed("Tarpaulin", tarps), new SupplyNeed("Blanket", getPeopleCount()));
    }

    @Override
    public String getType() {
        return "Shelter";
    }
}
