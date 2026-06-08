package az.aladdin.announcementparser.domain;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public record AzerbaijanCity(int listIndex, int binaCityId, String name) {

    private static final List<AzerbaijanCity> CITIES = List.of(
            c(1, 1, "Bakı"),
            c(2, 2, "Gəncə"),
            c(3, 3, "Sumqayıt"),
            c(4, 4, "Şəmkir"),
            c(5, 5, "Şirvan"),
            c(6, 6, "Salyan"),
            c(7, 7, "Neftçala"),
            c(8, 8, "Lənkəran"),
            c(9, 9, "Cəlilabad"),
            c(10, 10, "İmişli"),
            c(11, 11, "Astara"),
            c(12, 13, "Biləsuvar"),
            c(13, 14, "Saatlı"),
            c(14, 15, "Sabirabad"),
            c(15, 16, "Şamaxı"),
            c(16, 17, "Beyləqan"),
            c(17, 18, "Bərdə"),
            c(18, 19, "Şəki"),
            c(19, 20, "Mingəçevir"),
            c(20, 21, "Yevlax"),
            c(21, 22, "Göyçay"),
            c(22, 23, "Ağdaş"),
            c(23, 24, "Quba"),
            c(24, 25, "Qusar"),
            c(25, 26, "Xaçmaz"),
            c(26, 27, "Siyəzən"),
            c(27, 28, "Şabran"),
            c(28, 29, "Tovuz"),
            c(29, 30, "Ağstafa"),
            c(30, 31, "Xudat"),
            c(31, 32, "Zaqatala"),
            c(32, 33, "Qax"),
            c(33, 34, "Xırdalan"),
            c(34, 35, "Hacıqabul"),
            c(35, 36, "Oğuz"),
            c(36, 37, "Masallı"),
            c(37, 38, "İsmayıllı"),
            c(38, 39, "Qəbələ"),
            c(39, 41, "Xızı"),
            c(40, 74, "Goranboy"),
            c(41, 75, "Ağsu"),
            c(42, 76, "Balakən"),
            c(43, 77, "Kəlbəcər"),
            c(44, 79, "Qazax"),
            c(45, 80, "Naxçıvan MR"),
            c(46, 81, "Naftalan"),
            c(47, 82, "Lerik"),
            c(48, 83, "Gədəbəy"),
            c(49, 84, "Ağdam"),
            c(50, 85, "Ağcabədi"),
            c(51, 86, "Füzuli"),
            c(52, 87, "Göygöl"),
            c(53, 88, "Tərtər"),
            c(54, 89, "Daşkəsən"),
            c(55, 96, "Laçın"),
            c(56, 97, "Samux"),
            c(57, 101, "Şuşa"),
            c(58, 102, "Yardımlı"),
            c(59, 129, "Qobustan"),
            c(60, 130, "Naxçıvan"));

    private static AzerbaijanCity c(int listIndex, int binaCityId, String name) {
        return new AzerbaijanCity(listIndex, binaCityId, name);
    }

    public static List<AzerbaijanCity> all() {
        return CITIES;
    }

    public static Optional<AzerbaijanCity> findByListIndex(int index) {
        return CITIES.stream().filter(city -> city.listIndex() == index).findFirst();
    }

    public static Optional<AzerbaijanCity> findByInput(String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        String trimmed = raw.trim();
        if (trimmed.matches("\\d+")) {
            return findByListIndex(Integer.parseInt(trimmed));
        }
        String normalizedInput = normalize(trimmed);
        Optional<AzerbaijanCity> exact = CITIES.stream()
                .filter(city -> normalize(city.name()).equals(normalizedInput))
                .findFirst();
        if (exact.isPresent()) {
            return exact;
        }
        return CITIES.stream()
                .filter(city -> normalize(city.name()).contains(normalizedInput)
                        || normalizedInput.contains(normalize(city.name())))
                .findFirst();
    }

    public static String formatCityList() {
        StringBuilder builder = new StringBuilder();
        for (AzerbaijanCity city : CITIES) {
            builder.append(city.listIndex()).append(". ").append(city.name()).append("\n");
        }
        return builder.toString();
    }

    private static String normalize(String value) {
        String lower = value.toLowerCase(Locale.forLanguageTag("az"));
        return Normalizer.normalize(lower, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }
}
