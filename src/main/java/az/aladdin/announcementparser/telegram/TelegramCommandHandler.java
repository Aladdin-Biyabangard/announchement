package az.aladdin.announcementparser.telegram;

import az.aladdin.announcementparser.domain.SearchSubscription;
import az.aladdin.announcementparser.domain.TelegramUser;
import az.aladdin.announcementparser.service.ConversationSessionService;
import az.aladdin.announcementparser.service.NotificationService;
import az.aladdin.announcementparser.service.SubscriptionService;
import az.aladdin.announcementparser.telegram.dto.TelegramMessage;
import java.util.List;
import java.util.Locale;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.telegram", name = "enabled", havingValue = "true", matchIfMissing = true)
public class TelegramCommandHandler {

    private final SubscriptionService subscriptionService;
    private final NotificationService notificationService;
    private final ConversationSessionService conversationSessionService;
    private final TelegramConversationHandler conversationHandler;

    public TelegramCommandHandler(
            SubscriptionService subscriptionService,
            NotificationService notificationService,
            ConversationSessionService conversationSessionService,
            TelegramConversationHandler conversationHandler) {
        this.subscriptionService = subscriptionService;
        this.notificationService = notificationService;
        this.conversationSessionService = conversationSessionService;
        this.conversationHandler = conversationHandler;
    }

    public void handle(TelegramMessage message) {
        if (message.text() == null || message.text().isBlank()) {
            return;
        }
        long chatId = message.chat().id();
        TelegramUser user = subscriptionService.registerUser(
                chatId,
                message.chat().username(),
                message.chat().firstName(),
                message.from() != null ? message.from().languageCode() : null);

        String text = message.text().trim();
        if (isClearCommand(text)) {
            conversationHandler.clearFlow(chatId);
            return;
        }

        if (text.startsWith("/")) {
            handleCommand(chatId, user, text);
            return;
        }

        if (conversationSessionService.isInFlow(chatId)) {
            conversationHandler.handleStep(chatId, text);
            return;
        }

        notificationService.sendText(chatId, "Başlamaq üçün /start yazın. Kömək: /help");
    }

    private void handleCommand(long chatId, TelegramUser user, String text) {
        String command = extractCommand(text).toLowerCase(Locale.ROOT);
        switch (command) {
            case "/start", "/basla", "/başla" -> conversationHandler.startFlow(chatId, user);
            case "/help", "/komek", "/kömək" -> notificationService.sendText(chatId, helpText());
            case "/list", "/siyahı", "/siyahi" -> handleList(chatId, user);
            case "/sil", "/delete" -> handleDelete(chatId, user, text);
            default -> notificationService.sendText(chatId, "Naməlum əmr. /help yazın.");
        }
    }

    private void handleList(long chatId, TelegramUser user) {
        List<SearchSubscription> subscriptions = subscriptionService.listForUser(user);
        if (subscriptions.isEmpty()) {
            notificationService.sendText(chatId, "Aktiv axtarışınız yoxdur. /start ilə yeni axtarış yaradın.");
            return;
        }
        StringBuilder builder = new StringBuilder("📋 Axtarışlarınız:\n\n");
        for (SearchSubscription subscription : subscriptions) {
            builder.append("#")
                    .append(subscription.getId())
                    .append(subscription.isActive() ? " ✅ " : " ⏸ ")
                    .append(subscription.getName())
                    .append("\n");
        }
        builder.append("\nDayandırmaq: /sil ID\nYeni axtarış: /start");
        notificationService.sendText(chatId, builder.toString());
    }

    private void handleDelete(long chatId, TelegramUser user, String text) {
        String[] parts = text.split("\\s+");
        if (parts.length < 2) {
            notificationService.sendText(chatId, "İstifadə: /sil ID (məs: /sil 1)");
            return;
        }
        try {
            long id = Long.parseLong(parts[1]);
            subscriptionService
                    .deactivate(id, user)
                    .ifPresentOrElse(
                            sub -> notificationService.sendText(chatId, "Axtarış #" + id + " dayandırıldı."),
                            () -> notificationService.sendText(chatId, "Axtarış tapılmadı."));
        } catch (NumberFormatException ex) {
            notificationService.sendText(chatId, "ID rəqəm olmalıdır.");
        }
    }

    private boolean isClearCommand(String text) {
        String normalized = text.trim().toLowerCase(Locale.forLanguageTag("az"));
        return normalized.equals("clear")
                || normalized.equals("/clear")
                || normalized.equals("təmizlə")
                || normalized.equals("temizle");
    }

    private String extractCommand(String text) {
        int space = text.indexOf(' ');
        return space < 0 ? text : text.substring(0, space);
    }

    private String helpText() {
        return """
                🏠 Əmlak axtarış botu

                Mənbələr: bina.az, tap.az, ev10.az, yeniemlak.az, emlak.az

                /start — seçim axınına başla
                /clear və ya clear — seçimləri sıfırla
                /list — aktiv axtarışlar
                /sil ID — axtarışı dayandır (məs: /sil 1)

                Axın:
                1) Ev (1) və ya Torpaq (2)
                2) Sahə (ev: m², torpaq: sot)
                3) Ev üçün otaq (0/- ilə keç)
                4) Şəhər (nömrə və ya ad)
                5) Qiymət (1 min-max, 2 max, 3 min)
                """;
    }
}
