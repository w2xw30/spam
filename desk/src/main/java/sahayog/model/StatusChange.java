package sahayog.model;

import java.time.LocalDateTime;

/** One line of an incident's history. */
public class StatusChange {
    private final String from;
    private final String to;
    private final String changedBy;
    private final String note;
    private final LocalDateTime changedAt;

    public StatusChange(String from, String to, String changedBy, String note, LocalDateTime changedAt) {
        this.from = from;
        this.to = to;
        this.changedBy = changedBy;
        this.note = note;
        this.changedAt = changedAt;
    }

    public String getFrom() { return from; }
    public String getTo() { return to; }
    public String getChangedBy() { return changedBy; }
    public String getNote() { return note; }
    public LocalDateTime getChangedAt() { return changedAt; }
}
