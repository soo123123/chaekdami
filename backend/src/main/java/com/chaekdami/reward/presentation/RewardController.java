package com.chaekdami.reward.presentation;

import com.chaekdami.reward.application.ReadingRewardSettlementService;
import com.chaekdami.reward.application.RewardService;
import com.chaekdami.reward.application.RewardStatusResult;
import com.chaekdami.user.application.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/rewards")
@RequiredArgsConstructor
public class RewardController {

    private final RewardService rewardService;
    private final ReadingRewardSettlementService readingRewardSettlementService;
    private final CurrentUser currentUser;

    /**
     * 받지 못한 독서 보상을 먼저 정산한 뒤(트랜잭션 밖), 방어권 정산과 상태 조회를 한다. (스펙 023)
     */
    @GetMapping
    public RewardStatusResult status() {
        Long userId = currentUser.requireId();
        readingRewardSettlementService.settle(userId);
        return rewardService.getRewardStatus(userId);
    }
}
