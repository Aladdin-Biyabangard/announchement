package az.aladdin.announcementparser.source.ev10az;

import static org.junit.jupiter.api.Assertions.assertTrue;

import az.aladdin.announcementparser.config.AppProperties;
import az.aladdin.announcementparser.domain.PropertyType;
import az.aladdin.announcementparser.domain.SearchSubscription;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class Ev10AzListingSourceUrlTest {

    @Test
    void buildsTorpaqSearchUrl() {
        AppProperties properties = new AppProperties(
                new AppProperties.Telegram(true, "token", 1000),
                new AppProperties.Scraper(true, 180000, 1000, 40, "test-agent", null, null));
        Ev10AzListingSource source = new Ev10AzListingSource(null, properties);

        SearchSubscription subscription = new SearchSubscription();
        subscription.setPropertyType(PropertyType.LAND);
        subscription.setCityId(1);
        subscription.setCityName("Bakı");
        subscription.setLandSot(3);
        subscription.setMaxPrice(10_000L);

        String url = URLDecoder.decode(source.buildSearchUrl(subscription), StandardCharsets.UTF_8);
        assertTrue(url.contains("/alqi-satqi/torpaq"));
        assertTrue(url.contains("max_price=10000"));
        assertTrue(url.contains("min_area=3"));
        assertTrue(url.contains("location=Baki-seher"));
    }
}
