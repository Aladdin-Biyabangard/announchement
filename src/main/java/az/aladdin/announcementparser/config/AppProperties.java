package az.aladdin.announcementparser.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(Telegram telegram, Scraper scraper) {

    public record Telegram(boolean enabled, String botToken, long pollingIntervalMs) {
    }

    public record Scraper(
            boolean enabled,
            long pollIntervalMs,
            long requestDelayMs,
            int maxResultsPerSource,
            String userAgent,
            String httpProxy,
            String flaresolverrUrl) {
    }
}
