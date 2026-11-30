package com.chaekdami.reward.infrastructure;

import com.chaekdami.reading.domain.ReadingSession;
import com.chaekdami.reading.infrastructure.ReadingSessionRepository;
import com.chaekdami.reward.application.port.ReadingSessionReader.Session;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReadingSessionRepositoryReaderTest {

    private static final Long USER_ID = 7L;
    private static final Long SESSION_ID = 30L;
    private static final LocalDateTime ENDED_AT = LocalDateTime.of(2026, 11, 30, 21, 15);

    @Mock
    private ReadingSessionRepository readingSessionRepository;
    @InjectMocks
    private ReadingSessionRepositoryReader reader;

    @Test
    void 내_세션이면_시간_쪽수_종료_시각을_그대로_옮긴다() {
        ReadingSession session = session(USER_ID);
        when(readingSessionRepository.findById(SESSION_ID)).thenReturn(Optional.of(session));

        Optional<Session> found = reader.findOwnSession(USER_ID, SESSION_ID);

        assertThat(found).contains(new Session(SESSION_ID, 1800, 10, 45, ENDED_AT));
    }

    @Test
    void 다른_사람의_세션이면_비어_있다() {
        ReadingSession session = session(99L);
        when(readingSessionRepository.findById(SESSION_ID)).thenReturn(Optional.of(session));

        assertThat(reader.findOwnSession(USER_ID, SESSION_ID)).isEmpty();
    }

    @Test
    void 없는_세션이면_비어_있다() {
        when(readingSessionRepository.findById(SESSION_ID)).thenReturn(Optional.empty());

        assertThat(reader.findOwnSession(USER_ID, SESSION_ID)).isEmpty();
    }

    private ReadingSession session(Long ownerId) {
        ReadingSession session = mock(ReadingSession.class);
        when(session.getUserId()).thenReturn(ownerId);
        lenient().when(session.getId()).thenReturn(SESSION_ID);
        lenient().when(session.getDurationSeconds()).thenReturn(1800);
        lenient().when(session.getStartPage()).thenReturn(10);
        lenient().when(session.getEndPage()).thenReturn(45);
        lenient().when(session.getEndedAt()).thenReturn(ENDED_AT);
        return session;
    }
}
