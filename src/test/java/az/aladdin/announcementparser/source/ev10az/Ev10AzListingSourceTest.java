package az.aladdin.announcementparser.source.ev10az;

import static org.junit.jupiter.api.Assertions.assertEquals;

import az.aladdin.announcementparser.config.AppProperties;
import az.aladdin.announcementparser.domain.ParsedListing;
import java.util.List;
import org.junit.jupiter.api.Test;

class Ev10AzListingSourceTest {

    @Test
    void parsesPostingCards() {
        AppProperties properties = new AppProperties(
                new AppProperties.Telegram(true, "token", 1000),
                new AppProperties.Scraper(true, 180000, 1000, 40, "test-agent", null, null));
        Ev10AzListingSource source = new Ev10AzListingSource(null, properties);

        String html =
                """
                <a href="/posting/255269">
                  <img alt="Satılır,   10 sot
                  torpaq ,  Binə q." src="https://cdn.ev10.az/img.webp"/>
                </a>
                7,500 AZN
                """;

        List<ParsedListing> listings = source.parse(html);
        assertEquals(1, listings.size());
        assertEquals("255269", listings.get(0).externalId());
        assertEquals(10, listings.get(0).landSot());
        assertEquals("Binə q.", listings.get(0).region());
        assertEquals(7500L, listings.get(0).price().longValue());
    }
}
