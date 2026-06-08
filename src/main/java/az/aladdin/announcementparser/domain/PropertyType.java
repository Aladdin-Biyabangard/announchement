package az.aladdin.announcementparser.domain;

import java.util.Locale;
import java.util.Optional;

/** İstifadəçi seçimi: 1 = ev, 2 = torpaq */
public enum PropertyType {
    HOUSE(1, 5, "Ev / həyət evi"),
    LAND(2, 9, "Torpaq");

    private final int userChoice;
    private final int binaCategoryId;
    private final String label;

    PropertyType(int userChoice, int binaCategoryId, String label) {
        this.userChoice = userChoice;
        this.binaCategoryId = binaCategoryId;
        this.label = label;
    }

    public int userChoice() {
        return userChoice;
    }

    public int binaCategoryId() {
        return binaCategoryId;
    }

    public String label() {
        return label;
    }

    public static Optional<PropertyType> fromUserChoice(int choice) {
        for (PropertyType type : values()) {
            if (type.userChoice == choice) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }

    public static Optional<PropertyType> fromName(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        String normalized = raw.trim().toLowerCase(Locale.forLanguageTag("az"));
        return switch (normalized) {
            case "1", "ev", "evi" -> Optional.of(HOUSE);
            case "2", "torpaq", "torpaqi" -> Optional.of(LAND);
            default -> Optional.empty();
        };
    }
}
