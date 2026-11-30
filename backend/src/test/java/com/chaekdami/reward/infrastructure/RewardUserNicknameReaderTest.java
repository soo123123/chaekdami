package com.chaekdami.reward.infrastructure;

import com.chaekdami.user.domain.Role;
import com.chaekdami.user.domain.User;
import com.chaekdami.user.infrastructure.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RewardUserNicknameReaderTest {

    @Mock
    private UserRepository userRepository;
    @InjectMocks
    private RewardUserNicknameReader reader;

    @Test
    void id_목록으로_닉네임을_가져오고_없는_회원은_빠진다() {
        List<Long> ids = List.of(1L, 2L, 3L);
        when(userRepository.findAllById(ids)).thenReturn(List.of(user(1L, "하나"), user(2L, "둘")));

        Map<Long, String> nicknames = reader.findNicknames(ids);

        assertThat(nicknames).containsExactlyInAnyOrderEntriesOf(Map.of(1L, "하나", 2L, "둘"));
    }

    @Test
    void 빈_목록이면_DB를_부르지_않고_빈_결과를_준다() {
        assertThat(reader.findNicknames(List.of())).isEmpty();

        verifyNoInteractions(userRepository);
    }

    private User user(Long id, String nickname) {
        User user = User.builder()
                .email(id + "@example.com")
                .passwordHash("hash")
                .nickname(nickname)
                .role(Role.USER)
                .build();
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }
}
