package az.aladdin.announcementparser.source.support;

import az.aladdin.announcementparser.domain.AzerbaijanCity;
import java.text.Normalizer;
import java.util.Locale;
import java.util.Optional;

public final class CitySearchSlugs {

    private CitySearchSlugs() {}

    public static String binaCitySlug(Integer binaCityId, String cityName) {
        if (binaCityId != null) {
            return switch (binaCityId) {
                case 1 -> "baki";
                case 2 -> "gence";
                case 3 -> "sumqayit";
                case 33 -> "xirdalan";
                default -> slugify(cityName != null ? cityName : "baki");
            };
        }
        return slugify(cityName != null ? cityName : "baki");
    }

    /** ev10.az location param, məs: Bakı → Baki-seher */
    public static String ev10Location(Integer binaCityId, String cityName) {
        String base = transliterateForEv10(resolveName(binaCityId, cityName));
        if (base.isBlank()) {
            return "Baki-seher";
        }
        base = Character.toUpperCase(base.charAt(0)) + base.substring(1);
        return base + "-seher";
    }

    public static Optional<AzerbaijanCity> findCity(Integer binaCityId, String cityName) {
        if (binaCityId != null) {
            Optional<AzerbaijanCity> byId = AzerbaijanCity.all().stream()
                    .filter(c -> c.binaCityId() == binaCityId)
                    .findFirst();
            if (byId.isPresent()) {
                return byId;
            }
        }
        if (cityName != null && !cityName.isBlank()) {
            return AzerbaijanCity.findByInput(cityName);
        }
        return Optional.empty();
    }

    private static String resolveName(Integer binaCityId, String cityName) {
        return findCity(binaCityId, cityName).map(AzerbaijanCity::name).orElse(cityName != null ? cityName : "Bakı");
    }

    private static String transliterateForEv10(String name) {
        String normalized = normalize(name);
        return normalized
                .replace("ə", "e")
                .replace("ı", "i")
                .replace("ö", "o")
                .replace("ü", "u")
                .replace("ğ", "g")
                .replace("ş", "s")
                .replace("ç", "c")
                .replace(" ", "");
    }

    private static String slugify(String name) {
        String normalized = normalize(name);
        return normalized
                .replace("ə", "e")
                .replace("ı", "i")
                .replace("ö", "o")
                .replace("ü", "u")
                .replace("ğ", "g")
                .replace("ş", "s")
                .replace("ç", "c")
                .replace(" ", "-")
                .replaceAll("[^a-z0-9-]", "")
                .replaceAll("-+", "-");
    }

    private static String normalize(String value) {
        String lower = value.toLowerCase(Locale.forLanguageTag("az"));
        return Normalizer.normalize(lower, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }
}
