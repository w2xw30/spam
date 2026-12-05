package sahayog.trust;

public class DisasterZoneSignal implements TrustSignal {
    @Override
    public SignalResult evaluate(TrustContext c) {
        if (!c.hasLocation) {
            return new SignalResult("no_location", -5, "No place found in the message");
        }
        if (c.inDisasterZone) {
            return new SignalResult("disaster_zone", 15, "Place is inside an active disaster zone");
        }
        return new SignalResult("outside_zone", -10, "Place is not inside any active disaster zone");
    }
}
