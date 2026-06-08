package az.aladdin.announcementparser.repository;

import az.aladdin.announcementparser.domain.UserConversationSession;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserConversationSessionRepository extends JpaRepository<UserConversationSession, Long> {

    Optional<UserConversationSession> findByChatId(Long chatId);
}
