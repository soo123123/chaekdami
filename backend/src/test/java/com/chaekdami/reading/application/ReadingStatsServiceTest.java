package com.chaekdami.reading.application;

import com.chaekdami.reading.domain.ReadingSession;
import com.chaekdami.reading.domain.ReadingStatus;
import com.chaekdami.reading.infrastructure.ReadingRecordRepository;
import com.chaekdami.reading.infrastructure.ReadingSessionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** 스펙 024: 기준 날짜(date)로 지난 기간 통계 */
@ExtendWith(MockitoExtension.class)
class ReadingStatsServiceTest {

    private static final Long USER_ID = 1L;

    @Mock
    private ReadingSessionRepository readingSessionRepository;
    @Mock
    private ReadingRecordRepository readingRecordRepository;
    @InjectMocks
    private ReadingStatsService service;

    private static ReadingSession session(LocalDateTime startedAt, int minutes, int startPage, int endPage) {
        ReadingSession session = mock(ReadingSession.class);
        lenient().when(session.getStartedAt()).thenReturn(startedAt);
        lenient().when(session.getDurationSeconds()).thenReturn(minutes * 60);
        lenient().when(session.getStartPage()).thenReturn(startPage);
        lenient().when(session.getEndPage()).thenReturn(endPage);
        return session;
    }

    private void givenSessions(ReadingSession... sessions) {
        when(readingSessionRepository.findAllByUserId(USER_ID)).thenReturn(List.of(sessions));
        when(readingRecordRepository.countDistinctBooksByUserIdAndStatus(USER_ID, ReadingStatus.COMPLETED)).thenReturn(2L);
    }

    private static int sum(List<ReadingStatsResult.Bucket> buckets) {
        return buckets.stream().mapToInt(ReadingStatsResult.Bucket::minutes).sum();
    }

    @Test
    void 날짜가_없으면_오늘이_속한_주_달_하루를_준다() {
        LocalDate today = LocalDate.now();
        givenSessions(
                session(today.atTime(10, 0), 30, 0, 10),
                session(today.minusWeeks(1).atTime(10, 0), 40, 10, 20));

        ReadingStatsResult result = service.stats(USER_ID, null);

        assertThat(sum(result.weekly())).isEqualTo(30);
        assertThat(sum(result.daily())).isEqualTo(30);
        // 기존 호출(stats(userId))도 같은 결과
        assertThat(service.stats(USER_ID)).isEqualTo(result);
    }

    @Test
    void 지난주_날짜를_주면_그_주의_월요일부터_일요일까지를_준다() {
        LocalDate lastMonday = LocalDate.now().with(DayOfWeek.MONDAY).minusWeeks(1);
        givenSessions(
                session(lastMonday.atTime(9, 0), 20, 0, 5),          // 지난주 월
                session(lastMonday.plusDays(6).atTime(21, 0), 15, 5, 9), // 지난주 일
                session(LocalDate.now().atTime(LocalTime.NOON), 50, 9, 30)); // 이번 주

        ReadingStatsResult result = service.stats(USER_ID, lastMonday.plusDays(3).toString());

        assertThat(result.weekly()).hasSize(7);
        assertThat(result.weekly().get(0)).isEqualTo(new ReadingStatsResult.Bucket("월", 20));
        assertThat(result.weekly().get(6)).isEqualTo(new ReadingStatsResult.Bucket("일", 15));
        assertThat(sum(result.weekly())).isEqualTo(35);
    }

    @Test
    void 지난달_날짜를_주면_그_달의_주별_시간을_준다() {
        LocalDate lastMonthFirst = LocalDate.now().withDayOfMonth(1).minusMonths(1);
        givenSessions(
                session(lastMonthFirst.atTime(8, 0), 25, 0, 5),                 // 1주
                session(lastMonthFirst.withDayOfMonth(lastMonthFirst.lengthOfMonth()).atTime(8, 0), 35, 5, 9), // 4주(말일)
                session(LocalDate.now().withDayOfMonth(1).atTime(8, 0), 60, 9, 20)); // 이번 달

        ReadingStatsResult result = service.stats(USER_ID, lastMonthFirst.toString());

        assertThat(result.monthly()).extracting(ReadingStatsResult.Bucket::minutes).containsExactly(25, 0, 0, 35);
    }

    @Test
    void 지난_날짜를_주면_그날_하루를_시간대별로_준다() {
        LocalDate day = LocalDate.now().minusDays(10);
        givenSessions(
                session(day.atTime(9, 30), 20, 0, 5),  // 08시 시작 구간 → 09시 칸
                session(day.atTime(20, 0), 10, 5, 8),  // 20시 시작 구간 → 21시 칸
                session(day.plusDays(1).atTime(9, 30), 45, 8, 20));

        ReadingStatsResult result = service.stats(USER_ID, day.toString());

        assertThat(result.daily()).extracting(ReadingStatsResult.Bucket::minutes).containsExactly(0, 20, 0, 0, 0, 10);
    }

    @Test
    void 날짜를_주어도_위쪽_합계는_전체_누적_값이다() {
        LocalDate today = LocalDate.now();
        givenSessions(
                session(today.atTime(10, 0), 30, 0, 10),
                session(today.minusMonths(2).atTime(10, 0), 40, 10, 30));

        ReadingStatsResult result = service.stats(USER_ID, today.minusMonths(2).toString());

        assertThat(result.totalMinutes()).isEqualTo(70);
        assertThat(result.totalPages()).isEqualTo(30);
        assertThat(result.readingDays()).isEqualTo(2);
        assertThat(result.completedBooks()).isEqualTo(2);
    }

    @Test
    void 날짜_형식이_틀리면_예외가_난다() {
        assertThatThrownBy(() -> service.stats(USER_ID, "2026/12/01"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("날짜 형식이 올바르지 않습니다.");
        verifyNoInteractions(readingSessionRepository);
    }

    @Test
    void 미래_날짜면_예외가_난다() {
        String tomorrow = LocalDate.now().plusDays(1).toString();

        assertThatThrownBy(() -> service.stats(USER_ID, tomorrow))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("미래 날짜의 통계는 볼 수 없습니다.");
        verifyNoInteractions(readingSessionRepository);
    }
}
