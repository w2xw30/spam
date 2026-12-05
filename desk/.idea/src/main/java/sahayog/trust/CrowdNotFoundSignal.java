package sahayog.trust;

public class CrowdNotFoundSignal implements TrustSignal {
    @Override
    public SignalResult evaluate(TrustContext c) {
        if (c.notFound > 0) {
            return new SignalResult("crowd_not_found", -20 * c.notFound, "Volunteer could not find it");
        }
        return null;
    }
}
