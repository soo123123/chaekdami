package com.chaekdami.reward.infrastructure;

import com.chaekdami.dday.application.DdayCalendarService;
import com.chaekdami.dday.domain.DdayRecordStatus;
import com.chaekdami.reward.application.port.DdayCalendar;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

/**
 * dday 도메인의 달력을 reward 의 port 로 연결한다. dday 는 고치지 않고 부르기만 한다. (TODO-19)
 */
@Component
@RequiredArgsConstructor
public class RewardDdayCalendar implements DdayCalendar {

    private final DdayCalendarService ddayCalendarService;

    @Override
    public List<Day> days(Long userId) {
        return ddayCalendarService.findAll(userId).stream()
                .map(record -> new Day(record.getRecordDate(), record.getStatus() == DdayRecordStatus.READ))
                .toList();
    }

    @Override
    public boolean isProtected(Long userId, LocalDate date) {
        return ddayCalendarService.isProtected(userId, date);
    }

    @Override
    public void markProtected(Long userId, LocalDate date) {
        ddayCalendarService.markProtected(userId, date);
    }

    @Override
    public void markRead(Long userId, LocalDate date) {
        ddayCalendarService.markRead(userId, date);
    }
}
