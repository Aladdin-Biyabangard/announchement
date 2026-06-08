package az.aladdin.announcementparser.repository;

import az.aladdin.announcementparser.domain.SearchSubscription;
import az.aladdin.announcementparser.domain.SeenListing;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SeenListingRepository extends JpaRepository<SeenListing, Long> {

    boolean existsBySubscription_IdAndSourceAndExternalId(
            Long subscriptionId, String source, String externalId);
}
