package sahayog.trust;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** One small test per signal. Written before the signal classes (TDD). */
class TrustSignalsTest {

    private TrustContext ctx() {
        TrustContext c = new TrustContext();
        c.hasAccount = true;
        c.hasLocation = true;
        return c;
    }

    @Test
    void anonymousLosesPoints() {
        TrustContext c = ctx();
        c.hasAccount = false;
        assertEquals(-5, new VerifiedAccountSignal().evaluate(c).getPoints());
    }

    @Test
    void verifiedAccountGainsPoints() {
        TrustContext c = ctx();
        c.emailVerified = true;
        assertEquals(10, new VerifiedAccountSignal().evaluate(c).getPoints());
    }

    @Test
    void unverifiedAccountSaysNothing() {
        assertNull(new VerifiedAccountSignal().evaluate(ctx()));
    }

    @Test
    void oldAccountGainsPoints() {
        TrustContext c = ctx();
        c.accountAgeDays = 8;
        assertEquals(5, new AccountAgeSignal().evaluate(c).getPoints());
        c.accountAgeDays = 7;
        assertNull(new AccountAgeSignal().evaluate(c));
    }

    @Test
    void goodHistoryIsCapped() {
        TrustContext c = ctx();
        c.verifiedBefore = 10;
        assertEquals(15, new GoodHistorySignal().evaluate(c).getPoints());
    }

    @Test
    void badHistoryLosesPoints() {
        TrustContext c = ctx();
        c.fakeBefore = 1;
        assertEquals(-20, new BadHistorySignal().evaluate(c).getPoints());
    }

    @Test
    void scamPatternsAreFound() {
        ScamPatternSignal s = new ScamPatternSignal();
        assertEquals(List.of("asks for payment through a wallet app"), s.reasons("send to my esewa please"));
        assertTrue(s.reasons("Account no: 0123456789").contains("contains a bank account number"));
        assertTrue(s.reasons("please SEND MONEY now").contains("asks to send money"));
        assertTrue(s.reasons("need food in Gorkha").isEmpty());
    }

    @Test
    void scamSignalLosesThirty() {
        TrustContext c = ctx();
        c.messageTexts = List.of("Need help", "transfer funds to khalti 98000");
        assertEquals(-30, new ScamPatternSignal().evaluate(c).getPoints());
    }

    @Test
    void notActionableLosesPoints() {
        TrustContext c = ctx();
        c.category = "not_actionable";
        assertEquals(-10, new NotActionableSignal().evaluate(c).getPoints());
    }

    @Test
    void zoneSignalHasThreeCases() {
        TrustContext c = ctx();
        c.inDisasterZone = true;
        assertEquals(15, new DisasterZoneSignal().evaluate(c).getPoints());
        c.inDisasterZone = false;
        assertEquals(-10, new DisasterZoneSignal().evaluate(c).getPoints());
        c.hasLocation = false;
        assertEquals(-5, new DisasterZoneSignal().evaluate(c).getPoints());
    }

    @Test
    void photoSignals() {
        TrustContext c = ctx();
        assertNull(new DuplicateImageSignal().evaluate(c));
        assertNull(new OldPhotoSignal().evaluate(c));   // -1 = no photo date
        c.photoReused = true;
        c.photoAgeDays = 30;
        assertEquals(-15, new DuplicateImageSignal().evaluate(c).getPoints());
        assertEquals(-10, new OldPhotoSignal().evaluate(c).getPoints());
    }

    @Test
    void corroborationIsCapped() {
        TrustContext c = ctx();
        c.reportCount = 3;
        assertEquals(10, new CorroborationSignal().evaluate(c).getPoints());
        c.reportCount = 10;
        assertEquals(20, new CorroborationSignal().evaluate(c).getPoints());
    }

    @Test
    void crowdSignals() {
        TrustContext c = ctx();
        c.confirmed = 3;
        c.notFound = 1;
        assertEquals(30, new CrowdConfirmSignal().evaluate(c).getPoints());
        assertEquals(-20, new CrowdNotFoundSignal().evaluate(c).getPoints());
    }
}
