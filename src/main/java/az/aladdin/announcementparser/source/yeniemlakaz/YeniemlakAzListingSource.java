package az.aladdin.announcementparser.source.yeniemlakaz;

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
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

@Component
public class YeniemlakAzListingSource implements ListingSource {

    private static final Pattern LISTING_ID_PATTERN = Pattern.compile("-([0-9]+)$");

    private final HttpFetchSupport httpFetchSupport;
    private final AppProperties properties;

    public YeniemlakAzListingSource(HttpFetchSupport httpFetchSupport, AppProperties properties) {
        this.httpFetchSupport = httpFetchSupport;
        this.properties = properties;
    }

    @Override
    public AnnouncementSource source() {
        return AnnouncementSource.YENIEMLAK_AZ;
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
        Elements tables = document.select("table.list");
        List<ParsedListing> listings = new ArrayList<>();
        for (Element table : tables) {
            Element detailLink = table.selectFirst("a.detail[href^=/elan/]");
            if (detailLink == null) {
                continue;
            }
            String slug = detailLink.attr("href");
            String externalId = extractExternalId(slug);
            if (externalId == null) {
                continue;
            }
            Element priceElement = table.selectFirst("price");
            BigDecimal price = ListingTextParser.parsePriceText(
                    priceElement != null ? priceElement.text() : null);
            Element textCell = table.selectFirst("td.text");
            String title = buildTitle(textCell);
            String region = buildRegion(textCell);
            Element image = table.selectFirst("img[src]");
            String imageUrl = image != null ? AnnouncementSource.YENIEMLAK_AZ.baseUrl() + image.attr("src") : null;
            List<String> params = textCell != null ? textCell.select(".params").eachText() : List.of();
            Integer roomCount = ListingTextParser.parseRooms(params, title);
            Integer areaSqm = parseYeniemlakSqm(params);
            Integer landSot = ListingTextParser.parseSot(params, title);
            listings.add(new ParsedListing(
                    AnnouncementSource.YENIEMLAK_AZ,
                    externalId,
                    title,
                    price,
                    "AZN",
                    region,
                    AnnouncementSource.YENIEMLAK_AZ.baseUrl() + slug,
                    imageUrl,
                    null,
                    areaSqm,
                    landSot,
                    roomCount));
        }
        return listings;
    }

    /**
     * Nümunə (torpaq, Bakı, min 3 sot, max 10000 AZN):
     * /elan/axtar?elan_nov=1&emlak=3&menzil_nov=&qiymet=&qiymet2=10000&...&sahe_s=3&sahe_s2=&seher[]=7
     */
    String buildSearchUrl(SearchSubscription subscription) {
        boolean land =
                subscription.isPropertySearch() && subscription.getPropertyType() == PropertyType.LAND;
        boolean house =
                subscription.isPropertySearch() && subscription.getPropertyType() == PropertyType.HOUSE;

        UriComponentsBuilder builder = UriComponentsBuilder
                .fromUriString(AnnouncementSource.YENIEMLAK_AZ.baseUrl() + "/elan/axtar")
                .queryParam("elan_nov", "1")
                .queryParam("emlak", land ? "3" : "1")
                .queryParam("menzil_nov", "");

        appendPrice(builder, subscription);
        appendFloors(builder);
        appendRooms(builder, subscription, house);
        appendAreas(builder, subscription, land, house);

        YeniemlakCityIds.forBinaCityId(subscription.getCityId())
                .ifPresent(city -> builder.queryParam("seher[]", city));

        return builder.encode(StandardCharsets.UTF_8).build().toUriString();
    }

    private void appendPrice(UriComponentsBuilder builder, SearchSubscription subscription) {
        if (subscription.getMinPrice() != null) {
            builder.queryParam("qiymet", subscription.getMinPrice());
        } else {
            builder.queryParam("qiymet", "");
        }
        if (subscription.getMaxPrice() != null) {
            builder.queryParam("qiymet2", subscription.getMaxPrice());
        } else {
            builder.queryParam("qiymet2", "");
        }
    }

    private void appendFloors(UriComponentsBuilder builder) {
        builder.queryParam("mertebe", "").queryParam("mertebe2", "");
    }

    private void appendRooms(UriComponentsBuilder builder, SearchSubscription subscription, boolean house) {
        if (house && subscription.getRoomCount() != null) {
            builder.queryParam("otaq", subscription.getRoomCount());
            builder.queryParam("otaq2", subscription.getRoomCount());
        } else {
            builder.queryParam("otaq", "").queryParam("otaq2", "");
        }
    }

    private void appendAreas(
            UriComponentsBuilder builder, SearchSubscription subscription, boolean land, boolean house) {
        if (house && subscription.getAreaSqm() != null) {
            builder.queryParam("sahe_m", subscription.getAreaSqm());
            builder.queryParam("sahe_m2", subscription.getAreaSqm());
        } else {
            builder.queryParam("sahe_m", "").queryParam("sahe_m2", "");
        }
        if (land && subscription.getLandSot() != null) {
            builder.queryParam("sahe_s", subscription.getLandSot());
            builder.queryParam("sahe_s2", "");
        } else {
            builder.queryParam("sahe_s", "").queryParam("sahe_s2", "");
        }
    }

    private String extractExternalId(String slug) {
        Matcher matcher = LISTING_ID_PATTERN.matcher(slug);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }

    private String buildTitle(Element textCell) {
        if (textCell == null) {
            return "";
        }
        Element emlak = textCell.selectFirst("emlak");
        String type = emlak != null ? emlak.text() : "";
        List<String> params = textCell.select(".params").eachText();
        return ListingTextParser.normalizeWhitespace(type + " " + String.join(" ", params));
    }

    private String buildRegion(Element textCell) {
        if (textCell == null) {
            return null;
        }
        List<String> regions = textCell.select(".params b").eachText();
        if (regions.isEmpty()) {
            return null;
        }
        return String.join(", ", regions);
    }

    private Integer parseYeniemlakSqm(List<String> params) {
        for (String param : params) {
            String lower = param.toLowerCase();
            if (lower.contains("m2") || lower.contains("m²") || lower.contains(" m ")) {
                Matcher matcher = Pattern.compile("(\\d+)").matcher(param);
                if (matcher.find()) {
                    return Integer.parseInt(matcher.group(1));
                }
            }
        }
        return null;
    }
}
