package sahayog.strategy;

import sahayog.model.Incident;
import sahayog.model.Team;

import java.util.List;

/** The team with the fewest open tasks. If two are equal, the nearer one wins. */
public class LeastBusyStrategy implements AssignmentStrategy {
    @Override
    public Team choose(Incident incident, List<Team> teams) {
        Team best = null;
        for (Team t : teams) {
            if (!t.isAvailable()) continue;
            if (best == null || t.getActiveAssignments() < best.getActiveAssignments()
                    || (t.getActiveAssignments() == best.getActiveAssignments() && distance(incident, t) < distance(incident, best))) {
                best = t;
            }
        }
        return best;
    }

    private double distance(Incident i, Team t) {
        return i.hasLocation() ? GeoUtils.distanceKm(i.getLat(), i.getLng(), t.getLat(), t.getLng()) : 0;
    }

    @Override
    public String getName() {
        return "Least busy team";
    }
}
