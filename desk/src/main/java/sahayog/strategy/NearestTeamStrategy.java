package sahayog.strategy;

import sahayog.model.Incident;
import sahayog.model.Team;

import java.util.List;

/** The available team whose base is closest to the incident. */
public class NearestTeamStrategy implements AssignmentStrategy {
    @Override
    public Team choose(Incident incident, List<Team> teams) {
        Team best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Team t : teams) {
            if (!t.isAvailable()) {
                continue;
            }
            double d = incident.hasLocation() ? distanceKm(incident.getLat(), incident.getLng(), t.getLat(), t.getLng()) : 0;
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

    /** Straight-line distance in km between two points on Earth (haversine formula). */
    public static double distanceKm(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return 6371 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
