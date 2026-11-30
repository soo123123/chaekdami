package com.chaekdami.reward.application.port;

import java.time.LocalDate;
import java.util.List;

/**
 * 연속 독서와 방어권 처리에 쓰는 D-day 달력. 달력은 dday 도메인이 가진다. (TODO-19)
 */
public interface DdayCalendar {

    /**
     * 사용자의 달력 기록을 날짜 순으로 돌려준다.
     */
    List<Day> days(Long userId);

    /**
     * date 가 "방어"로 기록돼 있으면 true
     */
    boolean isProtected(Long userId, LocalDate date);

    /**
     * 기록이 없는 date 를 "방어"로 기록한다. (방어권 자동 차감)
     */
    void markProtected(Long userId, LocalDate date);

    /**
     * date 를 "읽음"으로 기록한다. "방어"였으면 "읽음"으로 바꾼다. (독서 완료 보상)
     */
    void markRead(Long userId, LocalDate date);

    /**
     * @param read 읽은 날이면 true, 방어한 날이면 false
     */
    record Day(LocalDate date, boolean read) {
    }
}
