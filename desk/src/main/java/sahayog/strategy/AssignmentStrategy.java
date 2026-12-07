package sahayog.strategy;

import sahayog.model.Incident;
import sahayog.model.Team;

import java.util.List;

/**
 * Strategy pattern: different ways to pick a team. The screen only knows this interface,
 * so a new way can be added without changing the screen (open/closed principle).
 */
public interface AssignmentStrategy {
    /** Returns the best available team, or null if no team is available. */
    Team choose(Incident incident, List<Team> teams);

    String getName();
}
