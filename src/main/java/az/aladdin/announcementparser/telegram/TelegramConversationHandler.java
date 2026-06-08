package az.aladdin.announcementparser.telegram;

import az.aladdin.announcementparser.domain.AzerbaijanCity;
import az.aladdin.announcementparser.domain.ConversationState;
import az.aladdin.announcementparser.domain.PropertyType;
import az.aladdin.announcementparser.domain.SearchDraft;
import az.aladdin.announcementparser.domain.SearchSubscription;
import az.aladdin.announcementparser.domain.TelegramUser;
import az.aladdin.announcementparser.domain.UserConversationSession;
import az.aladdin.announcementparser.service.ConversationSessionService;
import az.aladdin.announcementparser.service.ListingScraperService;
import az.aladdin.announcementparser.service.NotificationService;
import az.aladdin.announcementparser.service.SubscriptionService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.telegram", name = "enabled", havingValue = "true", matchIfMissing = true)
public class TelegramConversationHandler {

    private final ConversationSessionService conversationSessionService;
    private final SubscriptionService subscriptionService;
    private final NotificationService notificationService;
    private final ListingScraperService listingScraperService;

    public TelegramConversationHandler(
            ConversationSessionService conversationSessionService,
            SubscriptionService subscriptionService,
            NotificationService notificationService,
            ListingScraperService listingScraperService) {
        this.conversationSessionService = conversationSessionService;
        this.subscriptionService = subscriptionService;
        this.notificationService = notificationService;
        this.listingScraperService = listingScraperService;
    }

    public void startFlow(long chatId, TelegramUser user) {
        conversationSessionService.startFlow(user, chatId);
        notificationService.sendText(chatId, promptPropertyType());
    }

    public void clearFlow(long chatId) {
        conversationSessionService.clear(chatId);
        notificationService.sendText(chatId, "Seçimlər sıfırlandı. Yenidən başlamaq üçün /start yazın.");
    }

    public void handleStep(long chatId, String text) {
        UserConversationSession session = conversationSessionService
                .findByChatId(chatId)
                .orElse(null);
        if (session == null || session.getState() == ConversationState.IDLE) {
            notificationService.sendText(chatId, "Aktiv seçim axını yoxdur. Başlamaq üçün /start yazın.");
            return;
        }
        SearchDraft draft = conversationSessionService.readDraft(session);
        switch (session.getState()) {
            case CHOOSE_PROPERTY_TYPE -> handlePropertyType(chatId, text, draft);
            case HOUSE_AREA_SQM -> handleHouseArea(chatId, text, draft);
            case HOUSE_ROOMS -> handleHouseRooms(chatId, text, draft);
            case LAND_AREA_SOT -> handleLandSot(chatId, text, draft);
            case CHOOSE_CITY -> handleCity(chatId, text, draft);
            case CHOOSE_PRICE -> handlePrice(chatId, text, draft);
            default -> notificationService.sendText(chatId, "Naməlum addım. /clear ilə sıfırlayın.");
        }
    }

    private void handlePropertyType(long chatId, String text, SearchDraft draft) {
        Integer choice = parsePositiveInt(text, 1, 2);
        PropertyType type = null;
        if (choice != null) {
            type = PropertyType.fromUserChoice(choice).orElse(null);
        }
        if (type == null) {
            type = PropertyType.fromName(text).orElse(null);
        }
        if (type == null) {
            notificationService.sendText(chatId, "Yalnız 1 (ev) və ya 2 (torpaq) yazın.");
            return;
        }
        draft.setPropertyType(type);
        if (type == PropertyType.HOUSE) {
            conversationSessionService.update(chatId, ConversationState.HOUSE_AREA_SQM, draft);
            notificationService.sendText(chatId, "Ev üçün sahə (kv metr) yazın. Yalnız rəqəm.");
        } else {
            conversationSessionService.update(chatId, ConversationState.LAND_AREA_SOT, draft);
            notificationService.sendText(chatId, "Torpaq üçün sahə (sot) yazın. Yalnız rəqəm.");
        }
    }

    private void handleHouseArea(long chatId, String text, SearchDraft draft) {
        Integer area = parsePositiveInt(text, 1, 100_000);
        if (area == null) {
            notificationService.sendText(chatId, "Düzgün kv metr dəyəri daxil edin (məs: 120).");
            return;
        }
        draft.setAreaSqm(area);
        conversationSessionService.update(chatId, ConversationState.HOUSE_ROOMS, draft);
        notificationService.sendText(
                chatId,
                """
                Otaq sayı (istəyə bağlı):
                1, 2, 3, 4 və ya 5 (5+ otaq)
                Keçmək üçün: 0 və ya -
                """);
    }

    private void handleHouseRooms(long chatId, String text, SearchDraft draft) {
        String normalized = text.trim().toLowerCase();
        if (normalized.equals("0") || normalized.equals("-") || normalized.equals("kec")) {
            draft.setRoomCount(null);
        } else {
            Integer rooms = parsePositiveInt(text, 1, 5);
            if (rooms == null) {
                notificationService.sendText(chatId, "1–5 arası rəqəm, və ya keçmək üçün 0 / - yazın.");
                return;
            }
            draft.setRoomCount(rooms);
        }
        askCity(chatId, draft);
    }

    private void handleLandSot(long chatId, String text, SearchDraft draft) {
        Integer sot = parsePositiveInt(text, 1, 1_000_000);
        if (sot == null) {
            notificationService.sendText(chatId, "Düzgün sot dəyəri daxil edin (məs: 10).");
            return;
        }
        draft.setLandSot(sot);
        askCity(chatId, draft);
    }

    private void askCity(long chatId, SearchDraft draft) {
        conversationSessionService.update(chatId, ConversationState.CHOOSE_CITY, draft);
        notificationService.sendText(
                chatId,
                """
                Şəhər / rayon seçin (nömrə və ya ad):

                %s
                """
                        .formatted(AzerbaijanCity.formatCityList()));
    }

    private void handleCity(long chatId, String text, SearchDraft draft) {
        AzerbaijanCity city = AzerbaijanCity.findByInput(text).orElse(null);
        if (city == null) {
            notificationService.sendText(chatId, "Şəhər tapılmadı. Siyahıdan nömrə və ya ad yazın.");
            return;
        }
        draft.setCityId(city.binaCityId());
        draft.setCityName(city.name());
        conversationSessionService.update(chatId, ConversationState.CHOOSE_PRICE, draft);
        notificationService.sendText(chatId, promptPrice());
    }

    private void handlePrice(long chatId, String text, SearchDraft draft) {
        PriceInput price = PriceInput.parse(text);
        if (!price.valid()) {
            notificationService.sendText(chatId, price.errorMessage());
            return;
        }
        draft.setMinPrice(price.min());
        draft.setMaxPrice(price.max());
        finishAndSubscribe(chatId, draft);
    }

    private void finishAndSubscribe(long chatId, SearchDraft draft) {
        TelegramUser user = subscriptionService
                .findUser(chatId)
                .orElseThrow(() -> new IllegalStateException("İstifadəçi tapılmadı"));
        SearchSubscription subscription = subscriptionService.createFromDraft(user, draft);
        try {
            listingScraperService.processSubscription(subscription, false);
        } catch (Exception ignored) {
            // ilkin skan uğursuz olsa belə abunəlik aktiv qalır
        }
        conversationSessionService.clear(chatId);
        notificationService.sendText(chatId, formatConfirmation(subscription));
    }

    private String promptPropertyType() {
        return """
                Əmlak növünü seçin:
                1 — Ev (həyət evi / bağ evi)
                2 — Torpaq

                Cavab olaraq 1 və ya 2 yazın.
                Sıfırlamaq: /clear
                """;
    }

    private String promptPrice() {
        return """
                Qiymət (AZN, yalnız rəqəm):

                1) Min və max:  1 50000 150000
                2) Yalnız max:  2 150000
                3) Yalnız min:  3 50000

                Birinci rəqəm həmişə seçim nömrəsidir (1, 2 və ya 3).
                """;
    }

    private String formatConfirmation(SearchSubscription subscription) {
        StringBuilder sb = new StringBuilder("✅ Axtarış aktivdir (#").append(subscription.getId()).append(")\n\n");
        sb.append("Növ: ").append(subscription.getPropertyType()).append("\n");
        if (subscription.getAreaSqm() != null) {
            sb.append("Sahə: ").append(subscription.getAreaSqm()).append(" m²\n");
        }
        if (subscription.getLandSot() != null) {
            sb.append("Sahə: ").append(subscription.getLandSot()).append(" sot\n");
        }
        if (subscription.getRoomCount() != null) {
            sb.append("Otaq: ").append(subscription.getRoomCount()).append("\n");
        }
        sb.append("Şəhər: ").append(subscription.getCityName()).append("\n");
        sb.append("Qiymət: ").append(formatPriceRange(subscription)).append("\n");
        sb.append("Mənbələr: ").append(subscription.getSources()).append("\n\n");
        sb.append("Yeni uyğun elanlar avtomatik göndəriləcək.\n");
        sb.append("Sıfırlamaq: /clear | Siyahı: /list");
        return sb.toString();
    }

    private String formatPriceRange(SearchSubscription subscription) {
        if (subscription.getMinPrice() == null && subscription.getMaxPrice() == null) {
            return "məhdudiyyət yoxdur";
        }
        if (subscription.getMinPrice() != null && subscription.getMaxPrice() != null) {
            return subscription.getMinPrice() + " – " + subscription.getMaxPrice() + " AZN";
        }
        if (subscription.getMinPrice() != null) {
            return subscription.getMinPrice() + " AZN-dan";
        }
        return subscription.getMaxPrice() + " AZN-a qədər";
    }

    private Integer parsePositiveInt(String text, int min, int max) {
        if (text == null || !text.trim().matches("\\d+")) {
            return null;
        }
        int value = Integer.parseInt(text.trim());
        if (value < min || value > max) {
            return null;
        }
        return value;
    }

    private record PriceInput(Long min, Long max, String errorMessage) {
        boolean valid() {
            return errorMessage == null;
        }

        static PriceInput parse(String text) {
            String[] parts = text.trim().split("\\s+");
            if (parts.length < 2) {
                return invalid("Qiymət formatı səhvdir. Nümunə: 1 50000 150000");
            }
            int mode;
            try {
                mode = Integer.parseInt(parts[0]);
            } catch (NumberFormatException ex) {
                return invalid("İlk simvol seçim nömrəsi olmalıdır (1, 2 və ya 3).");
            }
            return switch (mode) {
                case 1 -> parseRange(parts);
                case 2 -> parseSingle(parts, true);
                case 3 -> parseSingle(parts, false);
                default -> invalid("Seçim 1, 2 və ya 3 olmalıdır.");
            };
        }

        private static PriceInput parseRange(String[] parts) {
            if (parts.length != 3) {
                return invalid("Min-max üçün: 1 min max (məs: 1 50000 150000)");
            }
            Long min = parseAmount(parts[1]);
            Long max = parseAmount(parts[2]);
            if (min == null || max == null) {
                return invalid("Qiymət yalnız rəqəm olmalıdır.");
            }
            if (min > max) {
                return invalid("Minimum maksimumdan böyük ola bilməz.");
            }
            return new PriceInput(min, max, null);
        }

        private static PriceInput parseSingle(String[] parts, boolean maxOnly) {
            if (parts.length != 2) {
                return invalid(maxOnly ? "Max üçün: 2 qiymət (məs: 2 150000)" : "Min üçün: 3 qiymət (məs: 3 50000)");
            }
            Long amount = parseAmount(parts[1]);
            if (amount == null) {
                return invalid("Qiymət yalnız rəqəm olmalıdır.");
            }
            return maxOnly ? new PriceInput(null, amount, null) : new PriceInput(amount, null, null);
        }

        private static Long parseAmount(String raw) {
            if (!raw.matches("\\d+")) {
                return null;
            }
            return Long.parseLong(raw);
        }

        private static PriceInput invalid(String message) {
            return new PriceInput(null, null, message);
        }
    }
}
