package com.chaekdami.reward.infrastructure;

import com.chaekdami.reward.domain.ReadingSessionReward;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ReadingSessionRewardRepository extends JpaRepository<ReadingSessionReward, Long> {

    Optional<ReadingSessionReward> findByUserIdAndReadingSessionId(Long userId, Long readingSessionId);

    /**
     * 독서 완료 보상을 아직 받지 않은 내 세션 id. 끝난 시각이 [from, to] 이고 minSeconds 이상인 것만, 끝난 순서로 준다. (스펙 023)
     * reading(BE1)의 세션 테이블은 읽기만 한다.
     */
    @Query("""
            select s.id from ReadingSession s
            where s.userId = :userId
              and s.durationSeconds >= :minSeconds
              and s.endedAt >= :from and s.endedAt <= :to
              and not exists (
                  select r.id from ReadingSessionReward r
                  where r.userId = s.userId and r.readingSessionId = s.id)
            order by s.endedAt asc, s.id asc
            """)
    List<Long> findUnrewardedSessionIds(@Param("userId") Long userId,
                                        @Param("minSeconds") int minSeconds,
                                        @Param("from") LocalDateTime from,
                                        @Param("to") LocalDateTime to,
                                        Pageable pageable);

    /**
     * 완료 퀘스트 목록(reading_session_reward_quests)은 JPQL 일괄 삭제로 지워지지 않아서 먼저 지운다.
     * deleteAllByUserId 보다 먼저 호출해야 한다.
     */
    @Modifying(flushAutomatically = true)
    @Query(value = "delete from reading_session_reward_quests where reading_session_reward_id in"
            + " (select id from reading_session_rewards where user_id = :userId)", nativeQuery = true)
    int deleteAllQuestsByUserId(@Param("userId") Long userId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from ReadingSessionReward r where r.userId = :userId")
    int deleteAllByUserId(@Param("userId") Long userId);
}
