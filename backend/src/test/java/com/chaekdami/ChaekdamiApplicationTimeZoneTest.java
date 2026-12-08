package com.chaekdami;

import org.junit.jupiter.api.Test;

import java.time.ZoneId;
import java.util.TimeZone;

import static org.assertj.core.api.Assertions.assertThat;

class ChaekdamiApplicationTimeZoneTest {

    @Test
    void 서버_시작_때_기본_시간대를_한국_시간으로_바꾼다() {
        TimeZone original = TimeZone.getDefault();
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"));

            ChaekdamiApplication.useServerTimeZone();

            assertThat(TimeZone.getDefault().getID()).isEqualTo("Asia/Seoul");
            assertThat(ZoneId.systemDefault()).isEqualTo(ZoneId.of("Asia/Seoul"));
        } finally {
            TimeZone.setDefault(original);   // 다른 테스트에 영향을 주지 않게 되돌린다
        }
    }
}
