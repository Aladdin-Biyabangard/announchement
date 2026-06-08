package az.aladdin.announcementparser.service;

import az.aladdin.announcementparser.domain.ParsedListing;
import az.aladdin.announcementparser.domain.SearchSubscription;
import az.aladdin.announcementparser.domain.SeenListing;
import az.aladdin.announcementparser.repository.SeenListingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ListingNotificationService {

    private final SeenListingRepository seenListingRepository;
    private final NotificationService notificationService;

    public ListingNotificationService(
            SeenListingRepository seenListingRepository, NotificationService notificationService) {
        this.seenListingRepository = seenListingRepository;
        this.notificationService = notificationService;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void notifyAndMarkSeen(SearchSubscription subscription, ParsedListing listing) {
        notificationService.sendListingMatch(subscription, listing);
        SeenListing seen = new SeenListing();
        seen.setSubscription(subscription);
        seen.setSource(listing.source().name());
        seen.setExternalId(listing.externalId());
        seenListingRepository.save(seen);
    }
}
