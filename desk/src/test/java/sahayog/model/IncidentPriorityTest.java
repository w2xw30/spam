package sahayog.model;

import org.junit.jupiter.api.Test;
import sahayog.service.TriageQueue;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class IncidentPriorityTest {

    static Incident make(int id, Urgency urgency, String needs, int trust) {
        Incident i = new Incident(id, "request", urgency, Status.NEW, "test " + id);
        i.setPeopleCount(2);
        i.setNeeds(needs);
        i.setTrustScore(trust);
        return i;
    }

    @Test
    void needsBecomeHelpRequestObjects() {
        Incident i = make(1, Urgency.HIGH, "rescue,medical", 50);
        assertEquals(2, i.getRequests().size());
        assertInstanceOf(RescueRequest.class, i.getRequests().get(0));
        assertEquals("Rescue, Medical", i.getNeedsText());
    }

    @Test
    void noNeedsGivesGeneralRequest() {
        Incident i = make(1, Urgency.LOW, "", 50);
        assertInstanceOf(GeneralRequest.class, i.getRequests().get(0));
    }

    @Test
    void criticalComesBeforeHigh() {
        Incident critical = make(1, Urgency.CRITICAL, "shelter", 50);
        Incident high = make(2, Urgency.HIGH, "rescue", 50);
        assertTrue(critical.priorityScore() > high.priorityScore());
    }

    @Test
    void sameUrgencyRescueBeforeFood() {
        Incident rescue = make(1, Urgency.HIGH, "rescue", 50);
        Incident food = make(2, Urgency.HIGH, "food", 50);
        assertTrue(rescue.priorityScore() > food.priorityScore());
    }

    @Test
    void notActionableGoesDown() {
        Incident a = make(1, Urgency.LOW, "", 50);
        Incident b = make(2, Urgency.LOW, "", 50);
        b.setCategory("not_actionable");
        assertTrue(a.priorityScore() > b.priorityScore());
    }

    @Test
    void queueGivesMostImportantFirst() {
        TriageQueue q = new TriageQueue();
        q.load(List.of(make(1, Urgency.LOW, "food", 50), make(2, Urgency.CRITICAL, "rescue", 50), make(3, Urgency.MEDIUM, "medical", 50)));
        List<Incident> order = q.inOrder();
        assertEquals(2, order.get(0).getId());
        assertEquals(3, order.get(1).getId());
        assertEquals(1, order.get(2).getId());
        assertEquals(3, q.size());   // inOrder() does not empty the queue
    }

    @Test
    void olderFirstWhenScoresAreEqual() {
        Incident older = make(1, Urgency.HIGH, "food", 50);
        older.setCreatedAt(LocalDateTime.now().minusHours(2));
        Incident newer = make(2, Urgency.HIGH, "food", 50);
        TriageQueue q = new TriageQueue();
        q.add(newer);
        q.add(older);
        assertEquals(1, q.poll().getId());
    }

    @Test
    void referenceFormat() {
        assertEquals("SHY-000042", make(42, Urgency.LOW, "", 50).getReference());
    }
}
