package az.aladdin.announcementparser.service;

import az.aladdin.announcementparser.domain.ConversationState;
import az.aladdin.announcementparser.domain.SearchDraft;
import az.aladdin.announcementparser.domain.TelegramUser;
import az.aladdin.announcementparser.domain.UserConversationSession;
import az.aladdin.announcementparser.repository.UserConversationSessionRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConversationSessionService {

    private final UserConversationSessionRepository sessionRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ConversationSessionService(UserConversationSessionRepository sessionRepository) {
        this.sessionRepository = sessionRepository;
    }

    @Transactional(readOnly = true)
    public Optional<UserConversationSession> findByChatId(Long chatId) {
        return sessionRepository.findByChatId(chatId);
    }

    @Transactional(readOnly = true)
    public boolean isInFlow(Long chatId) {
        return sessionRepository
                .findByChatId(chatId)
                .map(session -> session.getState() != ConversationState.IDLE)
                .orElse(false);
    }

    @Transactional
    public UserConversationSession startFlow(TelegramUser user, Long chatId) {
        UserConversationSession session = sessionRepository.findByChatId(chatId).orElseGet(UserConversationSession::new);
        session.setChatId(chatId);
        session.setUser(user);
        session.setState(ConversationState.CHOOSE_PROPERTY_TYPE);
        session.setDraftJson(writeDraft(new SearchDraft()));
        return sessionRepository.save(session);
    }

    @Transactional
    public UserConversationSession update(Long chatId, ConversationState state, SearchDraft draft) {
        UserConversationSession session = sessionRepository
                .findByChatId(chatId)
                .orElseThrow(() -> new IllegalStateException("Sessiya tapılmadı"));
        session.setState(state);
        session.setDraftJson(writeDraft(draft));
        return sessionRepository.save(session);
    }

    @Transactional
    public void clear(Long chatId) {
        sessionRepository.findByChatId(chatId).ifPresent(sessionRepository::delete);
    }

    public SearchDraft readDraft(UserConversationSession session) {
        try {
            return objectMapper.readValue(session.getDraftJson(), SearchDraft.class);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Draft oxunmadı", ex);
        }
    }

    private String writeDraft(SearchDraft draft) {
        try {
            return objectMapper.writeValueAsString(draft);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Draft yazılmadı", ex);
        }
    }
}
