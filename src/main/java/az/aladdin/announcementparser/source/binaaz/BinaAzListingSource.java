package az.aladdin.announcementparser.source.binaaz;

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
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

@Component
public class BinaAzListingSource implements ListingSource {

    private static final Pattern ROOM_PATTERN = Pattern.compile("(\\d+)\\s*otaq", Pattern.UNICODE_CASE);
    private static final Pattern SQM_PATTERN = Pattern.compile("(\\d+)\\s*m²", Pattern.UNICODE_CASE);

    private final HttpFetchSupport httpFetchSupport;
    private final AppProperties properties;

    public BinaAzListingSource(HttpFetchSupport httpFetchSupport, AppProperties properties) {
        this.httpFetchSupport = httpFetchSupport;
        this.properties = properties;
    }

    @Override
    public AnnouncementSource source() {
        return AnnouncementSource.BINA_AZ;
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
        Element container = document.selectFirst("#js-items-search");
        if (container == null) {
            return List.of();
        }
        Elements items = container.select(".items-i[data-item-id]");
        List<ParsedListing> listings = new ArrayList<>();
        for (Element item : items) {
            String externalId = item.attr("data-item-id");
            if (externalId.isBlank()) {
                continue;
            }
            Element image = item.selectFirst(".preview img[alt]");
            String title = image != null ? image.attr("alt") : "Elan #" + externalId;
            BigDecimal price = ListingTextParser.parsePrice(item.selectFirst(".price-val"));
            String region = null;
            Element cityWhen = item.selectFirst(".city_when");
            if (cityWhen != null) {
                region = cityWhen.text().trim();
            }
            List<String> params = item.select(".card_params .name li").eachText();
            Integer roomCount = parseRooms(params, title);
            Integer areaSqm = parseSqm(params, title);
            Integer landSot = ListingTextParser.parseSot(params, title);
            String itemUrl = AnnouncementSource.BINA_AZ.baseUrl() + "/items/" + externalId;
            String imageUrl = image != null
                    ? ListingTextParser.firstNonBlank(image.attr("data-src"), image.attr("src"))
                    : null;
            listings.add(new ParsedListing(
                    AnnouncementSource.BINA_AZ,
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
        return listings;
    }

    /**
     * Əmlak axtarışı: SEO səhifə (/baki/alqi-satqi/torpaq) — Cloudflare /items-dən az bloklayır.
     * Açar söz axtarışı: /items?search_query=...
     */
    String buildSearchUrl(SearchSubscription subscription) {
        if (subscription.isPropertySearch()) {
            return buildSeoPath(subscription);
        }
        UriComponentsBuilder builder = UriComponentsBuilder
                .fromUriString(AnnouncementSource.BINA_AZ.baseUrl() + "/items")
                .queryParam("leased", "false");
        if (!subscription.keywordList().isEmpty()) {
            builder.queryParam("search_query", String.join(" ", subscription.keywordList()));
        }
        applyFilters(builder, subscription);
        return builder.encode(StandardCharsets.UTF_8).build().toUriString();
    }

    /** Brauzerdəki SEO URL: /baki/alqi-satqi/torpaq?area_from=3&price_to=10000 */
    String buildSeoPath(SearchSubscription subscription) {
        String citySlug = CitySearchSlugs.binaCitySlug(subscription.getCityId(), subscription.getCityName());
        String categorySlug = subscription.getPropertyType() == PropertyType.LAND ? "torpaq" : "menzil";
        UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(
                AnnouncementSource.BINA_AZ.baseUrl() + "/" + citySlug + "/alqi-satqi/" + categorySlug);
        applyFilters(builder, subscription);
        return builder.encode(StandardCharsets.UTF_8).build().toUriString();
    }

    private void applyFilters(UriComponentsBuilder builder, SearchSubscription subscription) {
        if (!subscription.isPropertySearch()) {
            if (subscription.getMinPrice() != null) {
                builder.queryParam("price_from", subscription.getMinPrice());
            }
            if (subscription.getMaxPrice() != null) {
                builder.queryParam("price_to", subscription.getMaxPrice());
            }
            return;
        }
        builder.queryParam("category_id", subscription.getBinaCategoryId());
        if (subscription.getCityId() != null) {
            builder.queryParam("city_id", subscription.getCityId());
        }
        if (subscription.getPropertyType() == PropertyType.LAND && subscription.getLandSot() != null) {
            builder.queryParam("area_from", subscription.getLandSot());
        }
        if (subscription.getPropertyType() == PropertyType.HOUSE && subscription.getAreaSqm() != null) {
            builder.queryParam("area_from", subscription.getAreaSqm());
            builder.queryParam("area_to", subscription.getAreaSqm());
        }
        if (subscription.getRoomCount() != null) {
            String roomId = subscription.getRoomCount() >= 5 ? "5+" : subscription.getRoomCount().toString();
            builder.queryParam("room_ids[]", roomId);
        }
        if (subscription.getMinPrice() != null) {
            builder.queryParam("price_from", subscription.getMinPrice());
        }
        if (subscription.getMaxPrice() != null) {
            builder.queryParam("price_to", subscription.getMaxPrice());
        }
    }

    private Integer parseRooms(List<String> params, String title) {
        for (String param : params) {
            Matcher matcher = ROOM_PATTERN.matcher(param.toLowerCase());
            if (matcher.find()) {
                return Integer.parseInt(matcher.group(1));
            }
        }
        Matcher matcher = ROOM_PATTERN.matcher(title.toLowerCase());
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }
        return null;
    }

    private Integer parseSqm(List<String> params, String title) {
        for (String param : params) {
            Matcher matcher = SQM_PATTERN.matcher(param.toLowerCase());
            if (matcher.find() && !param.toLowerCase().contains("sot")) {
                return Integer.parseInt(matcher.group(1));
            }
        }
        Matcher matcher = SQM_PATTERN.matcher(title.toLowerCase());
        if (matcher.find() && !title.toLowerCase().contains("sot")) {
            return Integer.parseInt(matcher.group(1));
        }
        return null;
    }
}
