package az.aladdin.announcementparser.repository;

import az.aladdin.announcementparser.domain.AppState;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppStateRepository extends JpaRepository<AppState, String> {
}
