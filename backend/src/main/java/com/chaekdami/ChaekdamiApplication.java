package com.chaekdami;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.TimeZone;

@SpringBootApplication
public class ChaekdamiApplication {

	/** 서버의 기본 시간대. 날짜·시각은 모두 한국 시간이고 하루는 0시에 바뀐다 */
	public static final String TIME_ZONE = "Asia/Seoul";

	public static void main(String[] args) {
		useServerTimeZone();
		SpringApplication.run(ChaekdamiApplication.class, args);
	}

	/**
	 * 서버 PC·배포 환경의 시간대와 관계없이 LocalDate.now()·LocalDateTime.now()가 한국 시간을 쓰게 한다.
	 * 다른 코드가 시각을 읽기 전에 바꿔야 하므로 서버 시작 맨 처음에 부른다.
	 */
	static void useServerTimeZone() {
		TimeZone.setDefault(TimeZone.getTimeZone(TIME_ZONE));
	}

}
