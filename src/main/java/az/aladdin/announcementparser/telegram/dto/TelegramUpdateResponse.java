package az.aladdin.announcementparser.telegram.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TelegramUpdateResponse(boolean ok, List<TelegramUpdate> result) {
}
