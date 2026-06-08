package az.aladdin.announcementparser.telegram;

import az.aladdin.announcementparser.domain.AppState;
import az.aladdin.announcementparser.repository.AppStateRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class TelegramUpdateOffsetStore {

    private static final String KEY = "telegram.update.offset";

    private final AppStateRepository appStateRepository;

    public TelegramUpdateOffsetStore(AppStateRepository appStateRepository) {
        this.appStateRepository = appStateRepository;
    }

    @Transactional(readOnly = true)
    public long currentOffset() {
        return appStateRepository.findById(KEY).map(state -> Long.parseLong(state.getValue())).orElse(0L);
    }

    @Transactional
    public void saveOffset(long offset) {
        AppState state = appStateRepository.findById(KEY).orElseGet(AppState::new);
        state.setKey(KEY);
        state.setValue(Long.toString(offset));
        appStateRepository.save(state);
    }
}
