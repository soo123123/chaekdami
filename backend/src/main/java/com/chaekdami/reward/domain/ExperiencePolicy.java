package com.chaekdami.reward.domain;

import java.time.Duration;

/**
 * 독서 세션 완료 시 지급하는 기본 경험치 규칙
 * - 1분당 1 EXP (30초 이상이면 1분으로 반올림)
 * - 5쪽당 1 EXP (나머지 3쪽 이상이면 1 EXP 추가)
 * - 쪽수는 독서 시간 1분당 5쪽(12초당 1쪽, 내림)까지만 센다. 쪽수를 부풀려 경험치를 받지 못하게 (스펙 021, ISSUE-SEC-3)
 */
public final class ExperiencePolicy {

    private static final int SECONDS_PER_EXPERIENCE = 60;
    private static final int PAGES_PER_EXPERIENCE = 5;
    /** 쪽수 경험치에 세는 독서 시간 1분당 최대 쪽수. 저장은 막지 않고 경험치 계산에서만 쓴다. */
    public static final int MAX_PAGES_PER_MINUTE = 5;
    /** 경험치 부스터 버프 적용 중 독서 경험치 배율. user_buffs 에 배율 컬럼이 없어 고정값으로 둔다. */
    private static final int BOOSTER_MULTIPLIER = 2;
    /** 경험치 부스터 1개의 효과 시간. 적용 중에 또 쓰면 이만큼 연장된다. */
    public static final Duration BOOSTER_DURATION = Duration.ofMinutes(30);
    /** 책 사진으로 인증된 독서 세션의 추가 경험치. 재화는 주지 않고, 부스터도 적용하지 않는다. */
    public static final int PHOTO_CERTIFICATION_EXPERIENCE = 20;

    private ExperiencePolicy() {
    }

    /**
     * @param durationSeconds 검증된 독서 시간(초)
     * @param startPage       세션 시작 페이지
     * @param endPage         세션에서 읽은 마지막 페이지 (읽은 쪽 수 = endPage - startPage).
     *                        쪽수 경험치에는 독서 시간 1분당 MAX_PAGES_PER_MINUTE 쪽까지만 센다
     */
    public static int readingExperience(int durationSeconds, int startPage, int endPage) {
        if (durationSeconds < 0) {
            throw new IllegalArgumentException("독서 시간은 0 이상이어야 합니다. (입력: " + durationSeconds + ")");
        }
        if (endPage < startPage) {
            throw new IllegalArgumentException("종료 페이지는 시작 페이지보다 작을 수 없습니다. (시작: " + startPage + ", 종료: " + endPage + ")");
        }
        int readPages = endPage - startPage;
        int countedPages = (int) Math.min(readPages, (long) durationSeconds * MAX_PAGES_PER_MINUTE / SECONDS_PER_EXPERIENCE);
        return readingMinutes(durationSeconds) + roundDivide(countedPages, PAGES_PER_EXPERIENCE);
    }

    /**
     * 독서 시간(초)을 분으로 바꾼다. 30초 이상이면 1분으로 반올림한다.
     * 시간 경험치와 퀘스트의 독서 분 진행도가 같은 규칙을 쓴다.
     */
    public static int readingMinutes(int durationSeconds) {
        return roundDivide(durationSeconds, SECONDS_PER_EXPERIENCE);
    }

    /**
     * 독서 시간 중 일부에만 부스터가 적용됐을 때의 독서 경험치.
     * 적용된 시간 비율만큼만 배율을 준다. (반올림)
     * 예: 60 EXP, 3600초 중 1200초 적용 -> 60 + 20 = 80
     *
     * @param boostedSeconds  독서 시간 중 부스터가 적용된 시간(초). durationSeconds 를 넘으면 전체 적용으로 본다
     * @param durationSeconds 독서 시간(초). 0 이하면 boostedSeconds 와 관계없이 기본 경험치
     */
    public static int boostedExperience(int experience, long boostedSeconds, int durationSeconds) {
        if (experience <= 0 || durationSeconds <= 0 || boostedSeconds <= 0) {
            return experience;
        }
        long applied = Math.min(boostedSeconds, durationSeconds);
        long extra = (long) experience * (BOOSTER_MULTIPLIER - 1) * applied;
        return experience + (int) ((extra + durationSeconds / 2) / durationSeconds);
    }

    /** 0 이상 정수의 Math.round(value / divisor) 와 같은 반올림 나눗셈 */
    private static int roundDivide(int value, int divisor) {
        return (value + divisor / 2) / divisor;
    }
}
