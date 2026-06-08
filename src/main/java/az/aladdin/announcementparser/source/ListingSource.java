package az.aladdin.announcementparser.source;

import az.aladdin.announcementparser.domain.AnnouncementSource;
import az.aladdin.announcementparser.domain.ParsedListing;
import az.aladdin.announcementparser.domain.SearchSubscription;
import java.util.List;

public interface ListingSource {

    AnnouncementSource source();

    List<ParsedListing> fetch(SearchSubscription subscription);
}
