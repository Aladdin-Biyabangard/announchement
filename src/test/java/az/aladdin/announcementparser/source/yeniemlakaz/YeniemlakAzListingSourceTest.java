package az.aladdin.announcementparser.source.yeniemlakaz;

import static org.junit.jupiter.api.Assertions.assertEquals;

import az.aladdin.announcementparser.config.AppProperties;
import az.aladdin.announcementparser.domain.ParsedListing;
import java.util.List;
import org.junit.jupiter.api.Test;

class YeniemlakAzListingSourceTest {

    @Test
    void parsesListingTable() {
        AppProperties properties = new AppProperties(
                new AppProperties.Telegram(true, "token", 1000),
                new AppProperties.Scraper(true, 180000, 1000, 40, "test-agent", null, null));
        YeniemlakAzListingSource source = new YeniemlakAzListingSource(null, properties);

        String html =
                """
                <table class="list">
                  <tr><td class="title"><price>135000</price><titem>Elan: <g><b>990693</b></g></titem></td></tr>
                  <tr><td><a class="detail" href="/elan/satilir-3-otaqli-menzil-masazir-990693">Ətraflı</a></td></tr>
                  <tr><td class="text">
                    <emlak>Bina evi menzil</emlak> / Yeni tikili
                    <div class="params"><b>3</b> otaq</div>
                    <div class="params"><b>93</b> m2</div>
                    <div class="params"><b>Abşeron</b></div><div class="params"><b>Masazır</b></div>
                  </td></tr>
                </table>
                """;

        List<ParsedListing> listings = source.parse(html);
        assertEquals(1, listings.size());
        assertEquals("990693", listings.get(0).externalId());
        assertEquals(135000L, listings.get(0).price().longValue());
        assertEquals(3, listings.get(0).roomCount());
        assertEquals(93, listings.get(0).areaSqm());
    }
}
