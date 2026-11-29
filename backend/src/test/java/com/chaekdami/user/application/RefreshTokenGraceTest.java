package com.chaekdami.user.application;

import com.chaekdami.user.application.command.LoginCommand;
import com.chaekdami.user.application.exception.UnauthorizedException;
import com.chaekdami.user.domain.Role;
import com.chaekdami.user.domain.User;
import com.chaekdami.user.infrastructure.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** 재발급 응답이 끊겨 교체된 토큰이 다시 올 때 3분 안 한 번만 허용하는지 확인한다 (스펙 018 R1, TODO-51). */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:grace;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.properties.hibernate.show_sql=false",
        "jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "MAIL_PASSWORD=test", "reading.ocr.provider=mock"})
class RefreshTokenGraceTest {

    private static final String EMAIL = "grace@test.local";
    private static final String PASSWORD = "Password1!";

    @Autowired
    private UserService userService;
    @Autowired
    private UserRepository users;
    @Autowired
    private PasswordEncoder encoder;
    @Autowired
    private JdbcTemplate jdbc;
    @MockitoBean
    private PasswordResetNotifier notifier;

    private Long userId;

    @BeforeEach
    void setUp() {
        jdbc.update("delete from refresh_tokens");
        jdbc.update("delete from users");
        userId = users.save(User.builder().email(EMAIL).passwordHash(encoder.encode(PASSWORD))
                .nickname("grace").role(Role.USER).build()).getId();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(userId, null, List.of()));
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    /** R1.1, R1.2 */
    @Test
    void firstRetryWithinTheWindowIssuesNewTokensAndDropsTheLostOne() {
        String original = login();
        String lost = userService.refresh(original).refreshToken();
        long before = version();

        String retried = userService.refresh(original).refreshToken();

        assertNotEquals(lost, retried);
        assertEquals(before, version());
        assertEquals(2, tokenCount()); // 교체된 원래 토큰 기록 + 새 토큰
        assertRejectedWithoutSideEffect(lost);
        assertNotNull(userService.refresh(retried));
    }

    /** R1.3 */
    @Test
    void secondRetryEndsEverySession() {
        String original = login();
        userService.refresh(original);
        String retried = userService.refresh(original).refreshToken();
        long before = version();

        assertThrows(UnauthorizedException.class, () -> userService.refresh(original));

        assertEquals(before + 1, version());
        assertEquals(0, tokenCount());
        assertRejectedWithoutSideEffect(retried);
    }

    /** R1.4 */
    @Test
    void retryAfterTheWindowEndsEverySession() {
        String original = login();
        userService.refresh(original);
        jdbc.update("update refresh_tokens set revoked_at = ? where revoked_at is not null",
                LocalDateTime.now().minus(UserService.REFRESH_GRACE).minusSeconds(1));
        long before = version();

        assertThrows(UnauthorizedException.class, () -> userService.refresh(original));

        assertEquals(before + 1, version());
        assertEquals(0, tokenCount());
    }

    /** R1.4 경계: 허용 시간이 조금 남았으면 허용한다. */
    @Test
    void retryJustBeforeTheWindowEndsIsAllowed() {
        String original = login();
        userService.refresh(original);
        jdbc.update("update refresh_tokens set revoked_at = ? where revoked_at is not null",
                LocalDateTime.now().minus(UserService.REFRESH_GRACE).plusSeconds(10));

        assertNotNull(userService.refresh(original));
    }

    /** R1.7 */
    @Test
    void retryAfterTheNewTokenWasUsedEndsEverySession() {
        String original = login();
        String received = userService.refresh(original).refreshToken();
        userService.refresh(received);
        long before = version();

        assertThrows(UnauthorizedException.class, () -> userService.refresh(original));

        assertEquals(before + 1, version());
        assertEquals(0, tokenCount());
    }

    /** R1.7: 새 토큰으로 로그아웃했으면 응답을 받은 것이다. */
    @Test
    void retryAfterLoggingOutWithTheNewTokenEndsEverySession() {
        String original = login();
        String received = userService.refresh(original).refreshToken();
        userService.logout(received);
        long before = version();

        assertThrows(UnauthorizedException.class, () -> userService.refresh(original));

        assertEquals(before + 1, version());
    }

    /** R1.5 */
    @Test
    void tokensRemovedByLogoutAllAreNotRevivedWithinTheWindow() {
        String original = login();
        userService.refresh(original);
        userService.logoutAll();

        assertRejectedWithoutSideEffect(original);
    }

    /** R1.6 */
    @Test
    void concurrentRetriesAreAllowedOnlyOnce() throws Exception {
        String original = login();
        userService.refresh(original);
        long before = version();

        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> results = new ArrayList<>();
        try (var pool = Executors.newFixedThreadPool(2)) {
            for (int i = 0; i < 2; i++) {
                results.add(pool.submit(() -> {
                    start.await();
                    return userService.refresh(original);
                }));
            }
            start.countDown();
            int succeeded = 0;
            int rejected = 0;
            for (Future<?> result : results) {
                try {
                    assertNotNull(result.get(10, TimeUnit.SECONDS));
                    succeeded++;
                } catch (ExecutionException failure) {
                    assertInstanceOf(UnauthorizedException.class, failure.getCause());
                    rejected++;
                }
            }
            assertEquals(1, succeeded);
            assertEquals(1, rejected);
        }
        // 두 번째 요청은 R1.3대로 도난으로 처리된다.
        assertEquals(before + 1, version());
        assertEquals(0, tokenCount());
    }

    private void assertRejectedWithoutSideEffect(String token) {
        long version = version();
        int tokens = tokenCount();
        assertThrows(UnauthorizedException.class, () -> userService.refresh(token));
        assertEquals(version, version());
        assertEquals(tokens, tokenCount());
    }

    private String login() {
        return userService.login(new LoginCommand(EMAIL, PASSWORD, "127.0.0.1")).refreshToken();
    }

    private long version() {
        return jdbc.queryForObject("select token_version from users where id = ?", Long.class, userId);
    }

    private int tokenCount() {
        return jdbc.queryForObject("select count(*) from refresh_tokens", Integer.class);
    }
}
