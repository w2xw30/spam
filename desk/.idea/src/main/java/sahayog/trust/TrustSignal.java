package sahayog.trust;

/**
 * One piece of evidence for or against a report being real.
 * To add a new signal we write a new class; TrustScorer does not change (open/closed principle).
 */
public interface TrustSignal {
    /** Returns the result, or null if this signal has nothing to say about the incident. */
    SignalResult evaluate(TrustContext context);
}
