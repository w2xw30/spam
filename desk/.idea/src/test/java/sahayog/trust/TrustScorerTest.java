package sahayog.trust;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TrustScorerTest {

    @Test
    void startsAtFiftyWithNoSignals() {
        TrustScorer scorer = new TrustScorer(List.of());
        assertEquals(50, scorer.score(new TrustContext()).getScore());
    }

    @Test
    void addsUpSignals() {
        TrustContext c = new TrustContext();
        c.hasAccount = true;
        c.emailVerified = true;     // +10
        c.hasLocation = true;
        c.inDisasterZone = true;    // +15
        c.reportCount = 2;          // +5
        TrustScorer.Result r = TrustScorer.withAllSignals().score(c);
        assertEquals(80, r.getScore());
        assertEquals(3, r.getSignals().size());
    }

    @Test
    void neverBelowZero() {
        TrustContext c = new TrustContext();   // anonymous, no location
        c.messageTexts = List.of("send money to esewa, account no 1234567890");
        c.photoReused = true;
        c.notFound = 3;
        assertEquals(0, TrustScorer.withAllSignals().score(c).getScore());
    }

    @Test
    void neverAboveHundred() {
        TrustContext c = new TrustContext();
        c.hasAccount = true;
        c.emailVerified = true;
        c.accountAgeDays = 100;
        c.verifiedBefore = 5;
        c.hasLocation = true;
        c.inDisasterZone = true;
        c.reportCount = 10;
        c.confirmed = 4;
        assertEquals(100, TrustScorer.withAllSignals().score(c).getScore());
    }

    @Test
    void newSignalCanBePluggedIn() {
        TrustSignal alwaysPlusOne = ctx -> new SignalResult("test", 1, "test signal");
        assertEquals(51, new TrustScorer(List.of(alwaysPlusOne)).score(new TrustContext()).getScore());
    }
}
