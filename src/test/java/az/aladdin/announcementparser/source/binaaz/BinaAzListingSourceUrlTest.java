package az.aladdin.announcementparser.source.binaaz;

import static org.junit.jupiter.api.Assertions.assertTrue;

import az.aladdin.announcementparser.config.AppProperties;
import az.aladdin.announcementparser.domain.PropertyType;
import az.aladdin.announcementparser.domain.SearchSubscription;
import org.junit.jupiter.api.Test;

class BinaAzListingSourceUrlTest {

    @Test
    void buildsItemsUrlWithLandFilters() {
        AppProperties properties = new AppProperties(
                new AppProperties.Telegram(true, "token", 1000),
                new AppProperties.Scraper(true, 180000, 1000, 40, "test-agent", null, null));
        BinaAzListingSource source = new BinaAzListingSource(null, properties);

        SearchSubscription subscription = new SearchSubscription();
        subscription.setPropertyType(PropertyType.LAND);
        subscription.setBinaCategoryId(9);
        subscription.setCityId(1);
        subscription.setCityName("Bakı");
        subscription.setLandSot(3);
        subscription.setMaxPrice(10_000L);

        String searchUrl = source.buildSearchUrl(subscription);
        assertTrue(searchUrl.contains("/baki/alqi-satqi/torpaq"));
        assertTrue(searchUrl.contains("area_from=3"));
        assertTrue(searchUrl.contains("price_to=10000"));
        assertTrue(!searchUrl.contains("/items"));
    }
}
