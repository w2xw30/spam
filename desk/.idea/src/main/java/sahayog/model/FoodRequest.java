package sahayog.model;

import java.util.List;

public class FoodRequest extends HelpRequest {
    public FoodRequest(int peopleCount) {
        super(peopleCount);
    }

    @Override
    public int priorityScore() {
        return 20;
    }

    @Override
    public List<SupplyNeed> requiredResources() {
        // about 3 days of rice and water per person (or per family when a family count was given)
        return List.of(new SupplyNeed("Rice", getPeopleCount() * 2), new SupplyNeed("Drinking water", getPeopleCount() * 9));
    }

    @Override
    public String getType() {
        return "Food";
    }
}
