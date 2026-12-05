package sahayog.strategy;

import sahayog.model.HelpRequest;
import sahayog.model.Incident;
import sahayog.model.Team;

import java.util.List;

/** The team whose skills match the most needs. If two are equal, the nearer one wins. */
public class SkillMatchStrategy implements AssignmentStrategy {
    @Override
    public Team choose(Incident incident, List<Team> teams) {
        Team best = null;
        int bestMatches = -1;
        double bestDistance = Double.MAX_VALUE;
        for (Team t : teams) {
            if (!t.isAvailable()) continue;
            int matches = 0;
            for (HelpRequest r : incident.getRequests()) {
                if (t.hasSkill(r.getType())) matches++;
            }
            double d = incident.hasLocation()
                    ? GeoUtils.distanceKm(incident.getLat(), incident.getLng(), t.getLat(), t.getLng()) : 0;
            if (matches > bestMatches || (matches == bestMatches && d < bestDistance)) {
                best = t;
                bestMatches = matches;
                bestDistance = d;
            }
        }
        return best;
    }

    @Override
    public String getName() {
        return "Best skill match";
    }
}
