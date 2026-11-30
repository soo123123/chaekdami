package com.chaekdami.dday.infrastructure;

import com.chaekdami.dday.application.port.StreakReader;
import com.chaekdami.reward.application.StreakService;
import com.chaekdami.reward.domain.StreakCalculator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * reward 의 연속 독서 처리(StreakService)를 dday 의 port 로 연결한다. reward 는 고치지 않고 부르기만 한다. (TODO-19)
 */
@Component
@RequiredArgsConstructor
public class DdayStreakReader implements StreakReader {

    private final StreakService streakService;

    @Override
    public void settleBefore(Long userId, LocalDate date) {
        streakService.settleBefore(userId, date);
    }

    @Override
    public Summary summarize(Long userId, LocalDate today) {
        StreakCalculator.Summary summary = streakService.summarize(userId, today);
        return new Summary(summary.currentStreak(), summary.longestStreak());
    }
}
