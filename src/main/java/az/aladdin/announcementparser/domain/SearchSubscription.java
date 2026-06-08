package az.aladdin.announcementparser.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "search_subscriptions")
public class SearchSubscription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private TelegramUser user;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 255)
    private String sources = "bina,tap,ev10,yeniemlak,emlak";

    @Column(length = 500)
    private String keywords;

    @Enumerated(EnumType.STRING)
    @Column(name = "property_type", length = 16)
    private PropertyType propertyType;

    @Column(name = "bina_category_id")
    private Integer binaCategoryId;

    @Column(name = "city_id")
    private Integer cityId;

    @Column(name = "city_name", length = 120)
    private String cityName;

    @Column(name = "area_sqm")
    private Integer areaSqm;

    @Column(name = "land_sot")
    private Integer landSot;

    @Column(name = "room_count")
    private Integer roomCount;

    @Column(name = "min_price")
    private Long minPrice;

    @Column(name = "max_price")
    private Long maxPrice;

    @Column(length = 120)
    private String city;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public Set<AnnouncementSource> sourceSet() {
        return Arrays.stream(sources.split(","))
                .map(String::trim)
                .map(AnnouncementSource::fromAlias)
                .flatMap(Optional::stream)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(AnnouncementSource.class)));
    }

    public List<String> keywordList() {
        if (keywords == null || keywords.isBlank()) {
            return Collections.emptyList();
        }
        return Arrays.stream(keywords.split("\\s+"))
                .map(String::trim)
                .filter(word -> !word.isBlank())
                .map(word -> word.toLowerCase(Locale.forLanguageTag("az")))
                .toList();
    }

    public boolean isPropertySearch() {
        return propertyType != null;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }
}
