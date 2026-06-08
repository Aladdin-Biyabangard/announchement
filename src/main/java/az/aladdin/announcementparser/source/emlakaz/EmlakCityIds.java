package az.aladdin.announcementparser.source.emlakaz;

import java.util.Map;
import java.util.Optional;

/** bina.az city_id → emlak.az search form city value */
final class EmlakCityIds {

    private static final Map<Integer, String> BY_BINA_CITY_ID = Map.ofEntries(
            Map.entry(1, "3"),
            Map.entry(2, "6"),
            Map.entry(3, "4"),
            Map.entry(4, "48"),
            Map.entry(5, "49"),
            Map.entry(6, "40"),
            Map.entry(7, "32"),
            Map.entry(8, "12"),
            Map.entry(9, "17"),
            Map.entry(10, "21"),
            Map.entry(11, "24"),
            Map.entry(12, "13"),
            Map.entry(13, "16"),
            Map.entry(14, "41"),
            Map.entry(15, "46"),
            Map.entry(16, "15"),
            Map.entry(17, "8"),
            Map.entry(18, "14"),
            Map.entry(19, "47"),
            Map.entry(20, "30"),
            Map.entry(21, "57"),
            Map.entry(22, "21"),
            Map.entry(23, "35"),
            Map.entry(24, "53"),
            Map.entry(25, "27"),
            Map.entry(26, "45"),
            Map.entry(27, "44"),
            Map.entry(28, "51"),
            Map.entry(29, "30"),
            Map.entry(30, "55"),
            Map.entry(31, "58"),
            Map.entry(32, "34"),
            Map.entry(33, "5"),
            Map.entry(34, "23"),
            Map.entry(35, "33"),
            Map.entry(36, "29"),
            Map.entry(37, "36"),
            Map.entry(38, "38"),
            Map.entry(39, "54"),
            Map.entry(40, "20"),
            Map.entry(41, "11"),
            Map.entry(42, "13"),
            Map.entry(43, "77"),
            Map.entry(44, "36"),
            Map.entry(45, "7"),
            Map.entry(46, "31"),
            Map.entry(47, "56"),
            Map.entry(48, "19"),
            Map.entry(49, "84"),
            Map.entry(50, "8"),
            Map.entry(51, "61"),
            Map.entry(52, "22"),
            Map.entry(53, "50"),
            Map.entry(54, "18"),
            Map.entry(55, "96"),
            Map.entry(56, "43"),
            Map.entry(57, "101"),
            Map.entry(58, "56"),
            Map.entry(59, "37"),
            Map.entry(60, "7"));

    private EmlakCityIds() {}

    static Optional<String> forBinaCityId(Integer binaCityId) {
        if (binaCityId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(BY_BINA_CITY_ID.get(binaCityId));
    }
}
