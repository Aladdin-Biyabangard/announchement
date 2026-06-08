package az.aladdin.announcementparser.domain;

import java.math.BigDecimal;
import java.time.Instant;

public record ParsedListing(
        AnnouncementSource source,
        String externalId,
        String title,
        BigDecimal price,
        String currency,
        String region,
        String url,
        String imageUrl,
        Instant publishedAt,
        Integer areaSqm,
        Integer landSot,
        Integer roomCount) {

    public ParsedListing(
            AnnouncementSource source,
            String externalId,
            String title,
            BigDecimal price,
            String currency,
            String region,
            String url,
            String imageUrl,
            Instant publishedAt) {
        this(source, externalId, title, price, currency, region, url, imageUrl, publishedAt, null, null, null);
    }
}
