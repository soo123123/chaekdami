package com.chaekdami.dday.application.port;

/**
 * D-day 조회 전에 받지 못한 독서 보상을 정산한다. 지급은 보상을 가진 reward 도메인이 한다. (스펙 023)
 * 그 세션의 날짜가 "읽음"으로 먼저 기록돼, 이어지는 방어권 정산이 실제로 읽은 날에 방어권을 쓰지 않는다.
 */
public interface ReadingRewardSettler {

    /**
     * 트랜잭션 밖에서 호출한다. 실패해도 예외를 던지지 않는다.
     */
    void settle(Long userId);
}
