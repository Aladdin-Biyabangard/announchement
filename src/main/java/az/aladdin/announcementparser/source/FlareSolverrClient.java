package az.aladdin.announcementparser.source;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

@Component
public class FlareSolverrClient {

    private static final Logger log = LoggerFactory.getLogger(FlareSolverrClient.class);

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    public FlareSolverrClient(RestTemplate restTemplate, ObjectMapper objectMapper) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
    }

    public boolean isConfigured(String baseUrl) {
        return StringUtils.hasText(baseUrl);
    }

    public String fetchHtml(String baseUrl, String targetUrl) {
        String endpoint = baseUrl.replaceAll("/$", "") + "/v1";
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("cmd", "request.get");
        body.put("url", targetUrl);
        body.put("maxTimeout", 60_000);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<String> response =
                restTemplate.postForEntity(endpoint, new HttpEntity<>(body, headers), String.class);
        if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
            throw new IllegalStateException("FlareSolverr HTTP " + response.getStatusCode().value());
        }
        try {
            JsonNode root = objectMapper.readTree(response.getBody());
            String status = root.path("status").asText();
            if (!"ok".equalsIgnoreCase(status)) {
                String message = root.path("message").asText("unknown error");
                throw new IllegalStateException("FlareSolverr: " + message);
            }
            JsonNode solution = root.path("solution");
            int httpStatus = solution.path("status").asInt(0);
            String html = solution.path("response").asText("");
            if (httpStatus < 200 || httpStatus >= 300 || html.isBlank()) {
                throw new IllegalStateException("FlareSolverr returned HTTP " + httpStatus + " for " + targetUrl);
            }
            log.info("FlareSolverr uğurlu: url={} status={}", targetUrl, httpStatus);
            return html;
        } catch (Exception ex) {
            throw new IllegalStateException("FlareSolverr cavabı oxunmadı: " + ex.getMessage(), ex);
        }
    }
}
