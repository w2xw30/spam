package sahayog.trust;

public class DuplicateImageSignal implements TrustSignal {
    @Override
    public SignalResult evaluate(TrustContext c) {
        if (c.photoReused) {
            return new SignalResult("reused_photo", -15, "The same photo was used in another report");
        }
        return null;
    }
}
