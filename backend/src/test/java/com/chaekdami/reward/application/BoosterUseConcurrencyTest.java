package com.chaekdami.reward.application;

import com.chaekdami.reward.domain.RewardErrorCode;
import com.chaekdami.reward.domain.RewardException;
import com.chaekdami.reward.domain.ShopItem;
import com.chaekdami.reward.domain.ShopItemType;
import com.chaekdami.reward.infrastructure.ShopItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 응답이 끊겨 다시 보낸 부스터 사용과 동시에 온 사용이 한 번만 처리되는지 확인한다. (스펙 015, ISSUE-BUG-33)
 * H2(메모리)를 쓰므로 팀 DB에 연결하지 않고, PostgreSQL 전용 동작은 확인하지 않는다.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:boosteruse;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.properties.hibernate.show_sql=false",
        "jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "MAIL_PASSWORD=test", "reading.ocr.provider=mock"})
class BoosterUseConcurrencyTest {

    private static final Long USER_ID = 601L;
    private static final int REQUESTS = 2;

    @Autowired
    private BoosterService boosterService;
    @Autowired
    private RewardService rewardService;
    @Autowired
    private ShopItemRepository shopItemRepository;
    @Autowired
    private JdbcTemplate jdbc;

    private Long itemId;

    @BeforeEach
    void setUp() {
        jdbc.update("delete from user_buffs");
        jdbc.update("delete from user_items");
        jdbc.update("delete from reward_accounts");
        rewardService.createAccount(USER_ID);
        itemId = shopItemRepository.save(ShopItem.builder()
                .name("테스트 부스터 " + System.nanoTime()).price(200).type(ShopItemType.EXPERIENCE_BOOSTER)
                .effectValue(30.0).bundle(1).active(true).build()).getId();
        jdbc.update("insert into user_items (user_id, shop_item_id, quantity, created_at, updated_at)"
                + " values (?, ?, 3, current_timestamp, current_timestamp)", USER_ID, itemId);
    }

    @Test
    void 응답이_끊긴_사용을_같은_개수로_다시_보내면_한_번만_쓴다() {
        boosterService.use(USER_ID, 3);   // 서버는 처리했지만 앱은 응답을 받지 못했다

        assertCountChanged(3);

        assertUsedOnce();
    }

    @Test
    void 마지막_1개가_쓰인_뒤_다시_보내면_부스터_없음이_아니라_개수가_달라졌다고_답한다() {
        jdbc.update("update user_items set quantity = 1 where user_id = ?", USER_ID);
        boosterService.use(USER_ID, 1);

        assertCountChanged(1);

        assertThat(quantity()).isZero();
        assertThat(buffs()).isEqualTo(1);
    }

    @Test
    void 개수를_다시_조회해_보내면_또_쓸_수_있다() {
        boosterService.use(USER_ID, 3);

        boosterService.use(USER_ID, 2);

        assertThat(quantity()).isEqualTo(1);
        assertThat(buffs()).isEqualTo(2);
    }

    @Test
    void 같은_요청이_겹치면_하나만_처리한다() throws Exception {
        assertThat(useAtOnce(3)).containsExactly(RewardErrorCode.BOOSTER_COUNT_CHANGED);

        assertUsedOnce();
    }

    @Test
    void 개수를_보내지_않으면_지금처럼_모두_처리한다() {
        boosterService.use(USER_ID, null);
        boosterService.use(USER_ID, null);

        assertThat(quantity()).isEqualTo(1);
        assertThat(buffs()).isEqualTo(2);
    }

    /** 같은 사용을 동시에 보내고, 실패한 요청의 오류 코드를 돌려준다. */
    private List<RewardErrorCode> useAtOnce(int ownedBoosters) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(REQUESTS);
        CountDownLatch start = new CountDownLatch(1);
        List<RewardErrorCode> errors = new ArrayList<>();
        try {
            List<Future<BoosterUseResult>> results = new ArrayList<>();
            for (int i = 0; i < REQUESTS; i++) {
                results.add(pool.submit(() -> {
                    start.await();
                    return boosterService.use(USER_ID, ownedBoosters);
                }));
            }
            start.countDown();
            for (Future<BoosterUseResult> result : results) {
                try {
                    result.get(20, TimeUnit.SECONDS);
                } catch (ExecutionException failed) {
                    assertThat(failed.getCause()).isInstanceOf(RewardException.class);
                    errors.add(((RewardException) failed.getCause()).getErrorCode());
                }
            }
        } finally {
            pool.shutdownNow();
        }
        return errors;
    }

    private void assertCountChanged(int ownedBoosters) {
        assertThatThrownBy(() -> boosterService.use(USER_ID, ownedBoosters))
                .isInstanceOf(RewardException.class)
                .extracting("errorCode").isEqualTo(RewardErrorCode.BOOSTER_COUNT_CHANGED);
    }

    private void assertUsedOnce() {
        assertThat(quantity()).isEqualTo(2);
        assertThat(buffs()).isEqualTo(1);
    }

    private Integer quantity() {
        return jdbc.queryForObject("select quantity from user_items where user_id = ? and shop_item_id = ?",
                Integer.class, USER_ID, itemId);
    }

    private Integer buffs() {
        return jdbc.queryForObject("select count(*) from user_buffs where user_id = ?", Integer.class, USER_ID);
    }
}
