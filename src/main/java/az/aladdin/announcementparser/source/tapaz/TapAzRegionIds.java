package az.aladdin.announcementparser.source.tapaz;

import java.util.Map;
import java.util.Optional;

/** bina.az city_id → tap.az q[region_id] */
final class TapAzRegionIds {

    /** Torpaq sahəsi: minimum sot filtri (p[741]) */
    static final String LAND_MIN_SOT_PARAM = "741";

    private static final Map<Integer, String> BY_BINA_CITY_ID = Map.ofEntries(
            Map.entry(1, "420"),
            Map.entry(2, "421"),
            Map.entry(3, "422"),
            Map.entry(33, "423"));

    private TapAzRegionIds() {}

    static Optional<String> forBinaCityId(Integer binaCityId) {
        if (binaCityId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(BY_BINA_CITY_ID.get(binaCityId));
    }
}
