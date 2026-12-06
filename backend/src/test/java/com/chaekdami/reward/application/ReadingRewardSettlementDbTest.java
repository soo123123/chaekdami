package com.chaekdami.reward.application;

import com.chaekdami.dday.application.DdayCalendarService;
import com.chaekdami.dday.domain.DdayRecord;
import com.chaekdami.dday.domain.DdayRecordStatus;
import com.chaekdami.dday.presentation.DdayController;
import com.chaekdami.reward.presentation.RewardController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 받지 않은 독서 보상 정산을 실제 조회·지급으로 확인한다. (스펙 023)
 * H2(메모리)를 쓰므로 팀 DB에 연결하지 않고, PostgreSQL 전용 동작은 확인하지 않는다.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:rewardsettlement;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.properties.hibernate.show_sql=false",
        "jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "MAIL_PASSWORD=test", "reading.ocr.provider=mock"})
class ReadingRewardSettlementDbTest {

    @Autowired
    private ReadingRewardSettlementService settlementService;
    @Autowired
    private ReadingSessionRewardService readingSessionRewardService;
    @Autowired
    private RewardController rewardController;
    @Autowired
    private DdayController ddayController;
    @Autowired
    private DdayCalendarService ddayCalendarService;
    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void allowSessionsWithoutRecord() {
        jdbc.execute("set referential_integrity false");   // 세션의 독서 기록·회원 없이 보상만 확인한다
    }

    @Test
    void 받지_않은_세션을_완료_화면과_같이_지급하고_읽은_날을_기록한다() {
        long userId = 301L;
        LocalDateTime endedAt = LocalDateTime.now().minusHours(1);
        long sessionId = session(userId, endedAt, 1800);

        int settled = settlementService.settle(userId);

        assertThat(settled).isEqualTo(1);
        assertThat(rewardRows(userId)).containsExactly(sessionId);
        assertThat(readingExperience(userId, sessionId)).isEqualTo(30);
        assertThat(days(userId)).containsEntry(endedAt.toLocalDate(), DdayRecordStatus.READ);
    }

    @Test
    void 짧은_세션_7일_넘은_세션_끝난_지_10분이_안_된_세션은_정산하지_않는다() {
        long userId = 302L;
        session(userId, LocalDateTime.now().minusHours(1), 179);          // 3분 미만 (R1.3)
        session(userId, LocalDateTime.now().minusDays(7).minusMinutes(1), 1800);   // 7일 넘음 (R1.6)
        session(userId, LocalDateTime.now().minusMinutes(9), 1800);      // 끝난 지 10분 안 됨 (R3.1)

        assertThat(settlementService.settle(userId)).isZero();
        assertThat(rewardRows(userId)).isEmpty();
    }

    @Test
    void 이미_받은_세션은_다시_지급하지_않는다() {
        long userId = 303L;
        long sessionId = session(userId, LocalDateTime.now().minusHours(2), 600);
        readingSessionRewardService.grant(userId, sessionId);   // 완료 화면에서 받음

        assertThat(settlementService.settle(userId)).isZero();
        assertThat(readingCompleteCount(userId, sessionId)).isEqualTo(1);
    }

    @Test
    void 열두_개면_끝난_순서대로_10개를_정산하고_나머지는_다음_조회에서_정산한다() {
        long userId = 304L;
        List<Long> sessionIds = new ArrayList<>();
        LocalDateTime oldest = LocalDateTime.now().minusDays(3);
        for (int i = 0; i < 12; i++) {
            sessionIds.add(session(userId, oldest.plusHours(i), 300));
        }

        assertThat(settlementService.settle(userId)).isEqualTo(10);
        assertThat(rewardRows(userId)).containsExactlyElementsOf(sessionIds.subList(0, 10));

        assertThat(settlementService.settle(userId)).isEqualTo(2);
        assertThat(rewardRows(userId)).containsExactlyElementsOf(sessionIds);
    }

    @Test
    void 정산된_세션을_완료_화면에서_열면_같은_내역을_이미_받은_보상으로_준다() {
        long userId = 305L;
        long sessionId = session(userId, LocalDateTime.now().minusHours(1), 1200);
        settlementService.settle(userId);

        ReadingSessionRewardResult revisit = readingSessionRewardService.grant(userId, sessionId);

        assertThat(revisit.baseGranted()).isFalse();
        assertThat(revisit.reading().experience()).isEqualTo(20);
        assertThat(readingCompleteCount(userId, sessionId)).isEqualTo(1);
    }

    @Test
    void 정산과_완료_화면_요청이_동시에_와도_한_번만_지급한다() throws Exception {
        long userId = 306L;
        long sessionId = session(userId, LocalDateTime.now().minusHours(1), 900);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            CountDownLatch start = new CountDownLatch(1);
            Future<?> settle = executor.submit(() -> {
                start.await();
                return settlementService.settle(userId);
            });
            Future<?> complete = executor.submit(() -> {
                start.await();
                return readingSessionRewardService.grant(userId, sessionId);
            });
            start.countDown();
            settle.get(10, TimeUnit.SECONDS);
            complete.get(10, TimeUnit.SECONDS);
        } finally {
            executor.shutdownNow();
        }

        assertThat(readingCompleteCount(userId, sessionId)).isEqualTo(1);
        assertThat(rewardRows(userId)).containsExactly(sessionId);
    }

    @Test
    void 보상_조회는_어제_받지_못한_세션을_먼저_정산해_어제에_방어권을_쓰지_않는다() {
        long userId = 307L;
        assertShieldNotUsedForYesterday(userId, asUser(userId, rewardController::status));
    }

    @Test
    void D_day_조회도_어제_받지_못한_세션을_먼저_정산해_어제에_방어권을_쓰지_않는다() {
        long userId = 308L;
        assertShieldNotUsedForYesterday(userId, asUser(userId, ddayController::get));
    }

    /** 컨트롤러는 로그인한 사용자를 보안 컨텍스트에서 읽는다 (TODO-16). */
    private static Runnable asUser(long userId, Runnable query) {
        return () -> {
            SecurityContextHolder.getContext().setAuthentication(
                    new UsernamePasswordAuthenticationToken(userId, null, List.of()));
            try {
                query.run();
            } finally {
                SecurityContextHolder.clearContext();
            }
        };
    }

    private void assertShieldNotUsedForYesterday(long userId, Runnable query) {
        LocalDate today = LocalDate.now();
        ddayCalendarService.markRead(userId, today.minusDays(2));
        session(userId, today.minusDays(1).atTime(12, 0), 1800);   // 어제 읽었지만 완료 화면을 보지 못함
        Long shieldItemId = jdbc.queryForObject(
                "select id from shop_items where type = 'SHIELD' order by id limit 1", Long.class);
        jdbc.update("insert into user_items (user_id, shop_item_id, quantity, created_at, updated_at)"
                + " values (?, ?, 1, current_timestamp, current_timestamp)", userId, shieldItemId);

        query.run();

        assertThat(days(userId)).containsEntry(today.minusDays(1), DdayRecordStatus.READ)
                .doesNotContainValue(DdayRecordStatus.PROTECTED);
        assertThat(jdbc.queryForObject("select sum(quantity) from user_items where user_id = ?",
                Integer.class, userId)).isEqualTo(1);
        // 방어권 정산보다 정산이 먼저라 썼다가 돌려받는 일(환불)도 없다
        assertThat(jdbc.queryForObject("select is_shield_refunded from reading_session_rewards where user_id = ?",
                Boolean.class, userId)).isFalse();
    }

    private long session(long userId, LocalDateTime endedAt, int durationSeconds) {
        Timestamp ended = Timestamp.valueOf(endedAt);
        jdbc.update("insert into reading_sessions (user_id, reading_record_id, started_at, ended_at, duration_seconds,"
                        + " start_page, end_page, created_at) values (?, 1, ?, ?, ?, 0, 0, ?)",
                userId, Timestamp.valueOf(endedAt.minusSeconds(durationSeconds)), ended, durationSeconds, ended);
        return jdbc.queryForObject("select max(id) from reading_sessions where user_id = ?", Long.class, userId);
    }

    /** 보상 기록이 생긴 세션 id (정산·지급한 순서) */
    private List<Long> rewardRows(long userId) {
        return jdbc.queryForList("select reading_session_id from reading_session_rewards where user_id = ? order by id",
                Long.class, userId);
    }

    private int readingExperience(long userId, long sessionId) {
        return jdbc.queryForObject("select reading_experience from reading_session_rewards"
                + " where user_id = ? and reading_session_id = ?", Integer.class, userId, sessionId);
    }

    private int readingCompleteCount(long userId, long sessionId) {
        return jdbc.queryForObject("select count(*) from reward_transactions where user_id = ?"
                + " and reason = 'READING_COMPLETE' and reference_id = ?", Integer.class, userId, sessionId);
    }

    private Map<LocalDate, DdayRecordStatus> days(long userId) {
        return ddayCalendarService.findAll(userId).stream()
                .collect(Collectors.toMap(DdayRecord::getRecordDate, DdayRecord::getStatus));
    }
}
