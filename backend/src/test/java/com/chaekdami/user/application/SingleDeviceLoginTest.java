package com.chaekdami.user.application;

import com.chaekdami.user.application.command.LoginCommand;
import com.chaekdami.user.application.exception.InvalidCredentialsException;
import com.chaekdami.user.application.exception.UnauthorizedException;
import com.chaekdami.user.application.result.IssuedTokens;
import com.chaekdami.user.domain.Role;
import com.chaekdami.user.domain.User;
import com.chaekdami.user.infrastructure.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 일반 회원은 다른 기기에서 로그인하면 기존 기기 세션이 끊기는지 확인한다 (스펙 018 R2, TODO-47). */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:singledevice;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.properties.hibernate.show_sql=false",
        "jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "MAIL_PASSWORD=test", "reading.ocr.provider=mock"})
@AutoConfigureMockMvc
class SingleDeviceLoginTest {

    private static final String EMAIL = "single@test.local";
    private static final String PASSWORD = "Password1!";

    @Autowired
    private MockMvc mvc;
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
        jdbc.update("delete from auth_attempts");
        jdbc.update("delete from refresh_tokens");
        jdbc.update("delete from users");
    }

    /** R2.1, R2.2, R2.3 */
    @Test
    void loginOnAnotherDeviceEndsTheOldOne() throws Exception {
        saveUser(Role.USER);
        IssuedTokens phone = login(PASSWORD);
        IssuedTokens tablet = login(PASSWORD);

        me(phone).andExpect(status().isUnauthorized());
        assertThrows(UnauthorizedException.class, () -> userService.refresh(phone.refreshToken()));
        me(tablet).andExpect(status().isOk());
        assertNotNull(userService.refresh(tablet.refreshToken()));
    }

    /** R2.4 */
    @Test
    void adminKeepsEveryDevice() throws Exception {
        saveUser(Role.ADMIN);
        IssuedTokens phone = login(PASSWORD);
        IssuedTokens tablet = login(PASSWORD);

        me(phone).andExpect(status().isOk());
        me(tablet).andExpect(status().isOk());
        assertNotNull(userService.refresh(phone.refreshToken()));
        assertNotNull(userService.refresh(tablet.refreshToken()));
    }

    /** R2.5 */
    @Test
    void failedLoginKeepsTheCurrentSession() throws Exception {
        saveUser(Role.USER);
        IssuedTokens phone = login(PASSWORD);
        long before = version();

        assertThrows(InvalidCredentialsException.class, () -> login("Wrong1234!"));

        assertEquals(before, version());
        me(phone).andExpect(status().isOk());
        assertNotNull(userService.refresh(phone.refreshToken()));
    }

    /** R2.6: 다른 기기 로그인 뒤에는 허용 시간 안의 교체된 토큰도 되살아나지 않는다. */
    @Test
    void rotatedTokenOfTheOldDeviceIsNotRevived() {
        saveUser(Role.USER);
        String original = login(PASSWORD).refreshToken();
        userService.refresh(original);
        IssuedTokens tablet = login(PASSWORD);
        long before = version();

        assertThrows(UnauthorizedException.class, () -> userService.refresh(original));

        assertEquals(before, version());
        assertNotNull(userService.refresh(tablet.refreshToken()));
    }

    private void saveUser(Role role) {
        userId = users.save(User.builder().email(EMAIL).passwordHash(encoder.encode(PASSWORD))
                .nickname("single").role(role).build()).getId();
    }

    private IssuedTokens login(String password) {
        return userService.login(new LoginCommand(EMAIL, password, "127.0.0.1"));
    }

    private ResultActions me(IssuedTokens tokens) throws Exception {
        return mvc.perform(get("/api/me").header("Authorization", "Bearer " + tokens.accessToken()));
    }

    private long version() {
        return jdbc.queryForObject("select token_version from users where id = ?", Long.class, userId);
    }
}
