package sahayog.trust;

public class CorroborationSignal implements TrustSignal {
    @Override
    public SignalResult evaluate(TrustContext c) {
        if (c.reportCount > 1) {
            int others = c.reportCount - 1;
            return new SignalResult("corroborated", Math.min(20, 5 * others), others + " other reports about the same need");
        }
        return null;
    }
}
