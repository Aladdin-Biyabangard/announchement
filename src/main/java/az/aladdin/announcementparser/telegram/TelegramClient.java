package az.aladdin.announcementparser.telegram;

import az.aladdin.announcementparser.config.AppProperties;
import az.aladdin.announcementparser.telegram.dto.TelegramResponse;
import az.aladdin.announcementparser.telegram.dto.TelegramUpdateResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.HashMap;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
@ConditionalOnProperty(prefix = "app.telegram", name = "enabled", havingValue = "true", matchIfMissing = true)
public class TelegramClient {

    private final RestTemplate restTemplate;
    private final AppProperties properties;
    private final ObjectMapper objectMapper;

    public TelegramClient(RestTemplate restTemplate, AppProperties properties, ObjectMapper objectMapper) {
        this.restTemplate = restTemplate;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    public TelegramUpdateResponse getUpdates(long offset) {
        Map<String, Object> body = new HashMap<>();
        body.put("offset", offset);
        body.put("timeout", 25);
        body.put("allowed_updates", new String[] {"message"});
        return post("getUpdates", body, TelegramUpdateResponse.class);
    }

    public void sendMessage(long chatId, String text) {
        Map<String, Object> body = new HashMap<>();
        body.put("chat_id", chatId);
        body.put("text", text);
        body.put("parse_mode", "HTML");
        body.put("disable_web_page_preview", false);
        post("sendMessage", body, TelegramResponse.class);
    }

    private <T> T post(String method, Map<String, Object> body, Class<T> responseType) {
        String token = properties.telegram().botToken();
        if (token == null || token.isBlank()) {
            throw new IllegalStateException("TELEGRAM_BOT_TOKEN təyin edilməyib");
        }
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        String url = "https://api.telegram.org/bot" + token + "/" + method;
        String responseBody = restTemplate.postForObject(url, new HttpEntity<>(body, headers), String.class);
        try {
            T response = objectMapper.readValue(responseBody, responseType);
            if (response instanceof TelegramResponse telegramResponse && !telegramResponse.ok()) {
                throw new IllegalStateException(
                        "Telegram " + method + " uğursuz: " + telegramResponse.description());
            }
            return response;
        } catch (IllegalStateException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalStateException("Telegram cavabı oxunmadı: " + method, ex);
        }
    }
}
