package az.aladdin.announcementparser.source.binaaz;

import static org.junit.jupiter.api.Assertions.assertEquals;

import az.aladdin.announcementparser.config.AppProperties;
import az.aladdin.announcementparser.domain.ParsedListing;
import java.util.List;
import org.junit.jupiter.api.Test;

class BinaAzListingSourceTest {

    @Test
    void parsesListingCards() {
        AppProperties properties = new AppProperties(
                new AppProperties.Telegram(true, "token", 1000),
                new AppProperties.Scraper(true, 180000, 1000, 40, "test-agent", null, null));
        BinaAzListingSource source = new BinaAzListingSource(null, properties);

        String html =
                """
                <div id="js-items-search">
                  <div class="items-i" data-item-id="99">
                    <a class="item_link" href="/items/99"></a>
                    <div class="preview"><img alt="3 otaqlı mənzil" data-src="https://bina.az/img.jpg"/></div>
                    <div class="card_params">
                      <span class="price-val">1 200</span>
                      <ul class="name"><li>3 otaqlı</li><li>110 m²</li></ul>
                      <div class="city_when">Bakı, bu gün</div>
                    </div>
                  </div>
                </div>
                """;

        List<ParsedListing> listings = source.parse(html);
        assertEquals(1, listings.size());
        assertEquals("99", listings.get(0).externalId());
        assertEquals("3 otaqlı mənzil", listings.get(0).title());
        assertEquals(110, listings.get(0).areaSqm());
        assertEquals(3, listings.get(0).roomCount());
    }
}
