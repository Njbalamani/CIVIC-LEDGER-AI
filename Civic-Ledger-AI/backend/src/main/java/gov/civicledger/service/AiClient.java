package gov.civicledger.service;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.Map;

@Component
public class AiClient {

    private final RestClient restClient;

    public AiClient(@Value("${civicledger.ai.base-url}") String baseUrl,
                    @Value("${civicledger.ai.timeout-ms}") long timeoutMs) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(timeoutMs));
        factory.setReadTimeout(Duration.ofMillis(Math.max(timeoutMs, 4000)));
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
    }

    public JsonNode post(String path, Object body) {
        try {
            return restClient.post().uri(path).body(body).retrieve().body(JsonNode.class);
        } catch (RestClientException ex) {
            throw new IllegalStateException("AI service is currently unavailable: " + ex.getMessage());
        }
    }

    public JsonNode get(String path) {
        try {
            return restClient.get().uri(path).retrieve().body(JsonNode.class);
        } catch (RestClientException ex) {
            throw new IllegalStateException("AI service is currently unavailable: " + ex.getMessage());
        }
    }

    public boolean isHealthy() {
        try {
            JsonNode node = get("/health");
            return node != null && "ok".equalsIgnoreCase(node.path("status").asText());
        } catch (Exception e) {
            return false;
        }
    }

    public JsonNode detectAnomalies(Map<String, Object> payload) {
        return post("/detect/anomalies", payload);
    }

    public JsonNode detectDuplicates(Map<String, Object> payload) {
        return post("/detect/duplicates", payload);
    }

    public JsonNode forecast(Map<String, Object> payload) {
        return post("/forecast/budget", payload);
    }

    public JsonNode procurementAnalysis(Map<String, Object> payload) {
        return post("/analysis/procurement", payload);
    }

    public JsonNode projectRisk(Map<String, Object> payload) {
        return post("/analysis/project-risk", payload);
    }

    public JsonNode summarize(Map<String, Object> payload) {
        return post("/summarize/report", payload);
    }
}
