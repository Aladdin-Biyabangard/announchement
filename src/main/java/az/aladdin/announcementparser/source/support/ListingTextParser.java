package az.aladdin.announcementparser.source.support;

import java.math.BigDecimal;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jsoup.nodes.Element;

public final class ListingTextParser {

    private static final Pattern PRICE_PATTERN = Pattern.compile("[\\d\\s]+");
    private static final Pattern ROOM_PATTERN = Pattern.compile("(\\d+)\\s*otaq", Pattern.UNICODE_CASE);
    private static final Pattern SQM_PATTERN = Pattern.compile("(\\d+)\\s*m²", Pattern.UNICODE_CASE);
    private static final Pattern SOT_PATTERN =
            Pattern.compile("(\\d+(?:[.,]\\d+)?)\\s*sot", Pattern.UNICODE_CASE);
    private static final Pattern PRICE_AZN_PATTERN =
            Pattern.compile("([\\d\\s.,]+)\\s*AZN", Pattern.UNICODE_CASE);

    private ListingTextParser() {}

    public static Integer parseRooms(List<String> params, String title) {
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

    public static Integer parseSqm(List<String> params, String title) {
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

    public static Integer parseSot(List<String> params, String title) {
        Double value = parseSotDecimal(params, title);
        return value == null ? null : (int) Math.round(value);
    }

    public static Double parseSotDecimal(List<String> params, String title) {
        for (String param : params) {
            Matcher matcher = SOT_PATTERN.matcher(param.toLowerCase());
            if (matcher.find()) {
                return parseDecimal(matcher.group(1));
            }
        }
        Matcher matcher = SOT_PATTERN.matcher(title.toLowerCase());
        if (matcher.find()) {
            return parseDecimal(matcher.group(1));
        }
        return null;
    }

    public static BigDecimal parsePriceNearPosting(String html, String postingId) {
        if (html == null || postingId == null) {
            return null;
        }
        int idx = html.indexOf("/posting/" + postingId);
        if (idx < 0) {
            return null;
        }
        int end = Math.min(html.length(), idx + 2500);
        Matcher matcher = PRICE_AZN_PATTERN.matcher(html.substring(idx, end));
        if (matcher.find()) {
            return parsePriceText(matcher.group(1) + " AZN");
        }
        return null;
    }

    private static Double parseDecimal(String raw) {
        return Double.parseDouble(raw.replace(',', '.').replace(" ", ""));
    }

    public static BigDecimal parsePrice(Element priceElement) {
        if (priceElement == null) {
            return null;
        }
        Matcher matcher = PRICE_PATTERN.matcher(priceElement.text());
        if (!matcher.find()) {
            return null;
        }
        String digits = matcher.group().replaceAll("\\s+", "");
        if (digits.isBlank()) {
            return null;
        }
        return new BigDecimal(digits);
    }

    public static BigDecimal parsePriceText(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        Matcher aznMatcher = PRICE_AZN_PATTERN.matcher(text);
        if (aznMatcher.find()) {
            String digits = aznMatcher.group(1).replaceAll("[\\s.,]", "");
            if (!digits.isBlank()) {
                return new BigDecimal(digits);
            }
        }
        Matcher matcher = PRICE_PATTERN.matcher(text);
        if (!matcher.find()) {
            return null;
        }
        String digits = matcher.group().replaceAll("[\\s.,]", "");
        if (digits.isBlank()) {
            return null;
        }
        return new BigDecimal(digits);
    }

    public static String firstNonBlank(String first, String second) {
        if (first != null && !first.isBlank() && !first.startsWith("data:")) {
            return first;
        }
        if (second != null && !second.isBlank() && !second.startsWith("data:")) {
            return second;
        }
        return null;
    }

    public static String normalizeWhitespace(String text) {
        if (text == null) {
            return "";
        }
        return text.replaceAll("\\s+", " ").trim();
    }
}
