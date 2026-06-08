package az.aladdin.announcementparser.source.yeniemlakaz;

import java.util.Map;
import java.util.Optional;

/** bina.az city_id → yeniemlak.az seher[] */
final class YeniemlakCityIds {

    private static final Map<Integer, String> BY_BINA_CITY_ID = Map.ofEntries(
            Map.entry(1, "7"),
            Map.entry(2, "2"),
            Map.entry(3, "3"),
            Map.entry(33, "1"));

    private YeniemlakCityIds() {}

    static Optional<String> forBinaCityId(Integer binaCityId) {
        if (binaCityId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(BY_BINA_CITY_ID.get(binaCityId));
    }
}
