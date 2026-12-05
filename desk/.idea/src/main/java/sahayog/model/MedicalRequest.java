package sahayog.model;

import java.util.List;

public class MedicalRequest extends HelpRequest {
    public MedicalRequest(int peopleCount) {
        super(peopleCount);
    }

    @Override
    public int priorityScore() {
        return 35;
    }

    @Override
    public List<SupplyNeed> requiredResources() {
        int kits = (int) Math.ceil(getPeopleCount() / 5.0);
        return List.of(new SupplyNeed("First aid kit", kits), new SupplyNeed("Medicine pack", kits));
    }

    @Override
    public String getType() {
        return "Medical";
    }
}
