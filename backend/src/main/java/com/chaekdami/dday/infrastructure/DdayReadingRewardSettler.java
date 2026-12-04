package com.chaekdami.dday.infrastructure;

import com.chaekdami.dday.application.port.ReadingRewardSettler;
import com.chaekdami.reward.application.ReadingRewardSettlementService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * reward 의 독서 보상 정산(ReadingRewardSettlementService)을 dday 의 port 로 연결한다. (스펙 023, DdayStreakReader 와 같은 방식)
 */
@Component
@RequiredArgsConstructor
public class DdayReadingRewardSettler implements ReadingRewardSettler {

    private final ReadingRewardSettlementService readingRewardSettlementService;

    @Override
    public void settle(Long userId) {
        readingRewardSettlementService.settle(userId);
    }
}
