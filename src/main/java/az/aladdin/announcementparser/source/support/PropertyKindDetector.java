package az.aladdin.announcementparser.source.support;

import java.util.Locale;
import java.util.regex.Pattern;

public final class PropertyKindDetector {

    private static final Pattern HOUSE_MARKERS = Pattern.compile(
            "otaqlı|otaqli|otaqlı|mənzil|menzil|yeni tikili|köhnə tikili|kohne tikili|həyət evi|heyet evi|bağ evi|bag evi|villa|m²|m2",
            Pattern.UNICODE_CASE | Pattern.CASE_INSENSITIVE);
    private static final Pattern LAND_MARKERS =
            Pattern.compile("torpaq|sot\\b|torpaq sah", Pattern.UNICODE_CASE | Pattern.CASE_INSENSITIVE);

    public enum Kind {
        LAND,
        HOUSE,
        UNKNOWN
    }

    private PropertyKindDetector() {}

    public static Kind detect(String title) {
        if (title == null || title.isBlank()) {
            return Kind.UNKNOWN;
        }
        String haystack = title.toLowerCase(Locale.forLanguageTag("az"));
        boolean land = LAND_MARKERS.matcher(haystack).find();
        boolean house = HOUSE_MARKERS.matcher(haystack).find();
        if (land && !house) {
            return Kind.LAND;
        }
        if (house && !land) {
            return Kind.HOUSE;
        }
        if (land) {
            return Kind.LAND;
        }
        if (house) {
            return Kind.HOUSE;
        }
        return Kind.UNKNOWN;
    }

    public static boolean isLand(String title) {
        Kind kind = detect(title);
        return kind == Kind.LAND;
    }

    public static boolean isHouse(String title) {
        Kind kind = detect(title);
        return kind == Kind.HOUSE;
    }
}
