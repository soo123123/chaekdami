package com.chaekdami.reward.application;

import com.chaekdami.reading.domain.ReadingSession;
import com.chaekdami.reward.infrastructure.ReadingSessionRewardRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 독서 완료 화면에서 받지 못한 독서 보상을 보상·D-day 조회 때 대신 지급한다. (스펙 023, ISSUE-LIMIT-4)
 * 지급은 완료 화면과 같은 ReadingSessionRewardService.grant 를 쓰므로 결과가 같고, 같은 세션은 한 번만 지급된다.
 * grant 가 세션마다 트랜잭션을 열기 때문에 이 서비스는 트랜잭션 밖에서, 조회 트랜잭션보다 먼저 호출한다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReadingRewardSettlementService {

    /** 이보다 오래전에 끝난 세션은 정산하지 않는다. 옛 세션이 한꺼번에 지급되지 않게 (R1.6) */
    static final Duration SETTLEMENT_PERIOD = Duration.ofDays(7);
    /** 끝난 지 이 시간이 안 된 세션은 완료 화면이 직접 받게 둔다 (R3.1) */
    static final Duration SETTLEMENT_DELAY = Duration.ofMinutes(10);
    /** 한 번 조회에서 정산하는 최대 세션 수. 남은 것은 다음 조회 때 (R1.7) */
    static final int MAX_SESSIONS_PER_REQUEST = 10;

    private final ReadingSessionRewardRepository readingSessionRewardRepository;
    private final ReadingSessionRewardService readingSessionRewardService;

    /**
     * 받지 않은 세션을 끝난 순서대로 정산한다. 한 세션이 실패하면 경고만 남기고 멈춘다.
     * 남은 세션은 받지 않은 채로 다음 조회 때 다시 정산하며, 호출한 조회는 실패하지 않는다. (R4.1)
     *
     * @return 이번에 정산한 세션 수
     */
    public int settle(Long userId) {
        LocalDateTime now = LocalDateTime.now();
        List<Long> sessionIds;
        try {
            sessionIds = readingSessionRewardRepository.findUnrewardedSessionIds(
                    userId,
                    ReadingSession.MIN_SECONDS,
                    now.minus(SETTLEMENT_PERIOD),
                    now.minus(SETTLEMENT_DELAY),
                    PageRequest.of(0, MAX_SESSIONS_PER_REQUEST));
        } catch (RuntimeException e) {
            log.warn("받지 않은 독서 보상 조회 실패, 다음 조회 때 다시 시도: userId={}, 원인={}", userId, e.toString());
            return 0;
        }

        int settled = 0;
        for (Long sessionId : sessionIds) {
            try {
                readingSessionRewardService.grant(userId, sessionId);
                settled++;
            } catch (RuntimeException e) {
                // 잠금 대기 초과는 다음 세션에서도 되풀이되기 쉬워 이번 조회에서는 더 시도하지 않는다.
                log.warn("독서 보상 정산 실패, 다음 조회 때 다시 시도: userId={}, readingSessionId={}, 원인={}",
                        userId, sessionId, e.toString());
                break;
            }
        }
        return settled;
    }
}
