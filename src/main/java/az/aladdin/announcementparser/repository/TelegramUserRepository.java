package az.aladdin.announcementparser.repository;

import az.aladdin.announcementparser.domain.TelegramUser;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TelegramUserRepository extends JpaRepository<TelegramUser, Long> {

    Optional<TelegramUser> findByChatId(Long chatId);
}
