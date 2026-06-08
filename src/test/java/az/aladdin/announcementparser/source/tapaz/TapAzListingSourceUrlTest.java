package az.aladdin.announcementparser.source.tapaz;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import az.aladdin.announcementparser.config.AppProperties;
import az.aladdin.announcementparser.domain.PropertyType;
import az.aladdin.announcementparser.domain.SearchSubscription;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class TapAzListingSourceUrlTest {

    @Test
    void buildsTorpaqSearchUrlMatchingTapAzFormat() throws Exception {
        AppProperties properties = new AppProperties(
                new AppProperties.Telegram(true, "token", 1000),
                new AppProperties.Scraper(true, 180000, 1000, 40, "test-agent", null, null));
        TapAzListingSource source = new TapAzListingSource(null, null, properties);

        SearchSubscription subscription = new SearchSubscription();
        subscription.setPropertyType(PropertyType.LAND);
        subscription.setCityId(1);
        subscription.setLandSot(3);
        subscription.setMaxPrice(10_000L);

        String url = source.buildSearchUrl(subscription);
        String decoded = URLDecoder.decode(url, StandardCharsets.UTF_8);

        assertTrue(decoded.startsWith("https://tap.az/elanlar/dasinmaz-emlak/torpaq-sahesi?"));
        assertEquals(
                "q[price][]=&q[price][]=10000&keywords_source=typewritten&q[region_id]=420&p[741][]=3&p[741][]=",
                decoded.substring(decoded.indexOf('?') + 1));
    }
}
