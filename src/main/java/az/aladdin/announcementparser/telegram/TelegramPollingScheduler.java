package az.aladdin.announcementparser.telegram;

import az.aladdin.announcementparser.config.AppProperties;
import az.aladdin.announcementparser.telegram.dto.TelegramUpdate;
import az.aladdin.announcementparser.telegram.dto.TelegramUpdateResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.telegram", name = "enabled", havingValue = "true", matchIfMissing = true)
public class TelegramPollingScheduler {

    private static final Logger log = LoggerFactory.getLogger(TelegramPollingScheduler.class);

    private final TelegramClient telegramClient;
    private final TelegramUpdateOffsetStore offsetStore;
    private final TelegramCommandHandler commandHandler;
    private final AppProperties properties;

    public TelegramPollingScheduler(
            TelegramClient telegramClient,
            TelegramUpdateOffsetStore offsetStore,
            TelegramCommandHandler commandHandler,
            AppProperties properties) {
        this.telegramClient = telegramClient;
        this.offsetStore = offsetStore;
        this.commandHandler = commandHandler;
        this.properties = properties;
    }

    @Scheduled(fixedDelayString = "${app.telegram.polling-interval-ms:1500}")
    public void pollUpdates() {
        if (properties.telegram().botToken() == null || properties.telegram().botToken().isBlank()) {
            return;
        }
        long offset = offsetStore.currentOffset();
        TelegramUpdateResponse response = telegramClient.getUpdates(offset);
        if (response.result() == null || response.result().isEmpty()) {
            return;
        }
        long nextOffset = offset;
        for (TelegramUpdate update : response.result()) {
            nextOffset = update.updateId() + 1;
            if (update.message() != null) {
                try {
                    commandHandler.handle(update.message());
                } catch (Exception ex) {
                    log.error("Telegram mesajı emal olunmadı: updateId={}", update.updateId(), ex);
                }
            }
        }
        offsetStore.saveOffset(nextOffset);
    }
}
