package com.chaekdami.reward.presentation.dto;

import tools.jackson.databind.annotation.JsonDeserialize;

/**
 * @param ownedBoosters 앱 화면에 보이는 부스터 보유 개수 (부스터 상품 전체 합). 없으면 서버의 개수와 비교하지 않는다. JSON 정수만 받는다
 */
public record BoosterUseRequest(@JsonDeserialize(using = StrictIntegerDeserializer.class) Integer ownedBoosters) {
}
