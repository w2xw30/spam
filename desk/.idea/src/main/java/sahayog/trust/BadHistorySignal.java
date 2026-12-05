package sahayog.trust;

public class BadHistorySignal implements TrustSignal {
    @Override
    public SignalResult evaluate(TrustContext c) {
        if (c.fakeBefore > 0) {
            return new SignalResult("bad_history", -20, c.fakeBefore + " earlier reports were marked fake");
        }
        return null;
    }
}
