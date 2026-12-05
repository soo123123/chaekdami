package com.chaekdami.reward.application;

import com.chaekdami.reading.domain.ReadingSession;
import com.chaekdami.reward.domain.RewardErrorCode;
import com.chaekdami.reward.domain.RewardException;
import com.chaekdami.reward.infrastructure.ReadingSessionRewardRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.domain.Pageable;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 받지 않은 독서 보상 정산의 대상 조건과 실패 처리 (스펙 023)
 */
@ExtendWith(MockitoExtension.class)
class ReadingRewardSettlementServiceTest {

    private static final Long USER_ID = 1L;

    @Mock
    private ReadingSessionRewardRepository readingSessionRewardRepository;
    @Mock
    private ReadingSessionRewardService readingSessionRewardService;
    @InjectMocks
    private ReadingRewardSettlementService service;

    @Test
    void 끝난_지_10분에서_7일_사이의_3분_이상_세션을_최대_10개_조회한다() {
        when(readingSessionRewardRepository.findUnrewardedSessionIds(
                eq(USER_ID), anyInt(), any(), any(), any())).thenReturn(List.of());
        LocalDateTime before = LocalDateTime.now();

        service.settle(USER_ID);

        ArgumentCaptor<LocalDateTime> from = ArgumentCaptor.forClass(LocalDateTime.class);
        ArgumentCaptor<LocalDateTime> to = ArgumentCaptor.forClass(LocalDateTime.class);
        ArgumentCaptor<Pageable> page = ArgumentCaptor.forClass(Pageable.class);
        verify(readingSessionRewardRepository).findUnrewardedSessionIds(
                eq(USER_ID), eq(ReadingSession.MIN_SECONDS), from.capture(), to.capture(), page.capture());
        assertThat(from.getValue()).isCloseTo(before.minusDays(7), within(Duration.ofSeconds(5)));
        assertThat(to.getValue()).isCloseTo(before.minusMinutes(10), within(Duration.ofSeconds(5)));
        assertThat(page.getValue().getPageNumber()).isZero();
        assertThat(page.getValue().getPageSize()).isEqualTo(10);
    }

    @Test
    void 조회한_순서대로_세션마다_완료_화면과_같은_지급을_한다() {
        when(readingSessionRewardRepository.findUnrewardedSessionIds(
                eq(USER_ID), anyInt(), any(), any(), any())).thenReturn(List.of(3L, 1L, 2L));

        int settled = service.settle(USER_ID);

        assertThat(settled).isEqualTo(3);
        InOrder order = inOrder(readingSessionRewardService);
        order.verify(readingSessionRewardService).grant(USER_ID, 3L);
        order.verify(readingSessionRewardService).grant(USER_ID, 1L);
        order.verify(readingSessionRewardService).grant(USER_ID, 2L);
    }

    @Test
    void 받지_않은_세션이_없으면_아무것도_지급하지_않는다() {
        when(readingSessionRewardRepository.findUnrewardedSessionIds(
                eq(USER_ID), anyInt(), any(), any(), any())).thenReturn(List.of());

        assertThat(service.settle(USER_ID)).isZero();
        verify(readingSessionRewardService, never()).grant(anyLong(), anyLong());
    }

    @Test
    void 한_세션이_실패하면_예외_없이_멈추고_남은_세션은_다음_조회로_넘긴다() {
        when(readingSessionRewardRepository.findUnrewardedSessionIds(
                eq(USER_ID), anyInt(), any(), any(), any())).thenReturn(List.of(1L, 2L, 3L));
        when(readingSessionRewardService.grant(eq(USER_ID), anyLong())).thenAnswer(invocation -> {
            if (invocation.getArgument(1, Long.class) == 2L) {
                throw new RewardException(RewardErrorCode.CONCURRENT_REQUEST);   // 잠금 대기 초과
            }
            return null;
        });

        int settled = service.settle(USER_ID);

        assertThat(settled).isEqualTo(1);
        verify(readingSessionRewardService).grant(USER_ID, 1L);
        verify(readingSessionRewardService, never()).grant(USER_ID, 3L);
    }

    @Test
    void 대상_조회가_실패해도_예외를_던지지_않는다() {
        when(readingSessionRewardRepository.findUnrewardedSessionIds(
                eq(USER_ID), anyInt(), any(), any(), any()))
                .thenThrow(new DataAccessResourceFailureException("DB 오류"));

        assertThat(service.settle(USER_ID)).isZero();
        verify(readingSessionRewardService, never()).grant(anyLong(), anyLong());
    }
}
