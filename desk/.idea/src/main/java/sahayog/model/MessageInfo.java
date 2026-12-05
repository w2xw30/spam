package sahayog.model;

import java.time.LocalDateTime;

/** A message as shown in the incident window (read only). */
public class MessageInfo {
    private final String text;
    private final String channel;
    private final String contact;
    private final String predicted;
    private final double confidence;
    private final LocalDateTime receivedAt;

    public MessageInfo(String text, String channel, String contact, String predicted, double confidence, LocalDateTime receivedAt) {
        this.text = text;
        this.channel = channel;
        this.contact = contact;
        this.predicted = predicted;
        this.confidence = confidence;
        this.receivedAt = receivedAt;
    }

    public String getText() { return text; }
    public String getChannel() { return channel; }
    public String getContact() { return contact; }
    public String getPredicted() { return predicted; }
    public double getConfidence() { return confidence; }
    public LocalDateTime getReceivedAt() { return receivedAt; }
}
