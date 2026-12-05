package sahayog.trust;

public class VerifiedAccountSignal implements TrustSignal {
    @Override
    public SignalResult evaluate(TrustContext c) {
        if (!c.hasAccount) {
            return new SignalResult("anonymous", -5, "Sent without an account");
        }
        if (c.emailVerified) {
            return new SignalResult("verified_account", 10, "Reporter has a verified account");
        }
        return null;
    }
}
