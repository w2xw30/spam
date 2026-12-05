package sahayog.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StatusTest {

    @Test
    void newCanBeVerifiedOrFake() {
        assertTrue(Status.NEW.canMoveTo(Status.VERIFIED));
        assertTrue(Status.NEW.canMoveTo(Status.FAKE));
    }

    @Test
    void cannotSkipSteps() {
        assertFalse(Status.NEW.canMoveTo(Status.ASSIGNED));
        assertFalse(Status.NEW.canMoveTo(Status.RESOLVED));
    }

    @Test
    void resolvedIsFinal() {
        assertTrue(Status.RESOLVED.allowedNext().isEmpty());
        assertFalse(Status.RESOLVED.isOpen());
    }

    @Test
    void fakeCanBeReopened() {
        assertTrue(Status.FAKE.canMoveTo(Status.NEW));
    }

    @Test
    void convertsToAndFromDatabase() {
        assertEquals("on_the_way", Status.ON_THE_WAY.toDb());
        assertEquals(Status.ON_THE_WAY, Status.fromDb("on_the_way"));
        assertEquals("On the way", Status.ON_THE_WAY.label());
    }
}
