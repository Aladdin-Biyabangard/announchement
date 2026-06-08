package az.aladdin.announcementparser.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import az.aladdin.announcementparser.domain.AnnouncementSource;
import az.aladdin.announcementparser.domain.ParsedListing;
import az.aladdin.announcementparser.domain.SearchSubscription;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class ListingMatcherTest {

    private final ListingMatcher matcher = new ListingMatcher();

    @Test
    void matchesWhenKeywordsAndPriceFit() {
        SearchSubscription subscription = subscription("iphone", 500L, 2000L);
        ParsedListing listing = listing("Apple iPhone 13", new BigDecimal("1200"));
        assertTrue(matcher.matches(listing, subscription));
    }

    @Test
    void rejectsWhenKeywordMissing() {
        SearchSubscription subscription = subscription("samsung", 100L, 5000L);
        ParsedListing listing = listing("Apple iPhone 13", new BigDecimal("1200"));
        assertFalse(matcher.matches(listing, subscription));
    }

    @Test
    void rejectsWhenPriceTooHigh() {
        SearchSubscription subscription = subscription("iphone", 100L, 500L);
        ParsedListing listing = listing("Apple iPhone 13", new BigDecimal("1200"));
        assertFalse(matcher.matches(listing, subscription));
    }

    private SearchSubscription subscription(String keywords, Long min, Long max) {
        SearchSubscription subscription = new SearchSubscription();
        subscription.setKeywords(keywords);
        subscription.setMinPrice(min);
        subscription.setMaxPrice(max);
        return subscription;
    }

    private ParsedListing listing(String title, BigDecimal price) {
        return new ParsedListing(
                AnnouncementSource.TAP_AZ,
                "1",
                title,
                price,
                "AZN",
                "Bakı",
                "https://tap.az/elanlar/1",
                null,
                null);
    }
}
