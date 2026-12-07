package sahayog.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** One real-world need. Several messages about the same thing are merged into one incident (by the website). */
public class Incident {
    private final int id;
    private String category;
    private final Urgency urgency;
    private Status status;
    private final String summary;
    private String placeName;
    private String district;
    private double lat;
    private double lng;
    private int peopleCount;
    private int trustScore = 50;
    private int reportCount = 1;
    private int version;
    private LocalDateTime createdAt = LocalDateTime.now();

    // composition: the requests and the history belong to this incident
    private final List<HelpRequest> requests = new ArrayList<>();
    private final List<StatusChange> history = new ArrayList<>();

    public Incident(int id, String category, Urgency urgency, Status status, String summary) {
        this.id = id;
        this.category = category;
        this.urgency = urgency;
        this.status = status;
        this.summary = summary;
    }

    /** Builds the HelpRequest objects from the "needs" column, e.g. "rescue,medical". */
    public void setNeeds(String needs) {
        requests.clear();
        if (needs != null && !needs.isBlank()) {
            for (String need : needs.split(",")) {
                requests.add(HelpRequest.fromNeed(need, peopleCount));
            }
        }
        if (requests.isEmpty()) {
            requests.add(new GeneralRequest(peopleCount));
        }
    }

    /** Triage score: higher = handle first. Urgency counts most, then the most important need, then trust etc. */
    public int priorityScore() {
        int best = 0;
        for (HelpRequest r : requests) {
            best = Math.max(best, r.priorityScore());   // dynamic binding: each subclass answers differently
        }
        int score = urgency.getWeight() * 50 + best + trustScore / 5;   // 50 is more than any need gap, so urgency comes first
        score += Math.min(peopleCount, 50) / 5;
        score += Math.min(reportCount - 1, 5) * 2;
        if ("not_actionable".equals(category)) {
            score -= 30;
        }
        return score;
    }

    public String getNeedsText() {
        List<String> names = new ArrayList<>();
        for (HelpRequest r : requests) {
            names.add(r.getType());
        }
        return String.join(", ", names);
    }

    public String getReference() {
        return String.format("SHY-%06d", id);
    }

    public boolean hasLocation() {
        return placeName != null;
    }

    public String getPlaceText() {
        return hasLocation() ? placeName + ", " + district : "Unknown";
    }

    public void setPlace(String placeName, String district, double lat, double lng) {
        this.placeName = placeName;
        this.district = district;
        this.lat = lat;
        this.lng = lng;
    }

    public int getId() { return id; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public Urgency getUrgency() { return urgency; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public String getSummary() { return summary; }
    public String getDistrict() { return district; }
    public double getLat() { return lat; }
    public double getLng() { return lng; }
    public int getPeopleCount() { return peopleCount; }
    public void setPeopleCount(int peopleCount) { this.peopleCount = peopleCount; }
    public int getTrustScore() { return trustScore; }
    public void setTrustScore(int trustScore) { this.trustScore = trustScore; }
    public int getReportCount() { return reportCount; }
    public void setReportCount(int reportCount) { this.reportCount = reportCount; }
    public int getVersion() { return version; }
    public void setVersion(int version) { this.version = version; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public List<HelpRequest> getRequests() { return requests; }
    public List<StatusChange> getHistory() { return history; }
}
