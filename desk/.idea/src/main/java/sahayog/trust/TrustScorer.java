package sahayog.trust;

import java.util.ArrayList;
import java.util.List;

/** Adds up all signals. Starts at 50, result is kept between 0 and 100. */
public class TrustScorer {
    public static final int BASE = 50;
    private final List<TrustSignal> signals;

    public TrustScorer(List<TrustSignal> signals) {
        this.signals = signals;
    }

    /** The full list used by the app. */
    public static TrustScorer withAllSignals() {
        return new TrustScorer(List.of(
                new VerifiedAccountSignal(), new AccountAgeSignal(), new GoodHistorySignal(), new BadHistorySignal(),
                new ScamPatternSignal(), new NotActionableSignal(), new DisasterZoneSignal(),
                new DuplicateImageSignal(), new OldPhotoSignal(), new CorroborationSignal(),
                new CrowdConfirmSignal(), new CrowdNotFoundSignal()));
    }

    public Result score(TrustContext context) {
        List<SignalResult> results = new ArrayList<>();
        int total = BASE;
        for (TrustSignal signal : signals) {
            SignalResult r = signal.evaluate(context);
            if (r != null) {
                results.add(r);
                total += r.getPoints();
            }
        }
        total = Math.max(0, Math.min(100, total));
        return new Result(total, results);
    }

    public static class Result {
        private final int score;
        private final List<SignalResult> signals;

        public Result(int score, List<SignalResult> signals) {
            this.score = score;
            this.signals = signals;
        }

        public int getScore() { return score; }
        public List<SignalResult> getSignals() { return signals; }
    }
}
