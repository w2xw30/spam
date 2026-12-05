package sahayog.trust;

public class NotActionableSignal implements TrustSignal {
    @Override
    public SignalResult evaluate(TrustContext c) {
        if ("not_actionable".equals(c.category)) {
            return new SignalResult("not_actionable", -10, "Model thinks the message does not ask for help");
        }
        return null;
    }
}
