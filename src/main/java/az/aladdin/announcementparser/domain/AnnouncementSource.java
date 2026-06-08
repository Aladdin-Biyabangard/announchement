package az.aladdin.announcementparser.domain;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

public enum AnnouncementSource {
    BINA_AZ("bina", "bina.az", "https://bina.az"),
    TAP_AZ("tap", "tap.az", "https://tap.az"),
    EV10_AZ("ev10", "ev10.az", "https://ev10.az"),
    YENIEMLAK_AZ("yeniemlak", "yeniemlak.az", "https://yeniemlak.az"),
    EMLAK_AZ("emlak", "emlak.az", "https://emlak.az");

    private final String alias;
    private final String label;
    private final String baseUrl;

    AnnouncementSource(String alias, String label, String baseUrl) {
        this.alias = alias;
        this.label = label;
        this.baseUrl = baseUrl;
    }

    public String alias() {
        return alias;
    }

    public String label() {
        return label;
    }

    public String baseUrl() {
        return baseUrl;
    }

    public static String defaultSourceAliases() {
        return String.join(
                ",",
                Arrays.stream(values()).map(AnnouncementSource::alias).toList());
    }

    public static Optional<AnnouncementSource> fromAlias(String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        String normalized = raw.trim().toLowerCase(Locale.ROOT);
        return Arrays.stream(values())
                .filter(source -> source.alias.equals(normalized)
                        || source.label.equals(normalized)
                        || source.name().toLowerCase(Locale.ROOT).equals(normalized))
                .findFirst();
    }
}
