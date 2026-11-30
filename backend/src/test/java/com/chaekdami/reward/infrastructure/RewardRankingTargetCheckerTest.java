package com.chaekdami.reward.infrastructure;

import com.chaekdami.user.domain.Role;
import com.chaekdami.user.domain.User;
import com.chaekdami.user.infrastructure.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RewardRankingTargetCheckerTest {

    private static final Long USER_ID = 7L;
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 30, 12, 0);

    @Mock
    private UserRepository userRepository;
    @InjectMocks
    private RewardRankingTargetChecker checker;

    @Test
    void 일반_회원은_랭킹_대상이다() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user(Role.USER)));

        assertThat(checker.isTarget(USER_ID, NOW)).isTrue();
    }

    @Test
    void 관리자는_랭킹_대상이_아니다() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user(Role.ADMIN)));

        assertThat(checker.isTarget(USER_ID, NOW)).isFalse();
    }

    @Test
    void 정지_중인_회원은_랭킹_대상이_아니다() {
        User user = user(Role.USER);
        user.suspend("신고", NOW.plusDays(3), 1L, NOW.minusDays(1));
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));

        assertThat(checker.isTarget(USER_ID, NOW)).isFalse();
    }

    @Test
    void 무기한_정지된_회원은_랭킹_대상이_아니다() {
        User user = user(Role.USER);
        user.suspend("신고", null, 1L, NOW.minusDays(1));
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));

        assertThat(checker.isTarget(USER_ID, NOW)).isFalse();
    }

    @Test
    void 정지_기간이_끝난_회원은_다시_랭킹_대상이다() {
        User user = user(Role.USER);
        user.suspend("신고", NOW.minusMinutes(1), 1L, NOW.minusDays(3));
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));

        assertThat(checker.isTarget(USER_ID, NOW)).isTrue();
    }

    @Test
    void 없는_회원은_랭킹_대상이_아니다() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThat(checker.isTarget(USER_ID, NOW)).isFalse();
    }

    private User user(Role role) {
        return User.builder()
                .email("reader@example.com")
                .passwordHash("hash")
                .nickname("독자")
                .role(role)
                .build();
    }
}
