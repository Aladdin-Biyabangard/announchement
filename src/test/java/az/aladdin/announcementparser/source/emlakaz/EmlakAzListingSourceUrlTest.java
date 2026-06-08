package az.aladdin.announcementparser.source.emlakaz;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import az.aladdin.announcementparser.config.AppProperties;
import az.aladdin.announcementparser.domain.PropertyType;
import az.aladdin.announcementparser.domain.SearchSubscription;
import org.junit.jupiter.api.Test;

class EmlakAzListingSourceUrlTest {

    @Test
    void buildsValidSearchUrl() {
        AppProperties properties = new AppProperties(
                new AppProperties.Telegram(true, "token", 1000),
                new AppProperties.Scraper(true, 180000, 1000, 40, "test-agent", null, null));
        EmlakAzListingSource source = new EmlakAzListingSource(null, properties);

        SearchSubscription subscription = new SearchSubscription();
        subscription.setPropertyType(PropertyType.LAND);
        subscription.setCityId(1);
        subscription.setLandSot(3);
        subscription.setMaxPrice(10_000L);

        String url = source.buildSearchUrl(subscription);
        assertTrue(url.contains("/elanlar/"));
        assertTrue(url.contains("ann_type=3"));
        assertTrue(url.contains("property_type=7"));
        assertTrue(url.contains("city=3"));
        assertTrue(url.contains("space_min=3"));
        assertTrue(url.contains("price_max=10000"));
        assertFalse(url.contains("ann_type=1"));
    }
}
