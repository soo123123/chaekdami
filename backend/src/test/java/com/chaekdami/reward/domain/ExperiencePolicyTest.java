package com.chaekdami.reward.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ExperiencePolicyTest {

    @ParameterizedTest(name = "{0}초, {1}~{2}쪽 -> {3} EXP")
    @CsvSource({
            "29, 0, 0, 0",     // 30초 미만은 버림
            "30, 0, 0, 1",     // 30초 이상은 1분으로 반올림
            "89, 0, 0, 1",
            "90, 0, 0, 2",
            "60, 0, 2, 1",     // 나머지 2쪽 이하는 버림
            "60, 0, 3, 2",     // 나머지 3쪽 이상은 +1
            "1800, 10, 22, 32",
            "1800, 10, 23, 33"
    })
    void 독서_경험치_반올림(int seconds, int startPage, int endPage, int expected) {
        assertThat(ExperiencePolicy.readingExperience(seconds, startPage, endPage)).isEqualTo(expected);
    }

    @ParameterizedTest(name = "{0}초 -> {1}분")
    @CsvSource({"0, 0", "29, 0", "30, 1", "89, 1", "90, 2", "1800, 30"})
    void 독서_분은_30초_이상이면_1분으로_반올림(int seconds, int expected) {
        assertThat(ExperiencePolicy.readingMinutes(seconds)).isEqualTo(expected);
    }

    @ParameterizedTest(name = "{0}초, {1}쪽 -> {2} EXP")
    @CsvSource({
            "1540, 12, 28",     // 상한(128쪽) 안이면 그대로
            "1800, 150, 60",    // 정확히 분당 5쪽
            "1800, 151, 60",    // 1쪽 넘음 -> 150쪽까지만
            "1800, 300, 60",    // 2배 부풀림 -> 150쪽까지만
            "180, 5000, 6",     // 3분에 5,000쪽 -> 15쪽까지만
            "210, 100, 7",      // 3분 30초 -> 12초당 1쪽, 17쪽까지만
            "7200, 5000, 240",  // 2시간 최대치 = 시간 120 + 쪽수 120
            "0, 3, 0"           // 독서 시간이 없으면 쪽수 경험치도 없음
    })
    void 쪽수_경험치는_독서_시간_1분당_5쪽까지만_센다(int seconds, int readPages, int expected) {
        assertThat(ExperiencePolicy.readingExperience(seconds, 10, 10 + readPages)).isEqualTo(expected);
    }

    @Test
    void 부스터는_줄어든_독서_경험치에_비율만큼_붙는다() {
        int experience = ExperiencePolicy.readingExperience(1800, 0, 300);   // 300쪽 중 150쪽만 인정 -> 60

        assertThat(ExperiencePolicy.boostedExperience(experience, 900, 1800)).isEqualTo(90);
    }

    @Test
    void 독서_시간_전체에_적용되면_경험치가_2배() {
        assertThat(ExperiencePolicy.boostedExperience(33, 1800, 1800)).isEqualTo(66);
    }

    @ParameterizedTest(name = "{0} EXP, {2}초 중 {1}초 적용 -> {3} EXP")
    @CsvSource({
            "60, 1200, 3600, 80",   // 1/3 적용
            "60, 3600, 3600, 120",  // 전체 적용
            "60, 5000, 3600, 120",  // 독서 시간보다 길게 겹쳐도 전체 적용까지만
            "60, 0, 3600, 60",      // 적용 안 됨
            "33, 900, 1800, 50",    // 33 + 16.5 -> 반올림 17
            "0, 600, 600, 0",       // 경험치가 0이면 0
            "10, 100, 0, 10"        // 독서 시간 0초면 기본 경험치
    })
    void 부스터는_적용된_시간_비율만큼_2배(int experience, long boostedSeconds, int durationSeconds, int expected) {
        assertThat(ExperiencePolicy.boostedExperience(experience, boostedSeconds, durationSeconds)).isEqualTo(expected);
    }

    @Test
    void 잘못된_입력은_거부한다() {
        assertThatThrownBy(() -> ExperiencePolicy.readingExperience(-1, 0, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ExperiencePolicy.readingExperience(60, 10, 9))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
