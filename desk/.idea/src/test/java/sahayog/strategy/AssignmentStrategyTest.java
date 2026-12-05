package sahayog.strategy;

import org.junit.jupiter.api.Test;
import sahayog.model.Incident;
import sahayog.model.Status;
import sahayog.model.Team;
import sahayog.model.Urgency;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AssignmentStrategyTest {

    // incident in Barhabise (Sindhupalchowk)
    private Incident incident(String needs) {
        Incident i = new Incident(1, "request", Urgency.CRITICAL, Status.VERIFIED, "test");
        i.setNeeds(needs);
        i.setPlace("Barhabise", "Sindhupalchowk", 27.82, 85.90);
        return i;
    }

    private Team team(int id, String skills, double lat, double lng, int busy, boolean available) {
        Team t = new Team(id, "Team " + id, skills, available);
        t.setBase("base", lat, lng);
        t.setActiveAssignments(busy);
        return t;
    }

    private final Team kathmandu = team(1, "food", 27.71, 85.32, 0, true);      // ~58 km
    private final Team melamchi = team(2, "medical", 27.83, 85.54, 3, true);    // ~35 km
    private final Team gorkha = team(3, "rescue,medical", 28.0, 84.6, 1, true); // ~130 km
    private final List<Team> teams = List.of(kathmandu, melamchi, gorkha);

    @Test
    void nearestPicksClosest() {
        assertEquals(2, new NearestTeamStrategy().choose(incident("rescue"), teams).getId());
    }

    @Test
    void leastBusyPicksFewestTasks() {
        assertEquals(1, new LeastBusyStrategy().choose(incident("rescue"), teams).getId());
    }

    @Test
    void skillMatchPicksMostMatchingSkills() {
        assertEquals(3, new SkillMatchStrategy().choose(incident("rescue,medical"), teams).getId());
    }

    @Test
    void skillMatchTieGoesToNearest() {
        // only "medical" needed: Melamchi and Gorkha both match one skill, Melamchi is nearer
        assertEquals(2, new SkillMatchStrategy().choose(incident("medical"), teams).getId());
    }

    @Test
    void unavailableTeamsAreSkipped() {
        Team busy = team(4, "rescue", 27.82, 85.90, 0, false);
        assertNull(new NearestTeamStrategy().choose(incident("rescue"), List.of(busy)));
    }

    @Test
    void distanceIsAboutRight() {
        // Kathmandu to Pokhara is about 140 km in a straight line
        double km = GeoUtils.distanceKm(27.7172, 85.3240, 28.2096, 83.9856);
        assertTrue(km > 130 && km < 150, "was " + km);
    }
}
