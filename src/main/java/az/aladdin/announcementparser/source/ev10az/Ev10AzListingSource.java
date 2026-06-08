package az.aladdin.announcementparser.source.ev10az;

import az.aladdin.announcementparser.config.AppProperties;
import az.aladdin.announcementparser.domain.AnnouncementSource;
import az.aladdin.announcementparser.domain.ParsedListing;
import az.aladdin.announcementparser.domain.PropertyType;
import az.aladdin.announcementparser.domain.SearchSubscription;
import az.aladdin.announcementparser.source.HttpFetchSupport;
import az.aladdin.announcementparser.source.ListingSource;
import az.aladdin.announcementparser.source.support.CitySearchSlugs;
import az.aladdin.announcementparser.source.support.ListingTextParser;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

@Component
public class Ev10AzListingSource implements ListingSource {

    private final HttpFetchSupport httpFetchSupport;
    private final AppProperties properties;

    public Ev10AzListingSource(HttpFetchSupport httpFetchSupport, AppProperties properties) {
        this.httpFetchSupport = httpFetchSupport;
        this.properties = properties;
    }

    @Override
    public AnnouncementSource source() {
        return AnnouncementSource.EV10_AZ;
    }

    @Override
    public List<ParsedListing> fetch(SearchSubscription subscription) {
        String url = buildSearchUrl(subscription);
        String html = httpFetchSupport.fetchHtml(url);
        return parse(html).stream()
                .limit(properties.scraper().maxResultsPerSource())
                .toList();
    }

    List<ParsedListing> parse(String html) {
        Document document = Jsoup.parse(html);
        Elements links = document.select("a[href^=/posting/]");
        Map<String, ParsedListing> byId = new LinkedHashMap<>();
        for (Element link : links) {
            String href = link.attr("href");
            String externalId = href.replace("/posting/", "").trim();
            if (externalId.isBlank() || byId.containsKey(externalId)) {
                continue;
            }
            Element image = link.selectFirst("img[alt]");
            String title = image != null
                    ? ListingTextParser.normalizeWhitespace(image.attr("alt"))
                    : "Elan #" + externalId;
            String region = extractRegion(title);
            String imageUrl = image != null ? ListingTextParser.firstNonBlank(image.attr("src"), image.attr("data-src")) : null;
            String itemUrl = AnnouncementSource.EV10_AZ.baseUrl() + href;
            List<String> params = List.of(title);
            Integer roomCount = ListingTextParser.parseRooms(params, title);
            Integer areaSqm = ListingTextParser.parseSqm(params, title);
            Integer landSot = ListingTextParser.parseSot(params, title);
            BigDecimal price = ListingTextParser.parsePriceNearPosting(html, externalId);
            byId.put(
                    externalId,
                    new ParsedListing(
                            AnnouncementSource.EV10_AZ,
                            externalId,
                            title,
                            price,
                            "AZN",
                            region,
                            itemUrl,
                            imageUrl,
                            null,
                            areaSqm,
                            landSot,
                            roomCount));
        }
        return new ArrayList<>(byId.values());
    }

    String buildSearchUrl(SearchSubscription subscription) {
        String category = "menzil";
        if (subscription.isPropertySearch() && subscription.getPropertyType() == PropertyType.LAND) {
            category = "torpaq";
        }
        UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(
                        AnnouncementSource.EV10_AZ.baseUrl() + "/alqi-satqi/" + category)
                .queryParam("page_number", 1)
                .queryParam("media_type", "image")
                .queryParam("sort_by", "date_desc");

        if (subscription.getCityId() != null || subscription.getCityName() != null) {
            builder.queryParam(
                    "location",
                    CitySearchSlugs.ev10Location(subscription.getCityId(), subscription.getCityName()));
        }
        if (subscription.getMinPrice() != null) {
            builder.queryParam("min_price", subscription.getMinPrice());
        }
        if (subscription.getMaxPrice() != null) {
            builder.queryParam("max_price", subscription.getMaxPrice());
        }
        if (subscription.isPropertySearch()) {
            if (subscription.getPropertyType() == PropertyType.LAND && subscription.getLandSot() != null) {
                builder.queryParam("min_area", subscription.getLandSot());
            }
            if (subscription.getPropertyType() == PropertyType.HOUSE) {
                if (subscription.getAreaSqm() != null) {
                    builder.queryParam("min_area", subscription.getAreaSqm());
                }
                if (subscription.getRoomCount() != null) {
                    builder.queryParam("rooms", subscription.getRoomCount());
                }
            }
        }
        return builder.encode(StandardCharsets.UTF_8).build().toUriString();
    }

    private String extractRegion(String title) {
        int comma = title.lastIndexOf(',');
        if (comma < 0 || comma >= title.length() - 1) {
            return null;
        }
        return title.substring(comma + 1).trim();
    }
}
