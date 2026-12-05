package sahayog.trust;

public class GoodHistorySignal implements TrustSignal {
    @Override
    public SignalResult evaluate(TrustContext c) {
        if (c.verifiedBefore > 0) {
            int points = Math.min(15, 5 * c.verifiedBefore);
            return new SignalResult("good_history", points, c.verifiedBefore + " earlier reports were verified");
        }
        return null;
    }
}
