package sahayog.trust;

public class AccountAgeSignal implements TrustSignal {
    @Override
    public SignalResult evaluate(TrustContext c) {
        if (c.hasAccount && c.accountAgeDays > 7) {
            return new SignalResult("account_age", 5, "Account is older than 7 days");
        }
        return null;
    }
}
