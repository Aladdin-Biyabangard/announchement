package az.aladdin.announcementparser.source.tapaz;

import az.aladdin.announcementparser.config.AppProperties;
import az.aladdin.announcementparser.domain.AnnouncementSource;
import az.aladdin.announcementparser.domain.ParsedListing;
import az.aladdin.announcementparser.domain.PropertyType;
import az.aladdin.announcementparser.domain.SearchSubscription;
import az.aladdin.announcementparser.source.HttpFetchSupport;
import az.aladdin.announcementparser.source.ListingSource;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

@Component
public class TapAzListingSource implements ListingSource {

    private final HttpFetchSupport httpFetchSupport;
    private final TapAzNextDataParser parser;
    private final AppProperties properties;

    public TapAzListingSource(
            HttpFetchSupport httpFetchSupport, TapAzNextDataParser parser, AppProperties properties) {
        this.httpFetchSupport = httpFetchSupport;
        this.parser = parser;
        this.properties = properties;
    }

    @Override
    public AnnouncementSource source() {
        return AnnouncementSource.TAP_AZ;
    }

    @Override
    public List<ParsedListing> fetch(SearchSubscription subscription) {
        String url = buildSearchUrl(subscription);
        String html = httpFetchSupport.fetchHtml(url);
        return parser.parse(html).stream()
                .limit(properties.scraper().maxResultsPerSource())
                .toList();
    }

    /**
     * Nümunə (torpaq, Bakı, max 10000, min 3 sot):
     * /elanlar/dasinmaz-emlak/torpaq-sahesi?q[price][]=&q[price][]=10000&keywords_source=typewritten
     * &q[region_id]=420&p[741][]=3&p[741][]=
     */
    String buildSearchUrl(SearchSubscription subscription) {
        String categoryPath = "menziller";
        if (subscription.isPropertySearch() && subscription.getPropertyType() == PropertyType.LAND) {
            categoryPath = "torpaq-sahesi";
        }

        UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(
                AnnouncementSource.TAP_AZ.baseUrl() + "/elanlar/dasinmaz-emlak/" + categoryPath);

        appendPriceRange(builder, subscription);
        builder.queryParam("keywords_source", "typewritten");

        TapAzRegionIds.forBinaCityId(subscription.getCityId())
                .ifPresent(region -> builder.queryParam("q[region_id]", region));

        if (subscription.isPropertySearch() && subscription.getPropertyType() == PropertyType.LAND) {
            appendLandAreaRange(builder, subscription);
        }

        return builder.encode(StandardCharsets.UTF_8).build().toUriString();
    }

    private void appendPriceRange(UriComponentsBuilder builder, SearchSubscription subscription) {
        if (subscription.getMinPrice() != null) {
            builder.queryParam("q[price][]", subscription.getMinPrice());
        } else {
            builder.queryParam("q[price][]", "");
        }
        if (subscription.getMaxPrice() != null) {
            builder.queryParam("q[price][]", subscription.getMaxPrice());
        } else {
            builder.queryParam("q[price][]", "");
        }
    }

    private void appendLandAreaRange(UriComponentsBuilder builder, SearchSubscription subscription) {
        String param = "p[" + TapAzRegionIds.LAND_MIN_SOT_PARAM + "][]";
        if (subscription.getLandSot() != null) {
            builder.queryParam(param, subscription.getLandSot());
        } else {
            builder.queryParam(param, "");
        }
        builder.queryParam(param, "");
    }
}
