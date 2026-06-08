package az.aladdin.announcementparser.repository;

import az.aladdin.announcementparser.domain.SearchSubscription;
import az.aladdin.announcementparser.domain.TelegramUser;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SearchSubscriptionRepository extends JpaRepository<SearchSubscription, Long> {

    List<SearchSubscription> findByUserOrderByCreatedAtDesc(TelegramUser user);

    @EntityGraph(attributePaths = "user")
    List<SearchSubscription> findByActiveTrue();

    @Query("SELECT s FROM SearchSubscription s JOIN FETCH s.user WHERE s.id = :id")
    Optional<SearchSubscription> findByIdWithUser(@Param("id") Long id);
}
