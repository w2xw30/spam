package sahayog.model;

import java.util.HashSet;
import java.util.Set;

/** A response team, e.g. a Red Cross rescue unit. */
public class Team {
    private final int id;
    private final String name;
    private final Set<String> skills = new HashSet<>();   // a set ignores duplicate skills
    private String baseName;
    private double lat;
    private double lng;
    private boolean available;
    private int activeAssignments;

    public Team(int id, String name, String skills, boolean available) {
        this.id = id;
        this.name = name;
        this.available = available;
        if (skills != null) {
            for (String s : skills.split(",")) {
                if (!s.isBlank()) {
                    this.skills.add(s.trim().toLowerCase());
                }
            }
        }
    }

    public void setBase(String baseName, double lat, double lng) {
        this.baseName = baseName;
        this.lat = lat;
        this.lng = lng;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public Set<String> getSkills() { return skills; }
    public String getSkillsText() { return String.join(", ", skills); }
    public String getBaseName() { return baseName; }
    public double getLat() { return lat; }
    public double getLng() { return lng; }
    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }
    public int getActiveAssignments() { return activeAssignments; }
    public void setActiveAssignments(int activeAssignments) { this.activeAssignments = activeAssignments; }

    @Override
    public String toString() {
        return name;
    }
}
