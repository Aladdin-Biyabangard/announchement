package az.aladdin.announcementparser.service;

import az.aladdin.announcementparser.domain.ParsedListing;
import az.aladdin.announcementparser.domain.PropertyType;
import az.aladdin.announcementparser.domain.SearchSubscription;
import az.aladdin.announcementparser.source.support.ListingTextParser;
import az.aladdin.announcementparser.source.support.PropertyKindDetector;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class ListingMatcher {

    public boolean matches(ParsedListing listing, SearchSubscription subscription) {
        if (subscription.isPropertySearch()) {
            return matchesPropertyListing(listing, subscription);
        }
        return matchesLegacyListing(listing, subscription);
    }

    private boolean matchesPropertyListing(ParsedListing listing, SearchSubscription subscription) {
        if (!matchesPropertyKind(listing, subscription)) {
            return false;
        }
        if (!matchesPrice(listing, subscription)) {
            return false;
        }
        if (!matchesCityName(listing, subscription)) {
            return false;
        }
        if (subscription.getPropertyType() == PropertyType.HOUSE) {
            return matchesHouse(listing, subscription);
        }
        if (subscription.getPropertyType() == PropertyType.LAND) {
            return matchesLand(listing, subscription);
        }
        return false;
    }

    private boolean matchesPropertyKind(ParsedListing listing, SearchSubscription subscription) {
        PropertyKindDetector.Kind kind = PropertyKindDetector.detect(listing.title());
        if (subscription.getPropertyType() == PropertyType.LAND) {
            if (PropertyKindDetector.isHouse(listing.title())) {
                return false;
            }
            return kind == PropertyKindDetector.Kind.LAND
                    || kind == PropertyKindDetector.Kind.UNKNOWN && listing.landSot() != null;
        }
        if (subscription.getPropertyType() == PropertyType.HOUSE) {
            if (PropertyKindDetector.isLand(listing.title())) {
                return false;
            }
            return kind == PropertyKindDetector.Kind.HOUSE
                    || kind == PropertyKindDetector.Kind.UNKNOWN && listing.roomCount() != null;
        }
        return false;
    }

    private boolean matchesHouse(ParsedListing listing, SearchSubscription subscription) {
        if (subscription.getAreaSqm() != null) {
            if (listing.areaSqm() == null || !listing.areaSqm().equals(subscription.getAreaSqm())) {
                return false;
            }
        }
        if (subscription.getRoomCount() != null) {
            if (listing.roomCount() == null) {
                return false;
            }
            int expected = subscription.getRoomCount();
            int actual = listing.roomCount();
            if (expected == 5) {
                return actual >= 5;
            }
            return actual == expected;
        }
        return true;
    }

    private boolean matchesLand(ParsedListing listing, SearchSubscription subscription) {
        if (subscription.getLandSot() == null) {
            return true;
        }
        Double sot = listing.landSot() != null
                ? listing.landSot().doubleValue()
                : ListingTextParser.parseSotDecimal(List.of(), listing.title());
        if (sot == null) {
            return false;
        }
        return sot >= subscription.getLandSot();
    }

    private boolean matchesLegacyListing(ParsedListing listing, SearchSubscription subscription) {
        if (!subscription.keywordList().isEmpty() && !matchesKeywords(listing, subscription)) {
            return false;
        }
        if (!matchesPrice(listing, subscription)) {
            return false;
        }
        return matchesCityName(listing, subscription);
    }

    private boolean matchesKeywords(ParsedListing listing, SearchSubscription subscription) {
        String haystack = listing.title().toLowerCase(Locale.forLanguageTag("az"));
        return subscription.keywordList().stream().allMatch(haystack::contains);
    }

    private boolean matchesPrice(ParsedListing listing, SearchSubscription subscription) {
        if (listing.price() == null) {
            return subscription.getMinPrice() == null && subscription.getMaxPrice() == null;
        }
        long price = listing.price().longValue();
        if (subscription.getMinPrice() != null && price < subscription.getMinPrice()) {
            return false;
        }
        if (subscription.getMaxPrice() != null && price > subscription.getMaxPrice()) {
            return false;
        }
        return true;
    }

    private boolean matchesCityName(ParsedListing listing, SearchSubscription subscription) {
        String city = subscription.getCityName() != null ? subscription.getCityName() : subscription.getCity();
        if (city == null || city.isBlank()) {
            return true;
        }
        if (listing.region() == null || listing.region().isBlank()) {
            return subscription.getCityId() != null;
        }
        return listing.region().toLowerCase(Locale.forLanguageTag("az"))
                .contains(city.toLowerCase(Locale.forLanguageTag("az")));
    }
}
