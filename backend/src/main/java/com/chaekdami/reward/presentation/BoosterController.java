package com.chaekdami.reward.presentation;

import com.chaekdami.reward.application.BoosterService;
import com.chaekdami.reward.application.BoosterUseResult;
import com.chaekdami.reward.presentation.dto.BoosterUseRequest;
import com.chaekdami.user.application.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 경험치 부스터 사용 API. 보유한 부스터 1개를 써서 독서 30분만큼 경험치를 2배로 만든다 (책을 읽는 동안에만 줄어든다, 스펙 009).
 * 부스터가 없으면 400 REWARD_006. 보낸 보유 개수가 서버와 다르면 409 REWARD_008 (스펙 015).
 */
@RestController
@RequestMapping("/api/rewards/boosters")
@RequiredArgsConstructor
public class BoosterController {

    private final BoosterService boosterService;
    private final CurrentUser currentUser;

    @PostMapping("/use")
    public BoosterUseResult use(@RequestBody(required = false) BoosterUseRequest request) {
        Long userId = currentUser.requireId();
        return boosterService.use(userId, request == null ? null : request.ownedBoosters());
    }
}
