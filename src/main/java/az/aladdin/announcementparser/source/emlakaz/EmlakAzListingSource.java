package az.aladdin.announcementparser.source.emlakaz;

import az.aladdin.announcementparser.config.AppProperties;
import az.aladdin.announcementparser.domain.AnnouncementSource;
import az.aladdin.announcementparser.domain.ParsedListing;
import az.aladdin.announcementparser.domain.PropertyType;
import az.aladdin.announcementparser.domain.SearchSubscription;
import az.aladdin.announcementparser.source.HttpFetchSupport;
import az.aladdin.announcementparser.source.ListingSource;
import az.aladdin.announcementparser.source.support.ListingTextParser;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.util.UriComponentsBuilder;

@Component
public class EmlakAzListingSource implements ListingSource {

    private static final Logger log = LoggerFactory.getLogger(EmlakAzListingSource.class);
    private static final Pattern LISTING_ID_PATTERN = Pattern.compile("^/(\\d+)-");
    private static final Pattern ROOM_IN_TITLE = Pattern.compile("(\\d+)\\s*otaqlı", Pattern.UNICODE_CASE);
    private static final Pattern SQM_IN_TITLE =
            Pattern.compile("(\\d+(?:[.,]\\d+)?)\\s*m\\s*(?:²|2|sup2)?", Pattern.UNICODE_CASE);
    private static final Pattern SOT_IN_TITLE =
            Pattern.compile("(\\d+(?:[.,]\\d+)?)\\s*sot", Pattern.UNICODE_CASE);

    private final HttpFetchSupport httpFetchSupport;
    private final AppProperties properties;

    public EmlakAzListingSource(HttpFetchSupport httpFetchSupport, AppProperties properties) {
        this.httpFetchSupport = httpFetchSupport;
        this.properties = properties;
    }

    @Override
    public AnnouncementSource source() {
        return AnnouncementSource.EMLAK_AZ;
    }

    @Override
    public List<ParsedListing> fetch(SearchSubscription subscription) {
        String url = buildSearchUrl(subscription);
        try {
            String html = httpFetchSupport.fetchHtml(url);
            if (html.contains("Səhifə tapılmadı")) {
                log.warn("emlak.az: səhifə tapılmadı — {}", url);
                return List.of();
            }
            return parse(html).stream()
                    .limit(properties.scraper().maxResultsPerSource())
                    .toList();
        } catch (HttpStatusCodeException ex) {
            String body = ex.getResponseBodyAsString();
            if (body != null && body.contains("Səhifə tapılmadı")) {
                log.warn("emlak.az: {} — {}", ex.getStatusCode().value(), url);
                return List.of();
            }
            throw ex;
        }
    }

    List<ParsedListing> parse(String html) {
        Document document = Jsoup.parse(html);
        Elements tickets = document.select("div.ticket-list div.ticket");
        List<ParsedListing> listings = new ArrayList<>();
        for (Element ticket : tickets) {
            Element titleLink = ticket.selectFirst("h6.title a[href]");
            if (titleLink == null) {
                continue;
            }
            String href = titleLink.attr("href");
            String externalId = extractExternalId(href);
            if (externalId == null) {
                continue;
            }
            String title = ListingTextParser.normalizeWhitespace(titleLink.text());
            Element priceElement = ticket.selectFirst("p.price");
            BigDecimal price = priceElement != null ? ListingTextParser.parsePriceText(priceElement.text()) : null;
            Element image = ticket.selectFirst("div.img img[src]");
            String imageUrl = image != null ? AnnouncementSource.EMLAK_AZ.baseUrl() + image.attr("src") : null;
            String region = ticket.select(".address .align-right a").stream()
                    .map(Element::text)
                    .filter(text -> !text.isBlank())
                    .findFirst()
                    .orElse(null);
            Integer roomCount = parseRooms(title);
            Integer areaSqm = parseSqm(title);
            Integer landSot = parseSot(title);
            listings.add(new ParsedListing(
                    AnnouncementSource.EMLAK_AZ,
                    externalId,
                    title,
                    price,
                    "AZN",
                    region,
                    AnnouncementSource.EMLAK_AZ.baseUrl() + href,
                    imageUrl,
                    null,
                    areaSqm,
                    landSot,
                    roomCount));
        }
        return listings;
    }

    /**
     * Satış elanları: /elanlar/?ann_type=3&property_type=7&city=3&space_min=3&price_max=10000
     * (ann_type=1 saytda 500 / "Səhifə tapılmadı" verir)
     */
    String buildSearchUrl(SearchSubscription subscription) {
        UriComponentsBuilder builder = UriComponentsBuilder
                .fromUriString(AnnouncementSource.EMLAK_AZ.baseUrl() + "/elanlar/")
                .queryParam("ann_type", "3")
                .queryParam("sort_type", "0")
                .queryParam("page", "1");

        if (subscription.isPropertySearch()) {
            if (subscription.getPropertyType() == PropertyType.LAND) {
                builder.queryParam("property_type", "7");
            } else {
                builder.queryParam("property_type", "1");
            }
            EmlakCityIds.forBinaCityId(subscription.getCityId()).ifPresent(city -> builder.queryParam("city", city));
            if (subscription.getRoomCount() != null) {
                builder.queryParam("room_min", subscription.getRoomCount());
                builder.queryParam("room_max", subscription.getRoomCount());
            }
            if (subscription.getPropertyType() == PropertyType.HOUSE && subscription.getAreaSqm() != null) {
                builder.queryParam("space_min", subscription.getAreaSqm());
                builder.queryParam("space_max", subscription.getAreaSqm());
            }
            if (subscription.getPropertyType() == PropertyType.LAND && subscription.getLandSot() != null) {
                builder.queryParam("space_min", subscription.getLandSot());
            }
        } else {
            builder.queryParam("property_type", "1");
        }

        if (subscription.getMinPrice() != null) {
            builder.queryParam("price_min", subscription.getMinPrice());
        }
        if (subscription.getMaxPrice() != null) {
            builder.queryParam("price_max", subscription.getMaxPrice());
        }
        return builder.encode(StandardCharsets.UTF_8).build().toUriString();
    }

    private String extractExternalId(String href) {
        Matcher matcher = LISTING_ID_PATTERN.matcher(href);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }

    private Integer parseRooms(String title) {
        Matcher matcher = ROOM_IN_TITLE.matcher(title);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }
        return null;
    }

    private Integer parseSqm(String title) {
        if (title.toLowerCase().contains("sot")) {
            return null;
        }
        Matcher matcher = SQM_IN_TITLE.matcher(title);
        if (matcher.find()) {
            String raw = matcher.group(1).replace(',', '.');
            return (int) Math.round(Double.parseDouble(raw));
        }
        return null;
    }

    private Integer parseSot(String title) {
        Matcher matcher = SOT_IN_TITLE.matcher(title);
        if (matcher.find()) {
            String raw = matcher.group(1).replace(',', '.');
            return (int) Math.round(Double.parseDouble(raw));
        }
        return null;
    }
}
