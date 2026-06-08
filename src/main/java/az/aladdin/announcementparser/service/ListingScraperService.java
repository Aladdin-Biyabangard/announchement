package az.aladdin.announcementparser.service;

import az.aladdin.announcementparser.config.AppProperties;
import az.aladdin.announcementparser.domain.AnnouncementSource;
import az.aladdin.announcementparser.domain.ParsedListing;
import az.aladdin.announcementparser.domain.SearchSubscription;
import az.aladdin.announcementparser.repository.SearchSubscriptionRepository;
import az.aladdin.announcementparser.repository.SeenListingRepository;
import az.aladdin.announcementparser.source.ListingSource;
import az.aladdin.announcementparser.source.SourceFetchException;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ListingScraperService {

    private static final Logger log = LoggerFactory.getLogger(ListingScraperService.class);

    private final Map<AnnouncementSource, ListingSource> sources;
    private final ListingMatcher listingMatcher;
    private final SearchSubscriptionRepository searchSubscriptionRepository;
    private final SeenListingRepository seenListingRepository;
    private final ListingNotificationService listingNotificationService;
    private final AppProperties properties;

    public ListingScraperService(
            List<ListingSource> listingSources,
            ListingMatcher listingMatcher,
            SearchSubscriptionRepository searchSubscriptionRepository,
            SeenListingRepository seenListingRepository,
            ListingNotificationService listingNotificationService,
            AppProperties properties) {
        this.sources = new EnumMap<>(AnnouncementSource.class);
        for (ListingSource source : listingSources) {
            this.sources.put(source.source(), source);
        }
        this.listingMatcher = listingMatcher;
        this.searchSubscriptionRepository = searchSubscriptionRepository;
        this.seenListingRepository = seenListingRepository;
        this.listingNotificationService = listingNotificationService;
        this.properties = properties;
    }

    @Transactional
    public void processSubscription(SearchSubscription subscription) {
        processSubscription(subscription, true);
    }

    @Transactional
    public void processSubscription(SearchSubscription subscription, boolean sendNotifications) {
        SearchSubscription active = searchSubscriptionRepository
                .findByIdWithUser(subscription.getId())
                .orElse(subscription);
        log.info(
                "Skan başladı: subscriptionId={} ad={} bildiriş={}",
                active.getId(),
                active.getName(),
                sendNotifications);
        for (AnnouncementSource sourceType : active.sourceSet()) {
            ListingSource source = sources.get(sourceType);
            if (source == null) {
                log.warn("Mənbə dəstəklənmir: {}", sourceType);
                continue;
            }
            try {
                List<ParsedListing> listings = source.fetch(active);
                int matched = 0;
                int notified = 0;
                for (ParsedListing listing : listings) {
                    try {
                        if (handleListing(active, listing, sendNotifications)) {
                            notified++;
                        } else if (listingMatcher.matches(listing, active)) {
                            matched++;
                        }
                    } catch (Exception ex) {
                        if (listingMatcher.matches(listing, active)) {
                            matched++;
                        }
                        log.error(
                                "Elan bildirişi uğursuz: subscriptionId={} source={} externalId={} chatId={}",
                                active.getId(),
                                listing.source(),
                                listing.externalId(),
                                active.getUser() != null ? active.getUser().getChatId() : null,
                                ex);
                    }
                }
                log.info(
                        "Skan bitdi: subscriptionId={} source={} elan={} uygun={} yeni={}",
                        active.getId(),
                        sourceType,
                        listings.size(),
                        matched + notified,
                        notified);
                sleepBetweenRequests();
            } catch (SourceFetchException ex) {
                if (ex.cloudflareBlock()) {
                    log.warn(
                            "Skan atlandı (Cloudflare): subscription={}, source={}, url={}",
                            active.getId(),
                            sourceType,
                            ex.url());
                } else {
                    log.error(
                            "Skan xətası: subscription={}, source={}, url={}",
                            active.getId(),
                            sourceType,
                            ex.url(),
                            ex);
                }
            } catch (Exception ex) {
                log.error(
                        "Skan xətası: subscription={}, source={}",
                        active.getId(),
                        sourceType,
                        ex);
            }
        }
    }

    /** @return true if a new match notification was sent */
    private boolean handleListing(
            SearchSubscription subscription, ParsedListing listing, boolean sendNotifications) {
        if (!listingMatcher.matches(listing, subscription)) {
            return false;
        }
        String sourceName = listing.source().name();
        if (seenListingRepository.existsBySubscription_IdAndSourceAndExternalId(
                subscription.getId(), sourceName, listing.externalId())) {
            log.debug(
                    "Elan artıq görülüb: subscriptionId={} source={} externalId={}",
                    subscription.getId(),
                    sourceName,
                    listing.externalId());
            return false;
        }
        if (!sendNotifications) {
            log.debug(
                    "Bildiriş söndürülüb (ilkin skan): subscriptionId={} source={} externalId={}",
                    subscription.getId(),
                    sourceName,
                    listing.externalId());
            return false;
        }
        listingNotificationService.notifyAndMarkSeen(subscription, listing);
        log.info(
                "Yeni elan bildirişi: subscriptionId={} source={} externalId={} chatId={}",
                subscription.getId(),
                sourceName,
                listing.externalId(),
                subscription.getUser().getChatId());
        return true;
    }

    private void sleepBetweenRequests() {
        try {
            Thread.sleep(properties.scraper().requestDelayMs());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }
}
