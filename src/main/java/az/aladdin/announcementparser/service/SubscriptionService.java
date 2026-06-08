package az.aladdin.announcementparser.service;

import az.aladdin.announcementparser.domain.AnnouncementSource;
import az.aladdin.announcementparser.domain.PropertyType;
import az.aladdin.announcementparser.domain.SearchDraft;
import az.aladdin.announcementparser.domain.SearchSubscription;
import az.aladdin.announcementparser.domain.TelegramUser;
import az.aladdin.announcementparser.repository.SearchSubscriptionRepository;
import az.aladdin.announcementparser.repository.TelegramUserRepository;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SubscriptionService {

    private final TelegramUserRepository telegramUserRepository;
    private final SearchSubscriptionRepository searchSubscriptionRepository;

    public SubscriptionService(
            TelegramUserRepository telegramUserRepository,
            SearchSubscriptionRepository searchSubscriptionRepository) {
        this.telegramUserRepository = telegramUserRepository;
        this.searchSubscriptionRepository = searchSubscriptionRepository;
    }

    @Transactional
    public TelegramUser registerUser(Long chatId, String username, String firstName, String languageCode) {
        TelegramUser user = telegramUserRepository.findByChatId(chatId).orElseGet(TelegramUser::new);
        user.setChatId(chatId);
        user.setUsername(username);
        user.setFirstName(firstName);
        user.setLanguageCode(languageCode);
        return telegramUserRepository.save(user);
    }

    @Transactional
    public SearchSubscription createFromDraft(TelegramUser user, SearchDraft draft) {
        SearchSubscription subscription = new SearchSubscription();
        subscription.setUser(user);
        subscription.setPropertyType(draft.getPropertyType());
        subscription.setBinaCategoryId(draft.getPropertyType().binaCategoryId());
        subscription.setCityId(draft.getCityId());
        subscription.setCityName(draft.getCityName());
        subscription.setCity(draft.getCityName());
        subscription.setAreaSqm(draft.getAreaSqm());
        subscription.setLandSot(draft.getLandSot());
        subscription.setRoomCount(draft.getRoomCount());
        subscription.setMinPrice(draft.getMinPrice());
        subscription.setMaxPrice(draft.getMaxPrice());
        subscription.setSources(AnnouncementSource.defaultSourceAliases());
        subscription.setKeywords(null);
        subscription.setName(buildName(draft));
        subscription.setActive(true);
        return searchSubscriptionRepository.save(subscription);
    }

    public List<SearchSubscription> listForUser(TelegramUser user) {
        return searchSubscriptionRepository.findByUserOrderByCreatedAtDesc(user);
    }

    @Transactional(readOnly = true)
    public List<SearchSubscription> activeSubscriptions() {
        return searchSubscriptionRepository.findByActiveTrue();
    }

    @Transactional
    public Optional<SearchSubscription> deactivate(Long subscriptionId, TelegramUser user) {
        return searchSubscriptionRepository
                .findById(subscriptionId)
                .filter(subscription -> subscription.getUser().getId().equals(user.getId()))
                .map(subscription -> {
                    subscription.setActive(false);
                    return searchSubscriptionRepository.save(subscription);
                });
    }

    public Optional<TelegramUser> findUser(Long chatId) {
        return telegramUserRepository.findByChatId(chatId);
    }

    private String buildName(SearchDraft draft) {
        PropertyType type = draft.getPropertyType();
        String base = type == PropertyType.HOUSE ? "Ev" : "Torpaq";
        if (draft.getCityName() != null) {
            base += " — " + draft.getCityName();
        }
        if (base.length() > 120) {
            return base.substring(0, 117) + "...";
        }
        return base;
    }

    public static Set<AnnouncementSource> parseSources(String raw) {
        String[] parts = raw.split(",");
        EnumSet<AnnouncementSource> sources = EnumSet.noneOf(AnnouncementSource.class);
        for (String part : parts) {
            AnnouncementSource.fromAlias(part.trim()).ifPresent(sources::add);
        }
        if (sources.isEmpty()) {
            sources.addAll(EnumSet.allOf(AnnouncementSource.class));
        }
        return sources;
    }

    public static List<String> parseKeywords(String raw) {
        return List.of(raw.trim().toLowerCase(Locale.forLanguageTag("az")).split("\\s+")).stream()
                .filter(word -> !word.isBlank())
                .toList();
    }
}
