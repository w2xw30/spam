package sahayog.trust;

public class CrowdConfirmSignal implements TrustSignal {
    @Override
    public SignalResult evaluate(TrustContext c) {
        if (c.confirmed > 0) {
            return new SignalResult("crowd_confirmed", Math.min(30, 15 * c.confirmed), "Volunteer confirmed it on the ground");
        }
        return null;
    }
}
