package az.aladdin.announcementparser.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import az.aladdin.announcementparser.domain.AnnouncementSource;
import az.aladdin.announcementparser.domain.ParsedListing;
import az.aladdin.announcementparser.domain.PropertyType;
import az.aladdin.announcementparser.domain.SearchSubscription;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class ListingMatcherPropertyTest {

    private final ListingMatcher matcher = new ListingMatcher();

    @Test
    void landSearchRejectsSmallerSot() {
        SearchSubscription subscription = landSubscription(3, 10_000L);
        ParsedListing small = listing("Torpaq - 1 sot", 5000, 1);
        ParsedListing ok = listing("Torpaq - 5 sot", 8000, 5);
        assertFalse(matcher.matches(small, subscription));
        assertTrue(matcher.matches(ok, subscription));
    }

    @Test
    void landSearchRejectsApartment() {
        SearchSubscription subscription = landSubscription(3, null);
        ParsedListing apartment = listing("3 otaqlı mənzil 90 m²", 100_000, null);
        assertFalse(matcher.matches(apartment, subscription));
    }

    @Test
    void houseSearchRejectsLand() {
        SearchSubscription subscription = new SearchSubscription();
        subscription.setPropertyType(PropertyType.HOUSE);
        subscription.setRoomCount(3);
        subscription.setCityName("Bakı");
        ParsedListing land = listing("Torpaq 10 sot", 5000, 10);
        assertFalse(matcher.matches(land, subscription));
    }

    private SearchSubscription landSubscription(int minSot, Long maxPrice) {
        SearchSubscription subscription = new SearchSubscription();
        subscription.setPropertyType(PropertyType.LAND);
        subscription.setLandSot(minSot);
        subscription.setCityName("Bakı");
        subscription.setMaxPrice(maxPrice);
        return subscription;
    }

    private ParsedListing listing(String title, long price, Integer landSot) {
        return new ParsedListing(
                AnnouncementSource.BINA_AZ,
                "1",
                title,
                BigDecimal.valueOf(price),
                "AZN",
                "Bakı",
                "https://bina.az/items/1",
                null,
                null,
                null,
                landSot,
                null);
    }
}
