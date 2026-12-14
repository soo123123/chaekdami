> 기준: main@cac7097 · 최종 확인: 2026-12-15 · 담당: 전체

# 테스트 계획과 케이스 명세

책다듬이의 테스트 범위·레벨·도구·환경과, 지금 있는 자동 테스트를 규칙 단위로 정리한다. 근거는 `backend/src/test/java`와 `backend/build.gradle`이다. 실행 명령과 환경변수는 [conventions/testing.md](../conventions/testing.md)에 있다.

## 1. 테스트 계획

### 1.1 범위

| 대상 | 포함 | 제외 |
|---|---|---|
| 백엔드 (Spring Boot) | 도메인 규칙, 서비스, 일부 컨트롤러 입력 검증, 동시성, 트랜잭션·DB 연결 사용, H2로 확인 가능한 쿼리 | 실제 PostgreSQL(Supabase) 전용 동작, 실제 Gemini·YES24·메일 발송 |
| 프론트엔드 (Expo) | 타입 검사, 린트, 프론트↔백엔드 API 경로 계약 | 화면 동작 자동 테스트 (없음, 4절) |
| 문서 | 상태 줄·링크·API 누락·비밀값·문제 ID | — |

### 1.2 테스트 레벨

| 레벨 | 방법 | 개수 | 예 |
|---|---|---|---|
| 단위 (순수) | JUnit 5 + AssertJ. 스프링 없이 도메인 객체·정책만 (일부는 손으로 만든 가짜 객체) | 35개 클래스 | `LevelPolicyTest`, `UserBuffTest`, `ReminderWeekTest` |
| 단위 (가짜 객체) | Mockito(`@ExtendWith(MockitoExtension.class)`)로 저장소·포트를 바꿔 끼움 | 30개 클래스 (컨트롤러 4개 포함) | `ReadingSessionServiceTest`, `ShopServiceTest` |
| 컨트롤러 | `MockMvcBuilders.standaloneSetup` + Mockito. 요청 검증·에러 응답 형식 | 4개 클래스 | `ReadingSessionControllerTest`, `ShopControllerTest` |
| 통합 | `@SpringBootTest` + H2 메모리 DB(`MODE=PostgreSQL`). 실제 빈·트랜잭션·MockMvc | 23개 클래스 | `RefreshTokenReuseTest`, `ShopPurchaseConcurrencyTest`, `OpenInViewOffApiTest` |
| 계약 검사 | `python3 scripts/harness/contract-check.py` — 프론트 `/api` 호출 경로가 백엔드에 있는지 | — | — |
| 프론트 정적 검사 | `npx tsc --noEmit`, `npm run lint` | — | — |
| 수동 API 테스트 | `backend/http/*.http` (IntelliJ HTTP Client), 5개 파일 113개 요청 | — | 5절 |
| 수동 기기 확인 | 시뮬레이터·실기기에서 화면 흐름 확인 | — | 화면은 [screens.md](./screens.md) |

자동 테스트는 백엔드에만 있다: 테스트 클래스 88개, 테스트 메서드 495개(`@Test`·`@ParameterizedTest`). 도우미 파일 3개(`MockBookRecommender`, `MockPageTextExtractor`, `ReviewFixtures`)는 세지 않았다.

| 패키지 | 클래스 | 테스트 |
|---|---|---|
| 공통 (`ChaekdamiApplicationTests`, `ChaekdamiApplicationTimeZoneTest`, `config`, `connection`) | 6 | 24 |
| user | 15 | 87 |
| reading | 12 | 68 |
| review | 12 | 90 |
| reward | 37 | 204 |
| dday | 2 | 6 |
| reminder | 4 | 16 |

### 1.3 도구

| 도구 | 근거 | 쓰는 곳 |
|---|---|---|
| JUnit 5 (JUnit Platform) | `build.gradle`의 `useJUnitPlatform()`, `junit-platform-launcher` | 모든 테스트 |
| AssertJ, Mockito, Spring Test, MockMvc | `spring-boot-starter-data-jpa-test`, `-validation-test`, `-webmvc-test`에 포함 | 단위·통합 |
| H2 | `testRuntimeOnly 'com.h2database:h2'` | `@SpringBootTest` (클래스마다 `jdbc:h2:mem:<이름>;MODE=PostgreSQL`) |
| 가짜 AI | `src/test/.../MockPageTextExtractor`, `MockBookRecommender`. `src/test/resources/config/application.properties`가 `reading.ocr.provider=mock`, `reading.recommend.provider=mock`으로 고른다 | Gemini 없이 인증·추천 |
| IntelliJ HTTP Client | `backend/http/*.http` | 수동 API 테스트 |
| TypeScript·ESLint | `frontend/package.json` | 프론트 정적 검사 |

### 1.4 환경과 한계

- 백엔드 테스트는 환경변수와 DB 없이 돈다 ([conventions/testing.md](../conventions/testing.md#4-테스트)).
- H2의 PostgreSQL 모드로 돌리므로 PostgreSQL 전용 동작은 확인하지 않는다. 예: `ON CONFLICT DO NOTHING`, 비관적 잠금 대기 시간, 인덱스, 실제 커넥션 풀 크기(Supabase Session pooler 15개). 보상 계정 동시 생성과 부스터 중복 사용 방지도 H2에서만 확인했고 실제 PostgreSQL에서는 확인하지 않았다 (known-issues 해결 기록).
- 시간대: 한국 날짜 규칙은 서버 시간대를 UTC로 바꿔 보는 테스트로 확인한다 (`ReminderWeekTest`, `RankingWeekTest`, `SentenceServiceTest` 등).
- 외부 연동(Gemini·YES24·Gmail SMTP)은 가짜 객체로 바꿔 실제 호출을 확인하지 않는다. 서버를 띄워 확인한다.
- 프론트는 자동 테스트가 없어 화면 동작은 기기에서 손으로 확인한다.

### 1.5 합격 기준

작업을 끝냈다고 하기 전에 아래를 모두 만족한다 ([AGENTS.md](../../AGENTS.md) 5절).

| 항목 | 기준 |
|---|---|
| 백엔드 테스트 | `./gradlew test` 전부 통과 (실패 0) |
| 프론트 타입 검사 | `npx tsc --noEmit` 오류 0 |
| 프론트 린트 | 기존에 남아 있는 오류보다 늘지 않음 |
| 계약 검사 | `contract-check.py` 문제 0 |
| 문서 검사 | `docs-check.py` 문제 0 |
| 새 규칙 | 스펙으로 바꾼 비즈니스 규칙은 그 규칙을 검증하는 테스트를 함께 추가 (추정: 현재 스펙들의 관행) |

## 2. 테스트 케이스 명세

- TC ID: `TC-<도메인>-NN`. 도메인은 `COM`(공통) · `USER` · `READ` · `REV` · `RWD` · `DDAY` · `REM`.
- 같은 규칙을 검증하는 메서드는 한 TC로 묶었다. 메서드 이름이 곧 시나리오 설명이다 (`@DisplayName`은 쓰지 않는다).
- 레벨: 단 = 단위(순수), 목 = 단위(Mockito), 컨 = 컨트롤러, 통 = 통합(`@SpringBootTest` + H2).
- 테스트 파일은 모두 `backend/src/test/java/com/chaekdami/` 아래다.

### 2.1 공통 (COM)

| TC ID | 테스트 클래스#메서드 | 레벨 | 검증 규칙/시나리오 | 입력/조건 | 기대 결과 | 규칙 문서 |
|---|---|---|---|---|---|---|
| TC-COM-01 | `ChaekdamiApplicationTests#contextLoads` | 통 | 앱이 DB·환경변수 없이 뜬다 | H2, 가짜 AI | 컨텍스트 기동 성공 | [testing.md](../conventions/testing.md#4-테스트) |
| TC-COM-02 | `OpenInViewOffApiTest#readApisRespondAfterARealReadingFlow` | 통 | `open-in-view=false`에서도 조회 API가 지연 로딩 오류 없이 응답 | 가입 → 책 등록 → 인증 → 세션 → 보상 → 리뷰 뒤 조회 API 30여 개(관리자 포함) 호출 | 모든 응답 본문이 비어 있지 않음 | [testing.md](../conventions/testing.md#3-실행) |
| TC-COM-03 | `DbConnectionUsageTest#loginSucceedsWithOneConnection`, `passwordComparisonHoldsNoConnection`, `threeLoginsAtOnceAllSucceed`, `rejectedLoginsStillCountAndLock` | 통 | 로그인은 비밀번호 비교 중 DB 연결을 쥐지 않는다 | 연결 풀 1개 | 로그인 성공, 동시 3건 성공, 실패 횟수는 그대로 쌓여 잠금 | [user/rules.md](../domains/user/rules.md#3-로그인비밀번호-재설정-제한) |
| TC-COM-04 | `DbConnectionUsageTest#passwordChangedWhileComparingIsRejected`, `suspendedWhileComparingIsRejected` | 통 | 비교하는 사이 비밀번호가 바뀌거나 정지되면 토큰을 주지 않는다 | 비교 도중 변경·정지 | 로그인 거절 | [user/rules.md](../domains/user/rules.md#3-로그인비밀번호-재설정-제한) |
| TC-COM-05 | `DbConnectionUsageTest#mailHoldsNoConnectionAndReplacesTheOlderLink`, `mailFailureKeepsTheOlderLinkAndDropsTheNewOne`, `overlappingResetRequestsLeaveTheLatestLinkUsable` | 통 | 재설정 메일은 트랜잭션 밖에서 보내고 성공하면 이전 링크를 무효화 | 메일 성공·실패, 요청 겹침 | 성공: 새 링크만 유효. 실패: 이전 링크 유지. 겹침: 마지막 링크 유효 | [user/rules.md](../domains/user/rules.md#4-비밀번호-재설정) |
| TC-COM-06 | `DbConnectionUsageTest#certificationHoldsNoConnectionWhileWaitingForAi`, `recordDeletedWhileWaitingForAiIsNotFound` | 통 | AI 대기 중 연결을 쥐지 않고, 저장 때 회차를 다시 확인 | AI 대기 중 회차 삭제 | 연결 미사용, 삭제됐으면 404 | [reading/rules.md](../domains/reading/rules.md#5-독서-인증) |
| TC-COM-07 | `ChaekdamiApplicationTimeZoneTest#서버_시작_때_기본_시간대를_한국_시간으로_바꾼다` | 단 | 서버는 시작할 때 기본 시간대를 한국 시간으로 고정한다 | 기본 시간대 UTC | `TimeZone`·`ZoneId` 기본값이 `Asia/Seoul` | [architecture.md](../architecture.md#1-전체-구성) |

### 2.2 회원·인증 (USER)

| TC ID | 테스트 클래스#메서드 | 레벨 | 검증 규칙/시나리오 | 입력/조건 | 기대 결과 | 규칙 문서 |
|---|---|---|---|---|---|---|
| TC-USER-01 | `config/JwtTokenProviderTest` 4개 (`accessTokenExpiresInFifteenMinutesAndCarriesVersion`, `rejectsTamperedToken`, `tokenWithoutVersionDoesNotMatchAnyUser`, `rejectsMissingOrShortSecret`) | 단 | Access Token 15분·`token_version` 포함, 서명 검증 | 변조 토큰, 버전 없는 토큰, 비밀키 없음·짧음 | 15분 만료, 변조·버전 없음 거절, 짧은 키로 시작 불가 | [user/rules.md](../domains/user/rules.md#2-토큰) |
| TC-USER-02 | `config/JwtAuthenticationFilterTest` 6개 | 단 | 인증 필터: 버전 비교와 `X-User-Id` 처리 | 버전 일치·불일치·확인 실패, 잘못된 토큰, 임의 `X-User-Id` | 일치만 인증. 확인 실패는 거절이 아닌 서버 오류. 잘못된 토큰은 인증 없이 통과. 헤더는 토큰 사용자로 바꾸거나 제거 | [api.md](../conventions/api.md#2-인증) |
| TC-USER-03 | `AccessGuardTest#allowsTheTokenUserOnly`, `rejectsARequestWithoutAUserToken` | 단 | 토큰 사용자만 자기 자원에 접근 | 토큰 없음 | 거절 | [api.md](../conventions/api.md#2-인증) |
| TC-USER-04 | `TokenVersionCheckerTest#matchesOnlyTheVersionStoredForThatUser`, `UserServiceTokenVersionTest` 3개 | 단 | 즉시 무효화: 비밀번호 변경·전체 로그아웃·재사용 감지 때 버전 +1 | 단일 로그아웃 | 단일 로그아웃은 버전 유지, 나머지는 +1 | [user/rules.md](../domains/user/rules.md#2-토큰) |
| TC-USER-05 | `RefreshTokenGraceTest` 8개 | 통 | 응답 끊김 3분 허용과 재사용 감지 | 3분 안 첫 재시도, 두 번째 재시도, 3분 뒤, 새 토큰 사용·로그아웃 뒤, 전체 로그아웃 뒤, 동시 재시도 | 첫 재시도만 새 토큰. 그 밖은 모든 세션 종료. 전체 로그아웃한 토큰은 살아나지 않음. 동시 재시도는 1번만 | [user/rules.md](../domains/user/rules.md#2-토큰) |
| TC-USER-06 | `RefreshTokenReuseTest` 9개 | 통 | 무효화된 토큰과 동시 처리 | 다른 기기 토큰, 로그아웃·일괄 무효화 토큰, 회전된 토큰 재사용, 재발급과 로그아웃·일괄 무효화·탈퇴가 겹침 | 무효 토큰은 401만, 재사용은 모든 세션을 한 번 종료, 기다린 재발급은 401 | [user/rules.md](../domains/user/rules.md#2-토큰) |
| TC-USER-07 | `SingleDeviceLoginTest` 4개 | 통 | 단일 기기 로그인 | 일반 회원·관리자가 다른 기기에서 로그인, 로그인 실패 | 일반 회원은 이전 기기 종료, 관리자는 유지, 실패는 현재 세션 유지, 옛 기기 토큰 부활 없음 | [user/rules.md](../domains/user/rules.md#2-토큰) |
| TC-USER-08 | `SignupConcurrencyTest` 6개, `UserServicePasswordResetTest#signupStoresANormalUserAndNormalizesEmail` | 통·단 | 가입 중복과 이메일 정규화 | 같은 이메일, 대소문자만 다른 닉네임, 그 밖의 무결성 오류, 동시 가입 | 이메일·닉네임 중복 409, 그 밖의 오류는 중복으로 바꾸지 않음, 해시 중 연결 미사용, 이메일 소문자 저장 | [user/rules.md](../domains/user/rules.md#1-가입-정보) |
| TC-USER-09 | `ChangeNicknameTest` 10개 | 통 | 닉네임 변경 | 정상, 로그인 없음, 남의 닉네임(대소문자 무시), 같은 닉네임·대소문자만 변경, 형식 오류, 동시 변경, 비교 중 계정 변경, 삭제된 사용자 | 정상 200·로그인 유지, 401, 409, 대소문자만은 성공, 400, 하나만 성공, 401 | [user/rules.md](../domains/user/rules.md#1-가입-정보) |
| TC-USER-10 | `LoginAttemptLimiterTest` 3개, `UserServiceLoginAttemptTest#fifthWrongPasswordIsRejectedUntilTheLockExpires` | 단 | 로그인 5번 실패 잠금 | 연속 5번 실패, 성공, 재설정 요청 | 잠금 동안 거절, 성공하면 횟수 초기화, 재설정 요청은 따로 셈 | [user/rules.md](../domains/user/rules.md#3-로그인비밀번호-재설정-제한) |
| TC-USER-11 | `PasswordResetLimitTest` 7개 | 통 | 재설정 요청 제한 (IP·이메일) | 같은 IP 6번째, 이메일 11번째(다른 IP), 잠금 뒤, 다른 이메일, 동시 요청 | 제한 초과 429, 거절은 이메일 횟수에 안 셈, 약 1시간 뒤 해제, 로그인·보낸 링크는 동작, 동시에도 한도 유지 | [user/rules.md](../domains/user/rules.md#3-로그인비밀번호-재설정-제한) |
| TC-USER-12 | `UserServicePasswordResetTest#missingEmailDoesNotRevealWhetherTheAccountExists`, `resetTokenWorksOnceAndInvalidatesExistingPasses`, `expiredResetTokenDoesNotChangeThePassword` | 단 | 비밀번호 재설정 | 없는 이메일, 토큰 두 번 사용, 만료 토큰 | 가입 여부 숨김, 1회용·성공하면 모든 토큰 무효, 만료면 변경 없음 | [user/rules.md](../domains/user/rules.md#4-비밀번호-재설정) |
| TC-USER-13 | `UserServicePasswordResetTest#getMeRejectsAnotherUsersRecord`, `withdrawPublishesEventBeforeDeletingTheUser`; `WithdrawAuthAttemptsTest` 3개 | 단·통 | 내 정보와 탈퇴 | 남의 기록, 탈퇴, 틀린 비밀번호, 탈퇴 롤백 | 남의 정보 거절, 이벤트 발행 뒤 삭제, 그 이메일의 제한 기록을 모든 IP에서 삭제, 틀리면·롤백되면 기록 유지 | [user/rules.md](../domains/user/rules.md#5-회원-탈퇴) |
| TC-USER-14 | `UserServiceLoginAttemptTest#suspendedUserWithCorrectPasswordIsToldUntilWhen`, `suspendedUserWithWrongPasswordLooksLikeAnyWrongPassword`, `expiredSuspensionDoesNotBlockLogin` | 단 | 정지된 회원 로그인 | 정지 + 맞는·틀린 비밀번호, 끝난 정지 | 맞으면 403과 끝 시각, 틀리면 일반 401, 끝난 정지는 로그인 가능 | [user/rules.md](../domains/user/rules.md#6-관리자) |
| TC-USER-15 | `UserAdminServiceTest` 14개 | 단 | 관리자 정지·해제·역할 변경·검색 | 사유·끝 시각, 과거 끝 시각, 자기 자신·다른 관리자, 같은 역할, 잘못된 페이지 | 정지 시 세션 무효, 끝 없으면 무기한, 과거·자기·관리자 대상 거절, 해제는 관리자에게도 가능, 같은 역할은 토큰 유지, 검색어 소문자, 잘못된 페이지 거절 | [user/rules.md](../domains/user/rules.md#6-관리자) |
| TC-USER-16 | `user/domain/UserTest` 7개 | 단 | 회원 도메인 상태 | 새 회원, status 없는 기존 회원, 정지·재정지·해제, 역할 변경 | 버전 0 시작, ACTIVE로 봄, 끝 시각 지나면 자동 해제, 재정지는 값 교체, 해제하면 정지 필드 비움 | [user/rules.md](../domains/user/rules.md#6-관리자) |

### 2.3 독서 (READ)

| TC ID | 테스트 클래스#메서드 | 레벨 | 검증 규칙/시나리오 | 입력/조건 | 기대 결과 | 규칙 문서 |
|---|---|---|---|---|---|---|
| TC-READ-01 | `BookServiceTest#같은_YES24_책_유니크_제약에_걸리면_409`, `중복이_아닌_무결성_오류는_중복으로_바꾸지_않는다` | 목 | 같은 YES24 책 중복 등록 | 유니크 제약 위반, 다른 무결성 오류 | 409, 다른 오류는 그대로 | [reading/rules.md](../domains/reading/rules.md#1-도서-검색과-서재) |
| TC-READ-02 | `BookServiceTest#글자_수가_255자를_넘으면_저장_전에_400`, `제목은_앞뒤_공백을_뺀_길이로_검사한다` | 목 | 등록 글자 수 | 256자, 앞뒤 공백 포함 제목 | 저장 전 400, 공백 뺀 길이로 판단 | [reading/rules.md](../domains/reading/rules.md#1-도서-검색과-서재) |
| TC-READ-03 | `BookServiceTest#책을_지우면_독후활동_인증_세션_기록_책_순서로_지운다`, `독후활동_정리가_실패하면_예외가_나가고_이후_삭제를_하지_않는다`, `내_책이_아니면_404이고_아무것도_지우지_않는다` | 목 | 책 삭제 순서와 소유권 | 내 책, 정리 실패, 남의 책 | 순서대로 삭제, 실패하면 중단, 남의 책 404 | [reading/rules.md](../domains/reading/rules.md#1-도서-검색과-서재) |
| TC-READ-04 | `ReadingCleanupServiceTest` 2개 | 목 | 탈퇴 시 reading 데이터 삭제 | 탈퇴 이벤트 | 인증 → 세션 → 기록 → 책 순서로 삭제 | [user/rules.md](../domains/user/rules.md#5-회원-탈퇴) |
| TC-READ-05 | `ReadingSessionTest` 6개, `ReadingSessionServiceTest#독서_시간이_3분_미만이면_예외가_나고_세션을_저장하지_않는다`, `독서_시간이_정확히_3분이면_저장한다`, `ReadingSessionControllerTest#독서_시간이_3분_미만이면_400과_에러_메시지를_돌려주고_저장하지_않는다` | 단·목·컨 | 독서 시간 3분 ~ 2시간 | 3분 미만, 정확히 3분, 2시간, 2시간 초과 | 3분 미만·2시간 초과 거절(400), 경계값 저장, 시작 시각 = 종료 − 독서 시간 | [reading/rules.md](../domains/reading/rules.md#3-독서-세션) |
| TC-READ-06 | `ReadingSessionServiceTest#통과한_내_인증이면_세션에_연결한다`, `다회독_첫_세션처럼_인증의_회차가_달라도_연결한다`, `남의_인증이나_없는_번호면_연결하지_않고_저장은_성공한다`, `통과하지_못한_인증이면_연결하지_않는다`, `이미_다른_세션에_쓰인_인증이면_연결을_바꾸지_않는다`, `인증_번호가_없으면_인증을_찾지_않는다` | 목 | 세션에 사진 인증 연결 | `photoVerificationId`가 내 것·남의 것·없음·FAILED·이미 사용 | 내 PASSED 미사용 인증만 연결, 아니면 무시하고 저장 성공 | [reading/rules.md](../domains/reading/rules.md#5-독서-인증) |
| TC-READ-07 | `ReadingSessionServiceTest#문장이_있으면_세션_회차의_문장으로_저장하고_쪽_번호는_끝_페이지다`, `문장이_없어도_포트에_넘기고_빈_문장_판단은_포트가_한다`, `문장_규칙을_어기면_예외가_그대로_나가_세션_저장도_취소된다`; `ReadingSessionControllerTest#문장_규칙을_어기면_400_VALIDATION_ERROR와_문장_필드_오류를_돌려준다` | 목·컨 | 세션 문장과 한 트랜잭션 | 문장 있음·없음·500자 초과 | 쪽 번호 = 끝 페이지로 저장, 위반이면 세션까지 취소·400 | [reading/rules.md](../domains/reading/rules.md#3-독서-세션) |
| TC-READ-08 | `ReadingStatsServiceTest` 7개 | 목 | 통계 기간과 기준일 | 날짜 없음, 지난주·지난달·지난 날, 형식 오류, 미래 날짜 | 주 월~일, 달은 주별, 하루는 시간대별, 위쪽 합계는 전체 누적, 형식 오류·미래 400 | [reading/rules.md](../domains/reading/rules.md#4-오늘통계) |
| TC-READ-09 | `CertificationVerifierTest` 4개, `CertificationServiceTest` 2개, `CertificationRepositoryTest` 2개 | 단·목·통 | 인증 판정과 재사용 비교 대상 | AI 429, AI 빈 결과, 세션에 쓴 인증과 같은 페이지, 최근 50건 | 429는 다른 검사 없이 통과·안내, 빈 결과는 확인 불가, 세션에 연결된 내 PASSED 최근 50건만 비교 | [reading/rules.md](../domains/reading/rules.md#5-독서-인증) |
| TC-READ-10 | `GeminiRetryPolicyTest` 9개 | 단 | AI 다시 시도 | 429, 5xx, 연결 실패, 시간 초과, 4초 안·밖 실패 | 429는 확인 안 함, 5xx·연결 실패는 4초 안이면 1초 쉬고 한 번 더 (최대 2번), 시간 초과는 다시 시도 안 함 | [reading/rules.md](../domains/reading/rules.md#5-독서-인증) |
| TC-READ-11 | `BookRecommendationServiceTest` 10개 | 목 | 책 추천 | 빈 서재, 30권 넘는 서재, YES24에 없는 후보, 제목 일부·완전 일치, AI·YES24 실패, 서재 변화 | 빈 서재는 AI 미호출, 상태 순서로 30권, 3권까지, 실패면 빈 목록, 하루·10분 캐시, 책이 바뀌면 새로 추천 | [reading/rules.md](../domains/reading/rules.md#6-책-추천) |
| TC-READ-12 | `GeminiBookRecommenderTest` 6개 | 단 | AI 추천 답 해석 | JSON 배열, 코드 블록, 깨진 답, 제목 없는 항목, 긴 이유 | 읽거나 빈 목록, 이유 60자·후보 6권으로 자름, 프롬프트에 상태·제목·저자 | [reading/rules.md](../domains/reading/rules.md#6-책-추천) |

### 2.4 독후활동·커뮤니티 (REV)

| TC ID | 테스트 클래스#메서드 | 레벨 | 검증 규칙/시나리오 | 입력/조건 | 기대 결과 | 규칙 문서 |
|---|---|---|---|---|---|---|
| TC-REV-01 | `SentenceServiceTest` 9개 | 단 | 문장 저장·수정 | 서버 UTC, 남의 회차·문장, 빈·긴 내용, 쪽 번호 범위, 모든 회차 상태, 세션 문장 | 날짜는 한국 날짜, 남의 것 404, 1~500자, 쪽 번호는 책 안, 완독 전에도 저장, 세션 빈 문장은 건너뜀 | [review/rules.md](../domains/review/rules.md#1-문장과-모음집) |
| TC-REV-02 | `SentenceCollectionAssemblerTest` 5개, `SentenceCollectionServiceTest` 4개 | 단 | 문장 모음집 | 날짜별 묶음, 쪽 번호 없는 문장, 시작일 없음, 남의 모음집 | 날짜별·쪽순(쪽 없음은 끝), 일차 계산, 읽는 중에도 내 모음집 조회, 공개는 회차 `isPublic` | [review/rules.md](../domains/review/rules.md#1-문장과-모음집) |
| TC-REV-03 | `ReviewServiceTest#createNeedsACompletedRound`, `createCopiesIsbnAndDefaultsToPublic`, `secondCreateIsRejected`, `concurrentCreateBecomesConflict`, `otherIntegrityErrorIsNotReportedAsDuplicate`, `ratingAndOneLineRules`, `patchKeepsOmittedFieldsAndEmptyOneLineClearsIt`, `anotherUsersReviewLooksMissing` | 단 | 리뷰(별점·한줄평) 작성·수정 | 완독 없음, 두 번째 생성, 동시 생성, 별점·한줄평 위반, 빈 한줄평 | 409 `READING_NOT_COMPLETED`·`REVIEW_ALREADY_EXISTS`, 기본 공개, 빈 문자열은 한줄평 삭제, 남의 리뷰 404 | [review/rules.md](../domains/review/rules.md#2-리뷰별점한줄평) |
| TC-REV-04 | `ReviewServiceTest#createKeepsIsbnOfMaxLengthAndDropsLongerOne`, `updateDropsTooLongIsbn`; `ReviewSocialServiceTest#isbnFollowsTheLibraryNormalization` | 단 | 리뷰 ISBN | 20자, 21자 ISBN, 서재와 같은 정규화 | 20자 넘으면 ISBN 없이 저장, 정규화 규칙 일치 | [review/rules.md](../domains/review/rules.md#2-리뷰별점한줄평) |
| TC-REV-05 | `ReviewServiceTest#deleteRemovesLikesAndReportsBeforeTheReview`, `deleteOfMissingReviewIsNotFound`, `deleteOfSomeoneElsesReviewIsNotFoundAndDeletesNothing`, `blindedReviewCanStillBeDeletedByItsAuthor` | 단 | 리뷰 삭제 | 없는 리뷰, 남의 리뷰, 블라인드된 내 리뷰 | 좋아요·신고 먼저 삭제, 404, 블라인드여도 작성자는 삭제 | [review/rules.md](../domains/review/rules.md#2-리뷰별점한줄평) |
| TC-REV-06 | `BookReportServiceTest` 7개 | 통 | 독후감 | 작성자·남의 사용자, 2000자, 미완독 회차, 빈 수정, 같은 요청의 리뷰 롤백, 동시 생성 | 남은 공개여도 404, 앞뒤 공백 뺀 2000자, 미완독 거절, 실패하면 같은 요청의 리뷰도 롤백, 동시 생성 409·1개 | [review/rules.md](../domains/review/rules.md#3-독후감) |
| TC-REV-07 | `ReadingReviewServiceTest` 8개 | 단 | 독후활동 통합 저장 (`PUT /api/reading-records/{id}/review`) | 빈 조회, 미완독, 첫 저장, 2회차, `bookReport` 생략·null, 공개만 변경, 내용 변경 | 없으면 null, 미완독 거절, 키 없으면 유지·null이면 삭제, 내용이 바뀔 때만 `revision` +1, 남의 회차 404 | [review/rules.md](../domains/review/rules.md#3-독후감) |
| TC-REV-08 | `ReviewSocialServiceTest#cannotLikeOwnReview`, `likeTwiceCountsOnce`, `hiddenReviewsCannotBeLikedOrReported`, `reportAddsToCountWithThreshold`, `reportRules`, `ratingSummaryFillsEveryStarAndRoundsTheAverage` | 단 | 좋아요·신고·별점 통계 | 내 리뷰, 두 번 좋아요, 숨긴 리뷰, 기준 수 신고, `OTHER` 상세 | 내 리뷰 400, 중복 무시, 숨긴 리뷰 거절, 기준 이상 블라인드, 별점 1~5칸 채움·평균 반올림 | [review/rules.md](../domains/review/rules.md#4-한줄평-목록좋아요신고) |
| TC-REV-09 | `ReviewReportLimitTest` 7개 | 통 | 하루 신고 20번 (한국 날짜) | 21번째, 어제 신고, 오늘 0시 이후, 거절된 신고, 다른 사용자, 동시 신고 | 429·흔적 없음, 어제는 안 셈, 거절은 안 셈, 동시에도 한도 유지 | [review/rules.md](../domains/review/rules.md#4-한줄평-목록좋아요신고) |
| TC-REV-10 | `ReviewAdminLikeTest` 6개 | 통 | 관리자 신고 목록·블라인드와 동시 좋아요 | 정렬·필터·페이지, 해제, 신고 없이 블라인드, 비관리자, 여러 사용자 동시 좋아요 | 해제하면 신고 수 0·기록 유지, 반복 블라인드는 처음 시각 유지, 비관리자 403, 좋아요 수 정확 | [review/rules.md](../domains/review/rules.md#4-한줄평-목록좋아요신고) |
| TC-REV-11 | `CommunityServiceTest` 6개 | 단 | 완독자 커뮤니티 접근과 항목 | 잠김, ISBN 없는 책, 완독 회차, 비공개·미완독 회차 | 요약은 잠겨도 보임, ISBN 없으면 커뮤니티 없음, 완독자만 항목, 회차마다 항목 | [review/rules.md](../domains/review/rules.md#5-완독자-커뮤니티) |
| TC-REV-12 | `CommunityReportTest` 15개 | 통 | 커뮤니티 신고·블라인드·숨김 | 독후감 3번 신고, 문장 블라인드, 작성자 수정, 오래된 엔티티 저장, 동시 신고, 하루 한도, 잘못된 사유, 정지 회원, 글 삭제, 탈퇴 신고자, 관리자 블라인드 | 3번째 신고에 블라인드·커뮤니티에서 숨김, 빈 회차는 사라짐, 작성자는 보임·수정해도 유지, 신고 수 정확, 정지 중에만 숨김, 글 삭제 시 신고도 삭제 | [review/rules.md](../domains/review/rules.md#5-완독자-커뮤니티) |
| TC-REV-13 | `ReviewCleanupServiceTest` 2개 | 단 | 탈퇴·책 삭제 때 review 정리 | 탈퇴, 책 삭제 | 좋아요 수 보정 뒤 좋아요 삭제, 그 책의 독후활동 전부 삭제 | [user/rules.md](../domains/user/rules.md#5-회원-탈퇴) |

### 2.5 보상 (RWD)

| TC ID | 테스트 클래스#메서드 | 레벨 | 검증 규칙/시나리오 | 입력/조건 | 기대 결과 | 규칙 문서 |
|---|---|---|---|---|---|---|
| TC-RWD-01 | `ReadingSessionRewardServiceTest` 8개 | 목 | 독서 완료 보상 처리 | 첫 요청, 재요청, 사진 인증 세션, 인증 조회 실패, 남의·없는 세션, 3분 미만, 정확히 3분 | 경험치·퀘스트·D-day를 세션 종료 날짜로 처리, 재요청은 처음 내역, 사진 +20 한 번, 조회 실패면 기본만, `REWARD_005`, `REWARD_007` | [reward/rules.md](../domains/reward/rules.md#1-독서-완료-보상) |
| TC-RWD-02 | `ReadingSessionRewardTransactionTest` 3개, `CertificationPhotoCheckerTest` 5개 | 단·목 | 사진 인증 보상 대상과 트랜잭션 순서 | 인증 조회 DB 오류, 지급 실패, AI 확인 통과·429 통과·미연결·FAILED·세션 번호 없음 | 조회는 보상 트랜잭션 전, 조회 실패해도 기본 보상 커밋, 지급 실패면 롤백, AI 확인 PASSED만 대상 | [reward/rules.md](../domains/reward/rules.md#2-경험치) |
| TC-RWD-03 | `ReadingRewardSettlementServiceTest` 5개, `ReadingRewardSettlementDbTest` 8개 | 목·통 | 받지 못한 보상 정산 | 10분~7일 세션, 짧은·7일 넘은·10분 안 된 세션, 12개, 실패, 완료 화면과 동시, 보상·D-day 조회 | 최대 10개 순서대로 지급, 대상 아님은 건너뜀, 실패하면 멈추고 다음 조회로, 한 번만 지급, 정산 뒤 방어권 판단 | [reward/rules.md](../domains/reward/rules.md#받지-못한-보상-정산) |
| TC-RWD-04 | `ExperiencePolicyTest` 7개 | 단 | 시간·쪽수 경험치 | 30초 경계, 분당 5쪽 초과, 부스터 비율 | 30초 이상 1분 반올림, 쪽수는 분당 5쪽까지, 부스터는 적용 시간 비율만큼 2배, 잘못된 입력 거부 | [reward/rules.md](../domains/reward/rules.md#2-경험치) |
| TC-RWD-05 | `LevelPolicyTest` 6개, `RewardAccountTest` 6개, `RewardServiceTest#레벨_이름과_다음_이름을_함께_준다`, `마지막_구간이면_다음_이름은_비어_있다`, `다음_레벨_승급_보상을_함께_준다`, `알려준_값은_실제로_레벨이_오를_때_받는_재화와_같다` | 단·목 | 레벨·승급 보상·재화 | 레벨별 필요·누적 경험치, 여러 레벨 한 번에, 재화 부족, 0 이하 금액 | Lv.1 80 ~ Lv.19 450, 승급 보상 합산, 레벨 이름 구간, `REWARD_001`, 최고 연속 기록은 줄지 않음 | [reward/rules.md](../domains/reward/rules.md#레벨) |
| TC-RWD-06 | `UserBuffTest` 9개, `RewardServiceBoosterTest` 6개 | 단·목 | 부스터 적용 시간 | 독서가 남은 시간보다 김·짧음, 오래 멈춤, 며칠 전, 독서 도중·뒤에 켬, 여러 개 | 읽은 시간에만 적용, 남으면 다음 독서로, 켠 뒤 시간까지만, 비율만큼 추가, 계정 잠근 뒤 조회 | [reward/rules.md](../domains/reward/rules.md#3-경험치-부스터) |
| TC-RWD-07 | `BoosterServiceTest` 8개, `BoosterControllerTest` 7개, `BoosterUseConcurrencyTest` 5개 | 목·컨·통 | 부스터 사용과 중복 사용 방지 | 보유 0, `ownedBoosters` 일치·불일치·음수·정수 아님·없음, 응답 끊긴 재전송, 동시 요청 | 30분 버프 추가, `REWARD_006`, 불일치 409 `REWARD_008`, 겹침 409 `CONCURRENCY_001`, 잘못된 값 400, 개수 없으면 비교 안 함 | [reward/rules.md](../domains/reward/rules.md#3-경험치-부스터) |
| TC-RWD-08 | `RewardServiceTest#보상_조회는_잠그지_않고_읽은_계정을_바꾸지_않는다`, `연속_일수는_계정의_사본이_아니라_달력으로_계산한_값을_돌려준다`, `놓친_날을_방어권으로_정산한_뒤에_연속_일수를_계산한다` | 목 | 보상 조회 | `GET /api/rewards` | 잠그지 않음·저장 안 함, 연속 일수는 달력 계산, 방어권 정산 뒤 계산 | [reward/rules.md](../domains/reward/rules.md#6-방어권과-연속-독서) |
| TC-RWD-09 | `StreakServiceTest` 8개, `StreakCalculatorTest` 4개 | 목·단 | 방어권 정산과 연속 계산 | 놓친 날, 방어권 부족, 연속 0, 어제까지 기록, 방어 날을 읽음으로 | 빈 날마다 1개 사용, 모자라면 멈춤, 연속 0이면 안 씀, 방어 → 읽음이면 1개 환불, 오늘 안 읽었으면 어제까지 | [dday/rules.md](../domains/dday/rules.md#3-연속-일수와-방어권) |
| TC-RWD-10 | `QuestServiceTest` 8개, `UserQuestTest` 4개, `DailyQuestPickerTest` 3개 | 목·단 | 일일 퀘스트 출제·진행·지급 | 한 세션·여러 세션 달성, 이미 받음, 지난 주 세션, 항상 출제 퀘스트 | 달성하면 바로 지급, 한 번만, 지난 날짜는 새로 만들지 않음, 3개 출제(항상 포함 + 랜덤), `QUEST_001`·`QUEST_002` | [reward/rules.md](../domains/reward/rules.md#4-일일-퀘스트) |
| TC-RWD-11 | `WeeklyQuestTest` 6개, `WeeklyQuestSeederTest` 3개 | 통·목 | 주간 퀘스트 | 첫 조회, 다음 날, 한국 주 경계, 5번 독서, 지난 주 세션, 동시 첫 요청 | 일일 3개 + 주간 3개, 월요일 0시 기준, 한 번만 지급·이력에 퀘스트 번호, 한 벌만 생성 | [reward/rules.md](../domains/reward/rules.md#주간-퀘스트) |
| TC-RWD-12 | `DailyQuestSeederTest` 3개, `ShopItemSeederTest` 3개 | 목 | 퀘스트·상품 기본 데이터 넣기 | 빈 테이블, 코드 없는 행, 값 변경, 같은 이름 상품 | 모두 추가, 제목으로 코드 채움, 기존 행 갱신, 있는 상품은 그대로 | [reward/rules.md](../domains/reward/rules.md#상품-shopitemseeder) |
| TC-RWD-13 | `ShopServiceTest` 13개, `ShopControllerTest` 7개, `ShopPurchaseConcurrencyTest` 6개 | 목·컨·통 | 상점 구매와 중복 구매 방지 | 수량 0·100, 재화 부족, 총액 int 초과, 무료 상품, 판매 중지, `ownedQuantity` 일치·불일치·음수·128 이상, 재전송, 동시 요청 | 가격×수량 차감·묶음×수량 지급, `REWARD_001`, `SHOP_001`, 불일치 409 `SHOP_002`, 겹침 `CONCURRENCY_001`, 한 번만 처리 | [reward/rules.md](../domains/reward/rules.md#5-상점) |
| TC-RWD-14 | `RewardLedgerTest` 6개, `RewardAccountCreationTest` 4개, `RewardAccountConcurrentCreationTest` 2개 | 목·통 | 보상 계정 잠금과 동시 생성 | 계정 있음·없음, 동시 첫 요청, 잠금 대기 초과 | 연결 1개로 생성 후 잠금, 하나만 생성, 이력에 대상 id, 대기 초과 `CONCURRENCY_001` | [reward/rules.md](../domains/reward/rules.md#7-동시성) |
| TC-RWD-15 | `RankingServiceTest` 9개, `RankingQueryTest` 8개 | 목·통 | 주간 랭킹 순위 | 동점, 상위 30명 밖, 0점, 제외 대상, 닉네임 없음, 정지 해제 | 같은 순위·다음 건너뜀, 내 순위 따로, 0점·제외면 `null`, 제외자가 많아도 30명 채움, 인덱스 생성 | [reward/rules.md](../domains/reward/rules.md#8-주간-랭킹) |
| TC-RWD-16 | `RankingWeekTest` 4개, `RewardRankingTargetCheckerTest` 6개, `RewardUserNicknameReaderTest` 2개 | 단·목 | 랭킹 주 경계와 대상 | 월요일 0시, 일요일 23:59, 서버 UTC, 관리자·정지·무기한·끝난 정지 회원 | 한국 시간 주, 관리자·정지 중 제외, 끝나면 다시 대상, 없는 회원 제외 | [reward/rules.md](../domains/reward/rules.md#8-주간-랭킹) |
| TC-RWD-17 | `ReadingSessionRepositoryReaderTest` 3개 | 목 | 보상이 읽는 세션 정보 | 내 세션, 남의 세션, 없는 세션 | 내 것만 시간·쪽수·종료 시각 전달 | [reward/rules.md](../domains/reward/rules.md#1-독서-완료-보상) |
| TC-RWD-18 | `RewardCleanupServiceTest` 1개 | 목 | 탈퇴 시 보상 데이터 삭제 | 탈퇴 이벤트 | 모두 지우고 계정은 마지막에 삭제 | [user/rules.md](../domains/user/rules.md#5-회원-탈퇴) |
| TC-RWD-19 | `RewardExceptionTest#공용_핸들러가_보상_에러_코드의_상태와_코드로_응답한다` | 단 | 보상 에러 코드 응답 형식 | `RewardErrorCode` 전체 | 코드마다 상태·코드·메시지 일치 | [api.md](../conventions/api.md#5-에러-코드-표) |

### 2.6 D-day (DDAY)

| TC ID | 테스트 클래스#메서드 | 레벨 | 검증 규칙/시나리오 | 입력/조건 | 기대 결과 | 규칙 문서 |
|---|---|---|---|---|---|---|
| TC-DDAY-01 | `DdayCalendarServiceTest` 3개 | 목 | 달력 기록 | 기록 없는 날, 방어로 막힌 날 | 읽음으로 새로 기록, 방어 → 읽음 변경, 방어 날만 방어로 봄 | [dday/rules.md](../domains/dday/rules.md#2-달력) |
| TC-DDAY-02 | `DdayServiceTest#조회하면_놓친_날을_먼저_정산하고_서버가_계산한_연속_일수를_준다`, `저장_요청의_달력_기록은_무시한다` | 목 | 조회 전 정산과 서버만 기록 | 조회, 저장 요청에 `records` 포함 | 정산 후 서버 계산 연속 일수, 클라이언트 기록 무시 | [dday/rules.md](../domains/dday/rules.md#2-달력) |
| TC-DDAY-03 | `DdayServiceTest#탈퇴_이벤트를_받으면_D_day_기록과_목표를_지운다` | 목 | 탈퇴 시 D-day 삭제 | 탈퇴 이벤트 | 기록·목표 삭제 | [user/rules.md](../domains/user/rules.md#5-회원-탈퇴) |

### 2.7 독서 알림 (REM)

| TC ID | 테스트 클래스#메서드 | 레벨 | 검증 규칙/시나리오 | 입력/조건 | 기대 결과 | 규칙 문서 |
|---|---|---|---|---|---|---|
| TC-REM-01 | `ReminderWeekTest` 5개 | 단 | 한국 날짜·주 기준 | 일요일 23:59, 월요일 0시, 서버 UTC | 주는 월요일 0시 시작, 서버 시간대와 무관 | [reminder/rules.md](../domains/reminder/rules.md#4-날짜-기준) |
| TC-REM-02 | `ReminderStatusServiceTest` 3개 | 단 | 알림용 상태 계산 | 오늘 안 읽음, 서버 UTC | 종료 시각으로 오늘·이번 주 분 계산(초 합 뒤 내림), 방어권도 한국 날짜 | [reminder/rules.md](../domains/reminder/rules.md#4-날짜-기준) |
| TC-REM-03 | `ReminderDbTest` 5개, `ReminderControllerTest` 3개 | 통·컨 | 알림 설정 저장 | 저장 전 조회, 저장·재저장, 주간 목표 30분 미만·범위 밖, 값 누락, 탈퇴 | 기본값(행 없음), 다시 저장하면 수정, 범위 밖·누락 400, 탈퇴하면 그 회원 설정만 삭제, 이번 주 내 세션만 조회 | [reminder/api.md](../domains/reminder/api.md) |

## 3. TC 요약

| 도메인 | TC 수 | TC ID |
|---|---|---|
| 공통 | 7 | TC-COM-01 ~ 07 |
| 회원·인증 | 16 | TC-USER-01 ~ 16 |
| 독서 | 12 | TC-READ-01 ~ 12 |
| 독후활동·커뮤니티 | 13 | TC-REV-01 ~ 13 |
| 보상 | 19 | TC-RWD-01 ~ 19 |
| D-day | 3 | TC-DDAY-01 ~ 03 |
| 독서 알림 | 3 | TC-REM-01 ~ 03 |
| 합계 | 73 | 테스트 클래스 88개, 메서드 495개 |

## 4. 테스트가 없는 곳 (커버리지 빈칸)

테스트 파일에 해당 클래스·규칙을 검증하는 코드가 없는 것만 적었다. 다른 테스트를 지나가며 간접으로 실행될 수는 있다. 백엔드 테스트 보강은 [TODO-38](../known-issues.md#todo-38)에서 진행 중이다 (BE1 몫이 남음).

| 도메인 | 테스트가 없는 규칙·코드 | 규칙 문서 |
|---|---|---|
| reading | 도서 검색 (`BookSearchService`, `Yes24Client`): 세트 상품 제외, 출간일 변환, 페이지 크기 1~50, YES24 404 처리 | [1절](../domains/reading/rules.md#1-도서-검색과-서재) |
| reading | 등록 필수값(제목·쪽수 1 이상), ISBN 정규화, 등록 때 1회차 생성, 서재 상태 필터 (`BookService.createBook`·`getBooks`) | [1절](../domains/reading/rules.md#1-도서-검색과-서재) |
| reading | 독서 기록(회차) 전체 (`ReadingRecordService`, `ReadingRecord`): 상태 전환, 페이지 범위, 자동 완독, 완독 후 수정 불가, 진행 중 회차 1개(409), 메모 200자, 하루 목표 | [2절](../domains/reading/rules.md#2-독서-기록회차) |
| reading | 세션 페이지 범위(시작 ≥ 0, 끝 ≥ 시작, 끝 ≤ 전체 쪽수), 붙을 회차 선택, 현재 페이지가 뒤로 가지 않음 | [3절](../domains/reading/rules.md#3-독서-세션) |
| reading | 오늘 독서 분 30초 반올림 (`TodayReadingService`) | [4절](../domains/reading/rules.md#4-오늘통계) |
| reading | 인증의 글자 수 부족(20자), 쪽 번호 ±3쪽, 문장 확인 60%, 같은 사진 90% 유사도 계산 자체, 남의 회차 404, 사진 10MB | [5절](../domains/reading/rules.md#5-독서-인증) |
| review | 목록 페이지 `size` 1~50 검증 (`Paging`), 별점 통계에 비공개 리뷰 포함 여부 | [6절](../domains/review/rules.md#6-공통) |
| dday | 목표 규칙: 최대 30개, 제목 1~100자, 목표 권수 1~999, 완료 권수 범위, 보낸 목록 기준 추가·수정·삭제 | [1절](../domains/dday/rules.md#1-목표) |
| reminder | 알림 7종 계획·겹침 규칙·금지 시간·다시 예약 (앱 `features/reminder/buildReminderPlan.ts`, `reminderScheduler.ts`) | [1~3절](../domains/reminder/rules.md#1-알림-목록) |
| user | 가입 입력 규칙: 비밀번호 문자 종류 2종 이상, 허용·금지 문자, 비밀번호 ≠ 이메일·닉네임, 닉네임 형식 (요청 검증). `auth.http`로만 확인 | [1절](../domains/user/rules.md#1-가입-정보) |
| user | 회원 관리자 API의 비관리자 403 (`/api/admin/users/**`). 리뷰 관리자 API는 TC-REV-10이 확인 | [6절](../domains/user/rules.md#6-관리자) |
| user | 비밀번호 재설정 웹 페이지 (`EmailPageController`, `GET·POST /email/reset`) | [4절](../domains/user/rules.md#4-비밀번호-재설정) |
| 공통 | 컨트롤러 계층: 요청 검증·응답 형식을 확인하는 컨트롤러 테스트는 4개(`ReadingSessionController`, `ReminderController`, `BoosterController`, `ShopController`)뿐. 나머지 API는 통합 테스트가 지나가는 경로만 확인 | [api.md](../conventions/api.md) |
| 공통 | PostgreSQL 전용 동작 (1.4절) | [testing.md](../conventions/testing.md#4-테스트) |
| 프론트 | **자동 테스트 없음.** `frontend/package.json`에 테스트 러너(Jest 등)와 `test` 스크립트가 없고, `frontend/src`에 `*.test.*`·`*.spec.*`·`__tests__` 파일이 없다. 타입 검사·린트·계약 검사만 있다 | — |

## 5. 수동 API 테스트 파일

`backend/http/*.http` (IntelliJ HTTP Client). 로그인 요청이 토큰을 변수에 저장하고 다음 요청이 쓴다. 테스트 계정 비밀번호는 문서에 적지 않는다 ([testing.md](../conventions/testing.md#로컬-테스트-계정)).

| 파일 | 요청 수 | 범위 |
|---|---|---|
| `auth.http` | 63 | 가입·로그인·`/api/me`·닉네임 변경, 가입 입력 오류(비밀번호 길이·문자 종류·공백·한글·특수문자, 이메일·닉네임 형식, 중복 409), 토큰 재발급·응답 끊김 허용·재사용 감지, 단일 기기 로그인, 로그아웃·전체 로그아웃, 비밀번호 변경·재설정(1회용 토큰, 재설정 페이지), 로그인·재설정 요청 429, 탈퇴 |
| `review.http` | 36 | 문장 기록·수정·삭제, 모음집·공개 설정, 리뷰 작성·조회·수정·삭제, 독후활동 통합 조회·저장, 독후감 조회·수정·삭제, 완독자 커뮤니티 요약·목록·상세, 한줄평 목록·별점 통계, 좋아요, 신고(리뷰·독후감·문장), 관리자 신고 목록·블라인드 |
| `admin-users.http` | 8 | 관리자 로그인, 회원 목록·검색·상세, 기한 있는·무기한 정지, 정지 해제, 역할 변경 |
| `reminder.http` | 4 | 로그인, 알림용 상태 조회, 알림 설정 저장, 주간 목표 범위 밖 400 |
| `book-recommendation.http` | 2 | 로그인, 서재 기반 추천 도서 |

수동 파일이 없는 API: 서재·검색·독서 기록·세션·인증(reading), 보상·퀘스트·상점·부스터·랭킹(reward), D-day. 이 API들은 앱 화면과 자동 테스트로 확인한다.
