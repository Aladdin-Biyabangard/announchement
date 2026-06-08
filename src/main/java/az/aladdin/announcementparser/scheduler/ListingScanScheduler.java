package az.aladdin.announcementparser.scheduler;

import az.aladdin.announcementparser.domain.SearchSubscription;
import az.aladdin.announcementparser.service.ListingScraperService;
import az.aladdin.announcementparser.service.SubscriptionService;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.scraper", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ListingScanScheduler {

    private static final Logger log = LoggerFactory.getLogger(ListingScanScheduler.class);

    private final SubscriptionService subscriptionService;
    private final ListingScraperService listingScraperService;

    public ListingScanScheduler(
            SubscriptionService subscriptionService, ListingScraperService listingScraperService) {
        this.subscriptionService = subscriptionService;
        this.listingScraperService = listingScraperService;
    }

    @Scheduled(fixedDelayString = "${app.scraper.poll-interval-ms:1800000}")
    public void scanActiveSubscriptions() {
        List<SearchSubscription> subscriptions = subscriptionService.activeSubscriptions();
        log.info("Skan dövrü: aktiv axtarış={}", subscriptions.size());
        if (subscriptions.isEmpty()) {
            return;
        }
        for (SearchSubscription subscription : subscriptions) {
            listingScraperService.processSubscription(subscription);
        }
    }
}
