package sahayog.service;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import sahayog.config.AppConfig;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/** Talks to the PHP website: the model runs there, so Java and the website give the same answer. */
public class AiClient {
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final Gson gson = new Gson();
    private final String base = AppConfig.get("api.base");

    /** Shape of the JSON from /api/classify (Gson fills the fields by name). */
    public static class Analysis {
        public String category;
        public double confidence;
        public List<String> needs;
        public String urgency;
        public Integer people_count;
        public Place place;
        public Map<String, Double> top_words;
        public List<String> scam_reasons;
        public String model_version;
    }

    public static class Place {
        public int id;
        public String name;
        public String district;
    }

    public static class HotlineResult {
        public int incident_id;
        public String reference;
        public boolean merged;
        public int trust_score;
        public Analysis analysis;
    }

    public Analysis classify(String text) throws IOException, InterruptedException {
        JsonObject body = new JsonObject();
        body.addProperty("text", text);
        String json = post("/api/classify", body.toString(), false);
        return gson.fromJson(json, Analysis.class);
    }

    /** Saves what a caller said as a new message (goes through the same pipeline as the website). */
    public HotlineResult submitHotline(String text, String callerName, String callerPhone, int operatorId)
            throws IOException, InterruptedException {
        JsonObject body = new JsonObject();
        body.addProperty("text", text);
        body.addProperty("caller_name", callerName);
        body.addProperty("caller_phone", callerPhone);
        body.addProperty("operator_id", operatorId);
        String json = post("/api/hotline", body.toString(), true);
        return gson.fromJson(json, HotlineResult.class);
    }

    private String post(String path, String json, boolean withKey) throws IOException, InterruptedException {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(base + path))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json));
        if (withKey) {
            request.header("X-Api-Key", AppConfig.get("api.key"));
        }
        HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() >= 400) {
            JsonObject error = gson.fromJson(response.body(), JsonObject.class);
            String message = error != null && error.has("error") ? error.get("error").getAsString() : "HTTP " + response.statusCode();
            throw new IOException("Server said: " + message);
        }
        return response.body();
    }
}
