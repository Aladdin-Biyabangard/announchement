package az.aladdin.announcementparser.source;

import az.aladdin.announcementparser.config.AppProperties;
import java.net.URI;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

@Component
public class HttpFetchSupport {

    private static final Logger log = LoggerFactory.getLogger(HttpFetchSupport.class);

    private final RestTemplate restTemplate;
    private final AppProperties properties;
    private final FlareSolverrClient flareSolverrClient;

    public HttpFetchSupport(
            RestTemplate restTemplate, AppProperties properties, FlareSolverrClient flareSolverrClient) {
        this.restTemplate = restTemplate;
        this.properties = properties;
        this.flareSolverrClient = flareSolverrClient;
    }

    public String fetchHtml(String url) {
        try {
            return directFetch(url);
        } catch (HttpStatusCodeException ex) {
            if (!isCloudflareBlock(ex)) {
                throw toFetchException(url, ex);
            }
            log.warn("Cloudflare blokladı ({}): {}", ex.getStatusCode().value(), url);
            return fetchWithBypass(url, toFetchException(url, ex));
        } catch (SourceFetchException ex) {
            if (!ex.cloudflareBlock()) {
                throw ex;
            }
            log.warn("Cloudflare challenge səhifəsi: {}", url);
            return fetchWithBypass(url, ex);
        }
    }

    private String fetchWithBypass(String url, SourceFetchException original) {
        String flaresolverrUrl = properties.scraper().flaresolverrUrl();
        if (flareSolverrClient.isConfigured(flaresolverrUrl)) {
            try {
                return flareSolverrClient.fetchHtml(flaresolverrUrl, url);
            } catch (Exception flareEx) {
                log.error("FlareSolverr uğursuz: url={}", url, flareEx);
            }
        } else {
            log.warn(
                    "SCRAPER_FLARESOLVERR_URL təyin edilməyib. Datacenter IP-dən bina.az/tap.az bloklana bilər.");
        }
        throw original;
    }

    private String directFetch(String url) {
        HttpHeaders headers = browserHeaders(url, properties.scraper().userAgent());
        ResponseEntity<String> response = restTemplate.exchange(
                url, HttpMethod.GET, new HttpEntity<>(headers), String.class);
        String body = response.getBody();
        if (!response.getStatusCode().is2xxSuccessful() || body == null) {
            throw new IllegalStateException("HTTP " + response.getStatusCode().value() + " for " + url);
        }
        if (isCloudflareChallengeBody(body)) {
            throw new SourceFetchException(
                    url,
                    response.getStatusCode().value(),
                    true,
                    "Cloudflare challenge səhifəsi qayıtdı");
        }
        return body;
    }

    static HttpHeaders browserHeaders(String url, String userAgent) {
        HttpHeaders headers = new HttpHeaders();
        if (StringUtils.hasText(userAgent)) {
            headers.set(HttpHeaders.USER_AGENT, userAgent);
        }
        headers.setAccept(List.of(
                MediaType.TEXT_HTML,
                new MediaType("application", "xhtml+xml"),
                MediaType.APPLICATION_XML,
                MediaType.ALL));
        headers.set(HttpHeaders.ACCEPT_LANGUAGE, "az-AZ,az;q=0.9,en-US;q=0.8,en;q=0.7");
        headers.set(HttpHeaders.CACHE_CONTROL, "max-age=0");
        headers.set("Sec-Fetch-Dest", "document");
        headers.set("Sec-Fetch-Mode", "navigate");
        headers.set("Sec-Fetch-Site", "none");
        headers.set("Sec-Fetch-User", "?1");
        headers.set("Upgrade-Insecure-Requests", "1");
        headers.set("Sec-CH-UA", "\"Chromium\";v=\"131\", \"Google Chrome\";v=\"131\", \"Not_A Brand\";v=\"24\"");
        headers.set("Sec-CH-UA-Mobile", "?0");
        headers.set("Sec-CH-UA-Platform", "\"Windows\"");
        try {
            URI uri = URI.create(url);
            if (uri.getScheme() != null && uri.getHost() != null) {
                String origin = uri.getScheme() + "://" + uri.getHost();
                headers.set(HttpHeaders.REFERER, origin + "/");
            }
        } catch (IllegalArgumentException ignored) {
            // keep request without referer
        }
        return headers;
    }

    private static boolean isCloudflareBlock(HttpStatusCodeException ex) {
        if (ex.getStatusCode().value() == 403 || ex.getStatusCode().value() == 429) {
            return true;
        }
        String body = ex.getResponseBodyAsString();
        return body != null && isCloudflareChallengeBody(body);
    }

    private static boolean isCloudflareChallengeBody(String body) {
        String lower = body.toLowerCase();
        return lower.contains("cf-wrapper")
                || lower.contains("cloudflare ray id")
                || lower.contains("attention required! | cloudflare")
                || lower.contains("sorry, you have been blocked");
    }

    private static SourceFetchException toFetchException(String url, HttpStatusCodeException ex) {
        boolean cloudflare = isCloudflareBlock(ex);
        String hint = cloudflare
                ? " Cloudflare server IP-ni bloklayır — SCRAPER_FLARESOLVERR_URL və ya SCRAPER_HTTP_PROXY istifadə edin."
                : "";
        return new SourceFetchException(
                url, ex.getStatusCode().value(), cloudflare, "HTTP " + ex.getStatusCode().value() + " for " + url + hint);
    }
}
