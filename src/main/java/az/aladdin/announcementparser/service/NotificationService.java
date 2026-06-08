package az.aladdin.announcementparser.service;

import az.aladdin.announcementparser.domain.ParsedListing;
import az.aladdin.announcementparser.domain.SearchSubscription;
import az.aladdin.announcementparser.telegram.TelegramClient;
import az.aladdin.announcementparser.telegram.TelegramHtml;
import java.math.BigDecimal;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final Optional<TelegramClient> telegramClient;

    public NotificationService(@Autowired(required = false) TelegramClient telegramClient) {
        this.telegramClient = Optional.ofNullable(telegramClient);
    }

    public void sendListingMatch(SearchSubscription subscription, ParsedListing listing) {
        Long chatId = subscription.getUser().getChatId();
        sendHtml(chatId, formatListingMessage(listing));
    }

    public void sendText(Long chatId, String text) {
        sendHtml(chatId, TelegramHtml.escape(text));
    }

    public void sendHtml(Long chatId, String html) {
        telegramClient.ifPresentOrElse(
                client -> client.sendMessage(chatId, html),
                () -> log.warn("Telegram aktiv deyil, mesaj göndərilmədi: chatId={}", chatId));
    }

    private String formatListingMessage(ParsedListing listing) {
        StringBuilder message = new StringBuilder();
        message.append("🆕 <b>Yeni elan</b> (").append(listing.source().label()).append(")\n\n");
        message.append("<b>").append(TelegramHtml.escape(listing.title())).append("</b>\n");
        if (listing.price() != null) {
            message.append("💰 ").append(formatPrice(listing.price()));
            if (listing.currency() != null) {
                message.append(" ").append(listing.currency());
            }
            message.append("\n");
        }
        if (listing.region() != null && !listing.region().isBlank()) {
            message.append("📍 ").append(TelegramHtml.escape(listing.region())).append("\n");
        }
        message.append("\n🔗 <a href=\"")
                .append(TelegramHtml.escapeHref(listing.url()))
                .append("\">Elana bax</a>");
        return message.toString();
    }

    private String formatPrice(BigDecimal price) {
        if (price.scale() <= 0 || price.stripTrailingZeros().scale() <= 0) {
            return price.toBigInteger().toString();
        }
        return price.stripTrailingZeros().toPlainString();
    }

}
