package sahayog.strategy;

import sahayog.model.Incident;
import sahayog.model.Team;

import java.util.List;

/** The available team with the fewest open tasks. */
public class LeastBusyStrategy implements AssignmentStrategy {
    @Override
    public Team choose(Incident incident, List<Team> teams) {
        Team best = null;
        for (Team t : teams) {
            if (!t.isAvailable()) {
                continue;
            }
            if (best == null || t.getActiveAssignments() < best.getActiveAssignments()) {
                best = t;
            }
        }
        return best;
    }

    @Override
    public String getName() {
        return "Least busy team";
    }
}
