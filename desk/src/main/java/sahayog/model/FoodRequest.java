package sahayog.model;

public class FoodRequest extends HelpRequest {
    public FoodRequest(int peopleCount) {
        super(peopleCount);
    }

    @Override
    public int priorityScore() {
        return 20;
    }

    @Override
    public String getType() {
        return "Food";
    }
}
