package az.aladdin.announcementparser.source.emlakaz;

import static org.junit.jupiter.api.Assertions.assertEquals;

import az.aladdin.announcementparser.config.AppProperties;
import az.aladdin.announcementparser.domain.ParsedListing;
import java.util.List;
import org.junit.jupiter.api.Test;

class EmlakAzListingSourceTest {

    @Test
    void parsesTicketCards() {
        AppProperties properties = new AppProperties(
                new AppProperties.Telegram(true, "token", 1000),
                new AppProperties.Scraper(true, 180000, 1000, 40, "test-agent", null, null));
        EmlakAzListingSource source = new EmlakAzListingSource(null, properties);

        String html =
                """
                <div class="ticket-list">
                  <div class="ticket">
                    <h6 class="title">
                      <a href="/1346713-satilir-3-otaqli-96-m2-yeni-tikili.html">Satılır 3 otaqlı 96 m2 yeni tikili</a>
                    </h6>
                    <p class="price">259 000 AZN</p>
                    <div class="address"><div class="align-right"><a>Asan Xidmət-1</a></div></div>
                  </div>
                </div>
                """;

        List<ParsedListing> listings = source.parse(html);
        assertEquals(1, listings.size());
        assertEquals("1346713", listings.get(0).externalId());
        assertEquals(259000L, listings.get(0).price().longValue());
        assertEquals(3, listings.get(0).roomCount());
        assertEquals(96, listings.get(0).areaSqm());
    }
}
