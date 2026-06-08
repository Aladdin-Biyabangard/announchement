package az.aladdin.announcementparser.source.yeniemlakaz;

import static org.junit.jupiter.api.Assertions.assertEquals;

import az.aladdin.announcementparser.config.AppProperties;
import az.aladdin.announcementparser.domain.PropertyType;
import az.aladdin.announcementparser.domain.SearchSubscription;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class YeniemlakAzListingSourceUrlTest {

    @Test
    void buildsTorpaqSearchUrlMatchingYeniemlakFormat() throws Exception {
        AppProperties properties = new AppProperties(
                new AppProperties.Telegram(true, "token", 1000),
                new AppProperties.Scraper(true, 180000, 1000, 40, "test-agent", null, null));
        YeniemlakAzListingSource source = new YeniemlakAzListingSource(null, properties);

        SearchSubscription subscription = new SearchSubscription();
        subscription.setPropertyType(PropertyType.LAND);
        subscription.setCityId(1);
        subscription.setLandSot(3);
        subscription.setMaxPrice(10_000L);

        String url = source.buildSearchUrl(subscription);
        String decoded = URLDecoder.decode(url, StandardCharsets.UTF_8);

        assertEquals(
                "elan_nov=1&emlak=3&menzil_nov=&qiymet=&qiymet2=10000&mertebe=&mertebe2=&otaq=&otaq2=&sahe_m=&sahe_m2=&sahe_s=3&sahe_s2=&seher[]=7",
                decoded.substring(decoded.indexOf('?') + 1));
    }
}
