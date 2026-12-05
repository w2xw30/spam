package sahayog.strategy;

import sahayog.model.Incident;
import sahayog.model.Team;

import java.util.List;

public class NearestTeamStrategy implements AssignmentStrategy {
    @Override
    public Team choose(Incident incident, List<Team> teams) {
        Team best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Team t : teams) {
            if (!t.isAvailable()) continue;
            double d = incident.hasLocation()
                    ? GeoUtils.distanceKm(incident.getLat(), incident.getLng(), t.getLat(), t.getLng())
                    : 0;
            if (d < bestDistance) {
                bestDistance = d;
                best = t;
            }
        }
        return best;
    }

    @Override
    public String getName() {
        return "Nearest team";
    }
}
