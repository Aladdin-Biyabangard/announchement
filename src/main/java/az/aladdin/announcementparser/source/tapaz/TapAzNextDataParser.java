package az.aladdin.announcementparser.source.tapaz;

import az.aladdin.announcementparser.domain.AnnouncementSource;
import az.aladdin.announcementparser.domain.ParsedListing;
import az.aladdin.announcementparser.source.support.ListingTextParser;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;

@Component
public class TapAzNextDataParser {

    private final ObjectMapper objectMapper = new ObjectMapper();

    public List<ParsedListing> parse(String html) {
        Document document = Jsoup.parse(html);
        Element nextData = document.getElementById("__NEXT_DATA__");
        if (nextData == null) {
            throw new IllegalStateException("tap.az: __NEXT_DATA__ tapılmadı");
        }
        try {
            JsonNode root = objectMapper.readTree(nextData.data());
            JsonNode apolloState = root.path("props").path("pageProps").path("apolloState");
            if (!apolloState.isObject()) {
                return List.of();
            }
            List<ParsedListing> listings = new ArrayList<>();
            for (var property : apolloState.properties()) {
                if (!property.getKey().startsWith("Ad:")) {
                    continue;
                }
                JsonNode ad = property.getValue();
                if (!"Ad".equals(ad.path("__typename").asText())) {
                    continue;
                }
                listings.add(toListing(ad));
            }
            return listings;
        } catch (Exception ex) {
            throw new IllegalStateException("tap.az JSON parse xətası", ex);
        }
    }

    private ParsedListing toListing(JsonNode ad) {
        String externalId = ad.path("legacyResourceId").asText();
        String path = ad.path("path").asText();
        String url = AnnouncementSource.TAP_AZ.baseUrl() + path;
        BigDecimal price = ad.path("price").isNumber()
                ? ad.path("price").decimalValue()
                : null;
        String imageUrl = null;
        JsonNode photo = ad.path("photo");
        if (photo.isObject()) {
            imageUrl = photo.path("url").asText(null);
        }
        Instant publishedAt = null;
        String updatedAt = ad.path("updatedAt").asText(null);
        if (updatedAt != null && !updatedAt.isBlank()) {
            publishedAt = Instant.parse(updatedAt);
        }
        String title = ad.path("title").asText();
        return new ParsedListing(
                AnnouncementSource.TAP_AZ,
                externalId,
                title,
                price,
                "AZN",
                ad.path("region").asText(null),
                url,
                imageUrl,
                publishedAt,
                ListingTextParser.parseSqm(List.of(), title),
                ListingTextParser.parseSot(List.of(), title),
                ListingTextParser.parseRooms(List.of(), title));
    }
}
