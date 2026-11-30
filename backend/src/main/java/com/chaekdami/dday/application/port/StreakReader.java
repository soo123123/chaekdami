package com.chaekdami.dday.application.port;

import java.time.LocalDate;

/**
 * 방어권 자동 정산과 연속 일수. 계산은 방어권을 가진 reward 도메인이 한다. (TODO-19)
 */
public interface StreakReader {

    /**
     * date 전날까지 놓친 날을 방어권으로 막는다.
     */
    void settleBefore(Long userId, LocalDate date);

    /**
     * today 기준 현재 연속 일수와 최고 연속 일수
     */
    Summary summarize(Long userId, LocalDate today);

    record Summary(int currentStreak, int longestStreak) {
    }
}
