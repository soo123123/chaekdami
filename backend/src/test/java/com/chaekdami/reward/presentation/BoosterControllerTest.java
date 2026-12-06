package com.chaekdami.reward.presentation;

import com.chaekdami.reward.application.BoosterService;
import com.chaekdami.reward.application.BoosterUseResult;
import com.chaekdami.reward.domain.RewardErrorCode;
import com.chaekdami.reward.domain.RewardException;
import com.chaekdami.user.application.CurrentUser;
import com.chaekdami.user.presentation.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 부스터 사용 요청 본문을 서비스에 그대로 넘기는지, 오류가 정한 코드로 나가는지 확인한다. (스펙 015)
 */
@ExtendWith(MockitoExtension.class)
class BoosterControllerTest {

    private static final Long USER_ID = 1L;

    @Mock
    private BoosterService boosterService;

    @Mock
    private CurrentUser currentUser;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        lenient().when(currentUser.requireId()).thenReturn(USER_ID);
        mockMvc = MockMvcBuilders.standaloneSetup(new BoosterController(boosterService, currentUser))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void 보유_개수를_서비스에_넘긴다() throws Exception {
        when(boosterService.use(USER_ID, 3)).thenReturn(new BoosterUseResult(1800, 2));

        mockMvc.perform(use("{\"ownedBoosters\": 3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.boosterRemainingSeconds").value(1800))
                .andExpect(jsonPath("$.remainingBoosters").value(2));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"ownedBoosters\": null}"})
    void 보유_개수가_없으면_비교하지_않도록_null_을_넘긴다(String body) throws Exception {
        mockMvc.perform(use(body)).andExpect(status().isOk());

        verify(boosterService).use(USER_ID, null);
    }

    @Test
    void 본문이_없으면_비교하지_않는다() throws Exception {
        mockMvc.perform(post("/api/rewards/boosters/use"))
                .andExpect(status().isOk());

        verify(boosterService).use(USER_ID, null);
    }

    @Test
    void 보유_개수가_다르면_409_REWARD_008() throws Exception {
        when(boosterService.use(any(), any()))
                .thenThrow(new RewardException(RewardErrorCode.BOOSTER_COUNT_CHANGED));

        mockMvc.perform(use("{\"ownedBoosters\": 3}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("REWARD_008"))
                .andExpect(jsonPath("$.message").value("부스터 보유 개수가 달라졌습니다. 개수를 확인해 주세요."));
    }

    @Test
    void 요청이_겹친_409_는_CONCURRENCY_001_로_구분된다() throws Exception {
        when(boosterService.use(any(), any()))
                .thenThrow(new RewardException(RewardErrorCode.CONCURRENT_REQUEST));

        mockMvc.perform(use("{\"ownedBoosters\": 3}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONCURRENCY_001"));
    }

    @Test
    void 서비스가_거절한_음수는_400_VALIDATION_ERROR() throws Exception {
        when(boosterService.use(USER_ID, -1))
                .thenThrow(new IllegalArgumentException("보유 개수는 0 이상이어야 합니다. (입력: -1)"));

        mockMvc.perform(use("{\"ownedBoosters\": -1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"\"many\"", "2.7", "2.0", "\"2\"", "1e1", "true", "3000000000"})
    void 보유_개수가_JSON_정수가_아니면_400_VALIDATION_ERROR(String ownedBoosters) throws Exception {
        mockMvc.perform(use("{\"ownedBoosters\": " + ownedBoosters + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        verifyNoInteractions(boosterService);
    }

    private MockHttpServletRequestBuilder use(String body) {
        return post("/api/rewards/boosters/use")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);
    }
}
