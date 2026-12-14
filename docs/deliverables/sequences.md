> 기준: main@cac7097 · 최종 확인: 2026-12-15 · 담당: 전체

# 시퀀스 다이어그램

책다듬이의 주요 흐름을 앱 화면부터 DB·외부 API까지 코드 그대로 따라 그렸다.

- 참여자는 앱의 화면·훅·API 모듈, 백엔드의 Controller·Service·port·Repository, DB, 외부 API 수준이다.
- 파란 상자(`rect`)는 한 DB 트랜잭션이다. 트랜잭션 밖에서 하는 일(BCrypt 비교, AI 호출, 메일 발송)은 note로 적었다.
- 수치(토큰 만료 시간, 보상 경험치 등)는 다시 쓰지 않는다. 각 도메인 문서를 본다.
- 계층·도메인 연결 전체 그림은 [architecture.md](../architecture.md)에 있다.

## 목차

| 번호 | 흐름 | 주요 API |
|---|---|---|
| 1 | 로그인 | `POST /api/auth/login` |
| 2 | 요청마다 JWT 검증 | 모든 인증 API |
| 3 | 401 → 토큰 재발급 후 재시도 | `POST /api/auth/refresh` |
| 4 | 단일 기기 로그인 (스펙 018) | `POST /api/auth/login` · `POST /api/auth/refresh` |
| 5 | 회원가입 | `POST /api/auth/signup` |
| 6 | 비밀번호 재설정 메일 | `POST /api/auth/password/reset-request` · `/email/reset` |
| 7 | 책 검색 → 서재 등록 | `GET /api/books/search` · `POST /api/books` |
| 8 | 독서 세션 저장 | `POST /api/reading-sessions` |
| 9 | 독서 완료 화면 보상 지급 | `POST /api/rewards/reading-sessions/{id}` |
| 10 | 받지 못한 보상 정산 (스펙 023) | `GET /api/rewards` · `GET /api/dday` |
| 11 | 독서 인증 사진 → 사진 인증 보상 | `POST /api/reading-records/{id}/certifications` |
| 12 | 리뷰 신고 → 관리자 블라인드 | `POST /api/reviews/{id}/reports` · `PATCH /api/admin/reviews/{id}/blind` |
| 13 | 상점 구매 → 부스터 사용 | `POST /api/shop/items/{id}/purchase` · `POST /api/rewards/boosters/use` |
| 14 | 회원 탈퇴 → 도메인별 정리 | `DELETE /api/me` |
| 15 | 독서 알림 로컬 예약 | `GET /api/me/reminder-status` |

---

## 1. 로그인

비밀번호 비교(BCrypt)는 DB 연결을 쥐지 않도록 트랜잭션 밖에서 하고, 토큰 발급만 짧은 트랜잭션으로 한다. 일반 회원은 로그인할 때 다른 기기의 세션을 끊는다(4절).

```mermaid
sequenceDiagram
    autonumber
    actor U as 사용자
    participant LS as LoginScreen
    participant AA as authApi
    participant TS as tokenStorage
    participant UC as UserController
    participant US as UserService
    participant LAL as LoginAttemptLimiter
    participant UR as UserRepository
    participant RTR as RefreshTokenRepository
    participant JTP as JwtTokenProvider
    participant DB as PostgreSQL

    U->>LS: 이메일·비밀번호 입력 후 로그인
    LS->>AA: login(email, password)
    AA->>UC: POST /api/auth/login (fetch, 토큰 없음)
    UC->>US: login(LoginCommand, 클라이언트 IP)
    US->>LAL: checkLoginAllowed(email, ip)
    US->>UR: findLoginCredential(email)
    UR->>DB: users 조회
    Note over US: BCrypt 비교는 트랜잭션 밖
    alt 회원 없음 또는 비밀번호 틀림
        US->>LAL: recordLoginFailure 후 checkLoginAllowed
        US-->>UC: InvalidCredentialsException 또는 TooManyAttemptsException
        UC-->>AA: 401 INVALID_CREDENTIALS 또는 429
        AA-->>LS: AuthApiError
    else 비밀번호 맞음
        US->>LAL: clearLoginFailures(email, ip)
        rect rgb(232, 242, 255)
            Note over US,DB: 트랜잭션 issueLoginTokens
            US->>UR: findByIdForUpdate(id) 회원 행 잠금
            US->>US: 비밀번호 해시가 그대로인지, 정지 중인지 다시 확인
            opt 일반 회원 (관리자는 건너뜀)
                US->>US: invalidateSessions - token_version 1 증가
                US->>RTR: deleteAllOfUser(userId)
            end
            US->>JTP: createAccessToken(userId, role, tokenVersion)
            US->>RTR: save(RefreshToken 해시, 만료 시각)
        end
        US-->>UC: IssuedTokens
        UC-->>AA: 200 accessToken, refreshToken
        AA-->>LS: LoginResponse
        LS->>TS: saveTokens (세션 번호 1 증가, SecureStore 저장)
        LS->>LS: rescheduleReminders 후 홈으로 resetRootTo
    end
```

코드 위치

- 앱: `frontend/src/features/fe2/screens/LoginScreen.tsx` · `frontend/src/api/authApi.ts` `login` · `frontend/src/utils/tokenStorage.ts` `saveTokens`
- 서버: `UserController.login` → `UserService.login` · `issueLoginTokens` · `invalidateSessions` · `issueTokens`
- 제한: `LoginAttemptLimiter` (`checkLoginAllowed` · `recordLoginFailure` · `clearLoginFailures`)
- 규칙: [user/rules.md](../domains/user/rules.md) 2·3절

## 2. 요청마다 JWT 검증

앱의 모든 API 모듈은 공통 Axios 클라이언트를 거친다. 서버 필터는 서명·만료와 함께 DB의 `token_version`을 비교한다. 버전이 다르면 인증 없이 통과시켜 Spring Security가 401을 낸다.

```mermaid
sequenceDiagram
    autonumber
    participant M as 도메인 API 모듈
    participant AC as apiClient 요청 인터셉터
    participant F as JwtAuthenticationFilter
    participant JTP as JwtTokenProvider
    participant TVC as TokenVersionChecker
    participant UR as UserRepository
    participant SEC as Spring Security 인가
    participant C as Controller

    M->>AC: apiClient.get 또는 post
    AC->>AC: 세션 번호 기록, getAccessToken
    AC->>F: 요청 + Authorization Bearer
    F->>JTP: parse(token) 서명·만료 확인
    alt 토큰 없음 또는 파싱 실패
        F->>F: 인증 정보 없이 진행
    else claims 있음
        F->>TVC: matches(userId, tokenVersion)
        TVC->>UR: findById(userId) 읽기 트랜잭션
        alt 조회 중 예외
            F-->>AC: 500 INTERNAL_ERROR (앱이 로그아웃하지 않게 401을 쓰지 않음)
        else 버전 불일치 또는 회원 없음
            F->>F: 경고 로그, 인증 정보 없이 진행
        else 일치
            F->>F: SecurityContext에 userId와 ROLE 설정
        end
    end
    F->>F: X-User-Id 헤더를 토큰 사용자로 바꾸고 조건부 요청 헤더 제거, no-store 헤더
    F->>SEC: filterChain.doFilter
    alt 인증이 필요한데 인증 정보 없음
        SEC-->>AC: 401 UNAUTHORIZED
    else /api/admin/** 인데 ADMIN 아님
        SEC-->>AC: 403 FORBIDDEN
    else 통과
        SEC->>C: 핸들러 실행 (CurrentUser 또는 X-User-Id로 사용자 확인)
        C-->>AC: 응답
    end
```

코드 위치

- 앱: `frontend/src/api/apiClient.ts` 요청 인터셉터
- 서버: `config/JwtAuthenticationFilter.doFilterInternal` · `wrap` · `config/JwtTokenProvider.parse` · `user/application/TokenVersionChecker.matches` · `config/SecurityConfig` (허용 경로, `/api/admin/**` 권한)
- reading 컨트롤러는 아직 `X-User-Id` 헤더로 사용자를 받는다. 필터가 클라이언트 값을 버리고 토큰 사용자로 채운다 ([TODO-16](../known-issues.md#todo-16))

## 3. 401 → 토큰 재발급 후 재시도

응답 인터셉터가 401을 받으면 Refresh Token으로 한 번 재발급하고 원래 요청을 다시 보낸다. 같은 세션에서 동시에 난 401은 재발급 하나를 함께 기다린다. 서버는 회원 행을 잠가 같은 회원의 재발급을 한 줄로 처리한다.

```mermaid
sequenceDiagram
    autonumber
    participant S as 화면·훅
    participant AC as apiClient 응답 인터셉터
    participant TS as tokenStorage
    participant UC as UserController
    participant US as UserService
    participant UR as UserRepository
    participant RTR as RefreshTokenRepository

    S->>AC: API 요청
    AC-->>AC: 401 응답 받음
    Note over AC: 재시도 조건 - 첫 시도, 보낸 세션이 지금 세션, Authorization 있음,<br/>INVALID_CREDENTIALS 아님, /api/auth/ 아님 (비밀번호 변경과 모든 기기 로그아웃은 대상)
    AC->>AC: refreshRequest가 없으면 만들고, 있으면 같은 Promise를 기다림
    AC->>TS: getRefreshToken
    AC->>UC: POST /api/auth/refresh (인터셉터 없는 axios)
    UC->>US: refresh(rawRefreshToken)
    rect rgb(232, 242, 255)
        Note over US,RTR: 트랜잭션 (401 예외에도 롤백하지 않음)
        US->>RTR: findUserIdByTokenHash
        US->>UR: findByIdForUpdate 회원 행 잠금
        US->>RTR: findByTokenHash
        alt 토큰 없음 또는 만료
            US-->>UC: UnauthorizedException
        else 폐기된 토큰이고 허용 조건 충족 (스펙 018)
            US->>RTR: 교체 때 내준 토큰 삭제
            US->>RTR: 새 토큰 저장, 허용 사용 시각 기록
        else 폐기된 토큰 (그 밖, 재사용 감지)
            US->>US: invalidateSessions - 버전 증가, Refresh 전부 삭제
            US-->>UC: UnauthorizedException (변경은 커밋)
        else 정상
            US->>RTR: 새 토큰 저장, 기존 토큰 폐기 표시와 replacedById 기록
        end
    end
    alt 200
        UC-->>AC: 새 accessToken, refreshToken
        AC->>TS: replaceTokens(session, ...) 그사이 세션이 바뀌었으면 버림
        AC->>AC: Authorization 바꿔 원래 요청을 한 번 재시도
        AC-->>S: 재시도 응답
    else 401 또는 403
        UC-->>AC: 거절
        AC->>AC: endSession - notifySessionEnding, clearTokensOf
        AC->>AC: 만료 토스트, 로그인 화면으로 resetRootTo
        AC-->>S: 원래 401 오류
    else 네트워크 오류 또는 5xx
        AC-->>S: 오류 그대로 (토큰 유지, 다음 요청에서 다시 시도)
    end
```

코드 위치

- 앱: `frontend/src/api/apiClient.ts` `refreshAccessToken` · `endSession` · 응답 인터셉터 · `frontend/src/utils/tokenStorage.ts` `replaceTokens` · `clearTokensOf` · `frontend/src/utils/sessionEvents.ts` `notifySessionEnding`
- 서버: `UserController.refresh` → `UserService.refresh` · `lockOwner` · `findUnusedReplacement` · `invalidateSessions`, 도메인 `RefreshToken.replaceWith` · `canUseGrace` · `useGrace`
- 규칙: [user/rules.md](../domains/user/rules.md) 2절, 설계: [스펙 018 design](../specs/018-single-device-login/design.md)

## 4. 단일 기기 로그인 (스펙 018)

일반 회원이 새 기기에서 로그인하면 `token_version`이 올라가고 Refresh Token이 모두 지워진다. 기존 기기는 다음 요청에서 401을 받고, 재발급도 "토큰 없음" 401이라 로그인 화면으로 간다. 관리자는 여러 기기를 허용한다.

```mermaid
sequenceDiagram
    autonumber
    participant A as 기존 기기 앱
    participant B as 새 기기 앱
    participant F as JwtAuthenticationFilter
    participant US as UserService
    participant DB as users·refresh_tokens

    B->>US: POST /api/auth/login (일반 회원)
    rect rgb(232, 242, 255)
        US->>DB: 회원 행 잠금
        US->>DB: token_version 1 증가, 이 회원의 Refresh Token 전부 삭제
        US->>DB: 새 Refresh Token 저장
    end
    US-->>B: 새 버전의 Access Token, Refresh Token
    A->>F: GET /api/... (이전 버전 Access Token)
    F->>DB: token_version 비교 - 다름
    F-->>A: 401 (인증 정보 없음)
    A->>US: POST /api/auth/refresh (이전 Refresh Token)
    US->>DB: 토큰 해시 조회 - 없음
    US-->>A: 401
    A->>A: endSession - 토큰 삭제, 토큰 삭제 리스너가 알림 취소, 로그인 화면
```

코드 위치

- 서버: `UserService.issueLoginTokens` (`Role.ADMIN`이면 `invalidateSessions` 건너뜀) · `UserService.refresh`
- 앱: 3절과 같음. 토큰이 지워지면 `ReminderSync`의 `onTokensCleared`가 `cancelAllReminders`를 부른다
- 설계: [스펙 018 design](../specs/018-single-device-login/design.md)

## 5. 회원가입

가입 때는 메일을 보내지 않는다. 앱은 가입이 끝나면 같은 이메일·비밀번호로 바로 로그인 API를 불러 토큰을 받는다.

```mermaid
sequenceDiagram
    autonumber
    actor U as 사용자
    participant SS as SignupScreen
    participant AA as authApi
    participant UC as UserController
    participant US as UserService
    participant UR as UserRepository
    participant DB as PostgreSQL

    U->>SS: 이메일·닉네임·비밀번호 입력
    SS->>AA: signup(...)
    AA->>UC: POST /api/auth/signup
    Note over UC: Bean Validation - 비밀번호·닉네임 정책
    UC->>US: signup(SignupCommand)
    rect rgb(232, 242, 255)
        US->>UR: findByEmail, existsByNicknameIgnoreCase
        UR->>DB: users 조회
    end
    alt 중복
        US-->>UC: DuplicateEmailException 또는 DuplicateNicknameException
        UC-->>AA: 409
    else 중복 없음
        Note over US: BCrypt 해시는 트랜잭션 밖
        rect rgb(232, 242, 255)
            US->>UR: save(User, Role.USER)
        end
        opt 동시에 가입해 유니크 제약 위반
            US->>UR: 중복 다시 조회해 어느 값인지 구분
        end
        US-->>UC: UserAccount
        UC-->>AA: 201
        SS->>AA: login(email, password)
        Note over SS,AA: 이후는 1절 로그인과 같음
        SS->>SS: saveTokens, rescheduleReminders, 홈으로 이동
    end
```

코드 위치

- 앱: `frontend/src/features/fe2/screens/SignupScreen.tsx` · `frontend/src/api/authApi.ts` `signup` · `login`
- 서버: `UserController.signup` → `UserService.signup` · `rejectDuplicate`, 검증 `user/presentation/validation/*`
- 규칙: [user/rules.md](../domains/user/rules.md) 1절

## 6. 비밀번호 재설정 메일 (Gmail SMTP)

재설정 요청은 앱에서 하고, 새 비밀번호 입력은 메일 링크로 연 브라우저에서 서버가 직접 그린 HTML 폼으로 한다. 메일을 보내는 동안 DB 연결을 쥐지 않는다.

```mermaid
sequenceDiagram
    autonumber
    actor U as 사용자
    participant FP as ForgotPasswordScreen
    participant AA as authApi
    participant UC as UserController
    participant US as UserService
    participant LAL as LoginAttemptLimiter
    participant PRT as PasswordResetTokenRepository
    participant N as PasswordResetNotifier
    participant OM as OutboundMail
    participant GM as Gmail SMTP
    participant BR as 브라우저
    participant EP as EmailPageController

    U->>FP: 이메일 입력
    FP->>AA: requestPasswordReset(email)
    AA->>UC: POST /api/auth/password/reset-request
    UC->>US: requestPasswordReset(email, 클라이언트 IP)
    US->>LAL: consumePasswordResetRequest(email, ip)
    rect rgb(232, 242, 255)
        US->>PRT: 회원이 있으면 새 토큰 해시 저장
    end
    alt 가입하지 않은 이메일
        US-->>UC: 아무것도 하지 않음
    else 회원 있음
        Note over US,GM: 트랜잭션 밖에서 발송
        US->>N: send(email, rawToken) - SmtpPasswordResetNotifier
        N->>OM: send(to, 제목, 본문 + 재설정 링크) - SmtpOutboundMail
        OM->>GM: JavaMailSender 발송 (STARTTLS)
        alt 발송 실패
            US->>PRT: 새 토큰만 삭제
            US-->>UC: 예외 (이전 링크는 그대로)
        else 발송 성공
            rect rgb(232, 242, 255)
                US->>PRT: 먼저 만든 미사용 토큰들을 사용 처리
            end
        end
    end
    UC-->>AA: 204 (회원 여부와 관계없이 같음)
    GM-->>U: 재설정 메일
    U->>BR: 메일 링크 열기
    BR->>EP: GET /email/reset?token=...
    EP-->>BR: 새 비밀번호 입력 HTML 폼
    BR->>EP: POST /email/reset (폼)
    EP->>US: resetPassword(token, newPassword)
    rect rgb(232, 242, 255)
        US->>PRT: findByTokenHash - 사용됨이나 만료면 거절
        US->>US: 새 비밀번호 검사, changePassword
        US->>US: invalidateSessions - 모든 기기 로그아웃
        US->>PRT: 토큰 사용 처리
    end
    EP-->>BR: 완료 페이지 또는 오류 메시지와 폼
```

코드 위치

- 앱: `frontend/src/features/fe2/screens/ForgotPasswordScreen.tsx` · `frontend/src/api/authApi.ts` `requestPasswordReset`
- 서버: `UserController.requestPasswordReset` → `UserService.requestPasswordReset` · `saveResetToken` · `discardResetToken` · `invalidateOlderResetTokens` · `resetPassword`
- 메일: `user/application/PasswordResetNotifier` → `user/infrastructure/SmtpPasswordResetNotifier`, `user/application/OutboundMail` → `user/infrastructure/SmtpOutboundMail`
- 링크 페이지: `user/presentation/EmailPageController` (`/email/**`는 인증 없이 허용). 앱용 JSON API `POST /api/auth/password/reset`도 같은 `resetPassword`를 부른다
- 규칙: [user/rules.md](../domains/user/rules.md) 3·4절

## 7. 책 검색(YES24) → 서재 등록

검색과 상세는 서버가 YES24 Open API를 대신 부른다(DB 저장 없음). 등록은 책 저장과 1회차 생성이 한 트랜잭션이고, 앱이 독서 설정을 두 번째 요청으로 저장한다.

```mermaid
sequenceDiagram
    autonumber
    actor U as 사용자
    participant SC as BookSearchScreen·BookRegisterScreen
    participant H as useBookSearch·useBookRegistration
    participant RA as readingApi
    participant BC as BookController
    participant BSS as BookSearchService
    participant Y as Yes24Client
    participant YES as YES24 Open API
    participant BS as BookService
    participant RRC as ReadingRecordController
    participant DB as PostgreSQL

    U->>SC: 검색어 입력 (또는 바코드 ISBN)
    SC->>H: 검색
    H->>RA: searchBooks(keyword, category, sort, page)
    RA->>BC: GET /api/books/search
    BC->>BSS: search(query, category, sort, page, pageSize)
    BSS->>Y: searchBooks(...)
    Y->>YES: GET /v1/goods/itemList
    YES-->>Y: 상품 목록
    BSS-->>RA: items, totalCount
    U->>SC: 책 선택
    RA->>BC: GET /api/books/search/{itemId}
    BC->>BSS: getDetail(itemId)
    BSS->>Y: getItemDetail(itemId)
    Y->>YES: GET /v1/goods/itemDetail
    BSS-->>RA: 상세 (전체 쪽수 포함)
    U->>SC: 등록 (현재 쪽, 목표, 공개 여부)
    H->>RA: registerBook
    RA->>BC: POST /api/books
    BC->>BS: createBook(userId, request)
    rect rgb(232, 242, 255)
        BS->>DB: existsByUserIdAndItemId - 있으면 409
        BS->>DB: saveAndFlush(Book) - 유니크 위반이면 409
        BS->>DB: ReadingRecord 1회차 저장 (읽기 전)
    end
    BC-->>RA: 201 책 + currentReading.recordId
    loop 실패하면 한 번 더 (최대 2번)
        RA->>RRC: PATCH /api/reading-records/{recordId} 공개·현재 쪽·목표
    end
    RA-->>SC: 등록 결과 (설정 저장 실패 여부 포함)
```

코드 위치

- 앱: `frontend/src/features/fe1/screens/BookSearchScreen.tsx` · `BookRegisterScreen.tsx`, 훅 `features/fe1/hooks/book/useBookSearch.ts` · `useBookRegistration.ts`, `features/fe1/api/readingApi.ts` `searchBooks` · `getCatalogBook` · `registerBook`
- 서버: `BookController` → `BookSearchService.search` · `getDetail` → `reading/infrastructure/yes24/Yes24Client`, `BookService.createBook`, `ReadingRecordController.update`
- 등록이 요청 2번인 문제: [ISSUE-BUG-20](../known-issues.md#issue-bug-20)
- 규칙: [reading/rules.md](../domains/reading/rules.md) 1·2절

## 8. 독서 세션 저장 (문장 함께 저장)

독서 종료 화면의 저장은 요청 한 번이다. 세션 저장, 회차 현재 페이지·완독 갱신, 독서 인증 연결, 인상 깊은 문장 저장이 한 트랜잭션이라 하나라도 실패하면 모두 취소된다. 보상은 여기서 주지 않는다(9절).

```mermaid
sequenceDiagram
    autonumber
    actor U as 사용자
    participant RE as ReadingEndScreen
    participant H as useReadingEnd
    participant RA as readingApi
    participant BRC as BookController·ReadingRecordController
    participant RSC as ReadingSessionController
    participant RSS as ReadingSessionService
    participant REPO as Book·ReadingRecord·ReadingSession·Certification Repository
    participant SSR as SessionSentenceRecorder port
    participant SNS as SentenceService
    participant DB as PostgreSQL

    U->>RE: 시간·쪽·문장 입력 후 저장
    RE->>H: saveReadingRecord
    H->>RA: saveReadingRecord(bookId, readingTime, startPage, endPage, sentence, photoVerificationId)
    RA->>BRC: GET /api/books/{bookId}
    opt 최근 회차가 완독이거나 회차 없음
        RA->>BRC: POST /api/books/{bookId}/reading-records (새 회차)
    end
    RA->>RSC: POST /api/reading-sessions
    RSC->>RSS: create(userId, request)
    rect rgb(232, 242, 255)
        Note over RSS,DB: 트랜잭션 하나
        RSS->>REPO: 내 책 조회 - 없으면 404
        RSS->>REPO: 최근 회차 - 없으면 1회차 생성, 완독이면 409
        RSS->>RSS: ReadingSession.of - 시간·쪽 범위 검증
        RSS->>RSS: record.applySession - 현재 페이지, 끝 쪽이면 완독
        RSS->>REPO: ReadingSession 저장
        opt photoVerificationId 있음
            RSS->>REPO: 내 인증이고 PASSED이고 아직 안 쓰였으면 세션에 연결
        end
        RSS->>SSR: record(userId, recordId, sentence, endPage)
        SSR->>SNS: recordFromSession - 빈 문장이면 저장 안 함
        SNS->>DB: sentences 저장
    end
    RSC-->>RA: 201 id(세션), readingRecordId, status
    RA-->>H: ReadingRecordResult (sessionId 포함)
    H->>H: 임시 저장 삭제, markReadingStopped (알림 다시 예약)
    RE->>RE: 독서 완료 화면으로 router.replace (sessionId 전달)
```

코드 위치

- 앱: `frontend/src/features/fe1/screens/ReadingEndScreen.tsx` · `features/fe1/hooks/reading/useReadingEnd.ts` `saveReadingRecord` · `features/fe1/api/readingApi.ts` `saveReadingRecord`
- 서버: `ReadingSessionController.create` → `ReadingSessionService.create` · `findOrStartCurrentRecord` · `linkCertification`
- port: `reading/application/port/SessionSentenceRecorder` → `review/infrastructure/SentenceServiceSessionSentenceRecorder` → `SentenceService.recordFromSession`
- 응답이 끊겨 다시 보내면 세션이 2건이 될 수 있음: [ISSUE-BUG-3](../known-issues.md#issue-bug-3)
- 규칙: [reading/rules.md](../domains/reading/rules.md) 3절, 결정: [decisions/0005](../decisions/0005-reading-session-api.md)

## 9. 독서 완료 화면 보상 지급

독서 완료 화면에 들어오면 세션 번호로 보상을 요청한다. 보상 계정 행을 잠그고, 경험치(부스터)·퀘스트·방어권·D-day 기록·레벨업을 한 트랜잭션으로 처리한다. 같은 세션을 다시 요청하면 처음 내역을 그대로 돌려준다.

```mermaid
sequenceDiagram
    autonumber
    participant RC as ReadingCompleteScreen
    participant H as useReadingComplete
    participant RWA as rewardApi
    participant C as ReadingSessionRewardController
    participant RSR as ReadingSessionRewardService
    participant PCC as PhotoCertificationChecker port
    participant L as RewardLedger
    participant RSRd as ReadingSessionReader port
    participant RS as RewardService
    participant QS as QuestService
    participant SK as StreakService
    participant DC as DdayCalendar port
    participant DB as PostgreSQL

    RC->>H: 화면 진입 (sessionId)
    H->>RWA: claimReadingSessionReward(sessionId) - 같은 세션은 한 번만 요청
    RWA->>C: POST /api/rewards/reading-sessions/{id}
    C->>RSR: grant(userId, sessionId)
    RSR->>PCC: isPhotoCertified - 트랜잭션 전, 실패하면 false
    rect rgb(232, 242, 255)
        Note over RSR,DB: 트랜잭션 grantInTransaction
        RSR->>L: lockAccount(userId) - reward_accounts 비관적 잠금
        RSR->>RSRd: findOwnSession - 없으면 404
        RSR->>RSR: 최소 시간 미만이면 거절
        RSR->>DB: reading_session_rewards 조회, 없으면 생성 (levelBefore)
        RSR->>L: isExperienceGranted(READING_COMPLETE, sessionId)
        alt 기본 보상 아직 안 받음
            RSR->>RS: grantReadingExperience - 부스터 버프 소비, 경험치 기록
            RS->>L: addExperienceFor - 레벨업이면 승급 재화도 기록
            RSR->>QS: recordReadingSession - 퀘스트 진행, 달성 퀘스트 자동 지급
            RSR->>SK: settleBefore(세션 날짜) - 놓친 날 방어권 정산
            RSR->>SK: refundShieldIfProtected - 그날이 방어였으면 1개 환불
            RSR->>DC: markRead(세션 날짜) - D-day 달력 읽음
            RSR->>RSR: reward.recordBase, recordLevelAfter
        end
        opt 사진 인증 세션이고 추가 보상 아직 안 받음
            RSR->>L: addExperienceFor(PHOTO_CERTIFICATION)
        end
        RSR->>SK: summarize - 연속 일수를 계정에 반영
    end
    RSR-->>C: 이 세션의 보상 내역 + 지금 레벨·경험치·재화
    C-->>RWA: 200 (다시 부르면 baseGranted=false, 처음 내역)
    H->>H: rescheduleReminders 후 알림 권한 요청 (처음이면)
    H->>RWA: getQuests - GET /api/quests
    alt 보상 요청 실패
        H-->>RC: 오류 상태, 다시 시도 버튼 (나중에 10절 정산으로도 지급)
    end
```

코드 위치

- 앱: `frontend/src/features/fe2/screens/ReadingCompleteScreen.tsx` · `features/fe2/hooks/useReadingComplete.ts` `requestReward` · `retryReward` · `features/fe2/api/rewardApi.ts` `claimReadingSessionReward`
- 서버: `ReadingSessionRewardController.grant` → `ReadingSessionRewardService.grant` · `grantInTransaction` · `grantBase`
- 같은 도메인: `RewardLedger.lockAccount` · `isExperienceGranted` · `addExperienceFor`, `RewardService.grantReadingExperience`, `QuestService.recordReadingSession`, `StreakService`
- port: `ReadingSessionReader` → `ReadingSessionRepositoryReader`, `PhotoCertificationChecker` → `CertificationPhotoChecker`, `DdayCalendar` → `RewardDdayCalendar` → `DdayCalendarService`
- 중복 방지: 계정 잠금 + `reward_transactions` 이력 확인 + UNIQUE 제약
- 규칙: [reward/rules.md](../domains/reward/rules.md) 1·2·3·7절, 결정: [decisions/0003](../decisions/0003-reward-on-complete-screen.md)

## 10. 받지 못한 보상 정산 (스펙 023)

완료 화면 요청이 실패했거나 앱이 꺼진 세션은 보상·D-day 조회 때 서버가 먼저 지급한다. 정산은 조회 트랜잭션 밖에서 세션마다 9절의 `grant`를 그대로 부른다.

```mermaid
sequenceDiagram
    autonumber
    participant SC as RewardScreen·HomeScreen·DdayScreen 등
    participant API as rewardApi·ddayApi
    participant RC as RewardController
    participant DCt as DdayController
    participant RRS as ReadingRewardSettler port
    participant SET as ReadingRewardSettlementService
    participant REP as ReadingSessionRewardRepository
    participant RSR as ReadingSessionRewardService
    participant SVC as RewardService·DdayService

    alt GET /api/rewards
        SC->>API: getRewardStatus
        API->>RC: GET /api/rewards
        RC->>SET: settle(userId)
    else GET /api/dday
        SC->>API: getDday
        API->>DCt: GET /api/dday
        DCt->>RRS: settle(userId)
        RRS->>SET: settle(userId) - DdayReadingRewardSettler
    end
    SET->>REP: findUnrewardedSessionIds - 보상 기록 없는 내 세션, 기간 안, 끝난 순, 개수 제한
    alt 조회 실패
        SET-->>SET: 경고 로그, 0 반환
    else 대상 있음
        loop 세션마다
            SET->>RSR: grant(userId, sessionId) - 세션마다 트랜잭션 (9절)
            alt 실패
                SET-->>SET: 경고 로그 후 멈춤, 남은 세션은 다음 조회 때
            end
        end
    end
    rect rgb(232, 242, 255)
        Note over SVC: 그 뒤 조회 트랜잭션 (dday는 방어권 정산 포함)
        RC->>SVC: getRewardStatus(userId)
        DCt->>SVC: ddayService.get(userId)
    end
    SVC-->>API: 정산이 반영된 레벨·재화·달력
```

코드 위치

- 서버: `RewardController.status` (`settle` 먼저 부른 뒤 `RewardService.getRewardStatus`), `DdayController.get`, `ReadingRewardSettlementService.settle`, `ReadingSessionRewardRepository.findUnrewardedSessionIds`
- port: `dday/application/port/ReadingRewardSettler` → `dday/infrastructure/DdayReadingRewardSettler`
- 앱: `features/fe2/api/rewardApi.ts` `getRewardStatus`, `features/fe2/api/ddayApi.ts` `getDday`
- 기간·개수·대기 시간: [reward/rules.md](../domains/reward/rules.md) 1절 "받지 못한 보상 정산", 설계: [스펙 023 design](../specs/023-reward-settlement/design.md)

## 11. 독서 인증 사진(Gemini) → 사진 인증 보상

독서 종료 화면에서 사진을 올리면 서버가 Gemini로 글자·쪽 번호를 읽어 검증한다. AI를 기다리는 동안 DB 연결을 쥐지 않는다. 통과한 인증 번호를 세션 저장 때 함께 보내야 세션에 연결되고, 보상 때 추가 경험치가 붙는다.

```mermaid
sequenceDiagram
    autonumber
    actor U as 사용자
    participant H as useReadingEnd
    participant PV as photoVerifyApi
    participant CC as CertificationController
    participant CS as CertificationService
    participant PTE as PageTextExtractor
    participant GEM as Gemini API
    participant CV as CertificationVerifier
    participant CR as CertificationRepository
    participant RSS as ReadingSessionService
    participant RSR as ReadingSessionRewardService

    U->>H: 책 페이지 사진 촬영·선택
    H->>PV: verify(readingRecordId, uri, signal) - 앱 제한 시간 있음
    PV->>PV: shrinkPhoto - 크기 줄여 JPEG
    PV->>CC: POST /api/reading-records/{id}/certifications (multipart, 앱은 image만 보냄)
    CC->>CS: certify(userId, recordId, image, startPage, endPage, sentence)
    rect rgb(232, 242, 255)
        CS->>CR: 내 회차인지 확인
    end
    CS->>CS: 이미지 형식 판별 (Content-Type, 시그니처, 확장자)
    Note over CS,GEM: 트랜잭션 밖
    CS->>PTE: extract(bytes, contentType) - GeminiPageTextExtractor
    PTE->>GEM: POST /v1beta/models/{model}:generateContent
    GEM-->>PTE: 글자·쪽 번호·책 페이지 여부 (일시 오류는 재시도)
    rect rgb(232, 242, 255)
        CS->>CR: 회차 다시 확인, 이전 통과 인증 글자 최근 50개
        CS->>CV: verify(추출, 쪽 범위, 문장, 이전 글자)
        CS->>CR: Certification 저장 (PASSED 등)
    end
    CC-->>PV: 인증 번호, 상태, 메시지
    PV-->>H: 통과면 verificationId 보관
    Note over H,RSS: 저장 버튼 - 8절 POST /api/reading-sessions에 photoVerificationId 포함
    H->>RSS: linkCertification - 인증에 세션 번호 기록
    Note over RSR: 9절 보상 요청
    RSR->>CS: isPhotoCertified(userId, sessionId) - CertificationPhotoChecker 경유
    CS->>CR: findByUserIdAndReadingSessionId - 보상 대상인지
    RSR->>RSR: 추가 경험치 PHOTO_CERTIFICATION 지급 (세션당 한 번)
```

코드 위치

- 앱: `features/fe1/hooks/reading/useReadingEnd.ts` · `features/fe1/api/photoVerifyApi.ts` `verify` · `shrinkPhoto`, Mock 스위치 `PHOTO_VERIFY_USE_MOCK` (`features/fe1/constants/config.ts`)
- 서버: `CertificationController.certify` → `CertificationService.certify` · `verifyAndSave` · `isPhotoCertified`, `CertificationVerifier.verify`
- AI: `reading/infrastructure/ai/PageTextExtractor` → `GeminiPageTextExtractor` · `GeminiRetryPolicy`
- 보상 연결: `reward/application/port/PhotoCertificationChecker` → `reward/infrastructure/CertificationPhotoChecker`
- 규칙: [reading/rules.md](../domains/reading/rules.md) 5절, 설계: [스펙 004 design](../specs/004-reading-certification-app/design.md)

## 12. 리뷰 신고 → 관리자 블라인드

신고는 회원별 잠금 아래에서 중복·하루 횟수를 확인하고 저장한다. 신고 수 증가와 기준 도달 시 자동 블라인드는 UPDATE 한 문장이다. 관리자는 앱 화면 없이 관리자 API로 목록을 보고 블라인드를 바꾼다. 독후감·문장 신고도 같은 구조다.

```mermaid
sequenceDiagram
    autonumber
    actor U as 사용자
    participant CS as CommunityScreen
    participant H as useBookReviews
    participant CA as communityApi
    participant RC as ReviewController
    participant RSS as ReviewSocialService
    participant RQ as ReportQuota
    participant UL as UserLock port
    participant RRR as ReviewReportRepository
    participant RR as ReviewRepository
    actor AD as 관리자
    participant SEC as SecurityConfig
    participant RAC as ReviewAdminController
    participant RAS as ReviewAdminService

    U->>CS: 한줄평 신고 (사유)
    CS->>H: report
    H->>CA: report(reviewId, request)
    CA->>RC: POST /api/reviews/{id}/reports
    RC->>RSS: report(reviewId, command)
    rect rgb(232, 242, 255)
        RSS->>RSS: ReportRules.validate - 사유·상세
        RSS->>RR: 공개·블라인드 아님·작성자 정지 아님 확인
        RSS->>RSS: 내 리뷰면 거절
        RSS->>RQ: save(userId, insert)
        RQ->>UL: lock(userId) - 회원 행 잠금
        RQ->>RRR: insertIfAbsent - 0행이면 ALREADY_REPORTED
        RQ->>RQ: 오늘 신고 수(리뷰·독후감·문장 합) 초과면 거절
        RSS->>RR: addReport(reviewId, 기준값, 시각) - 신고 수 증가와 자동 블라인드
    end
    RC-->>CA: 201
    AD->>SEC: GET /api/admin/reviews/reported (HTTP 도구)
    SEC->>RAC: ROLE_ADMIN 확인 후 통과
    RAC->>RAS: reported(blinded, page, size)
    RAS-->>AD: 신고 많은 순 목록, 사유별 수
    AD->>SEC: PATCH /api/admin/reviews/{id}/blind (blinded)
    SEC->>RAC: ROLE_ADMIN
    RAC->>RAS: changeBlind(reviewId, blinded)
    rect rgb(232, 242, 255)
        alt blinded true
            RAS->>RR: blind(reviewId, 시각)
        else false
            RAS->>RR: unblind - 신고 수 0으로
        end
    end
    RAS-->>AD: 바뀐 리뷰
```

코드 위치

- 앱: `features/fe1/screens/CommunityScreen.tsx` · `features/fe1/hooks/community/useBookReviews.ts` · `features/fe1/api/communityApi.ts` `report`
- 서버: `ReviewController` (`/api/reviews/{reviewId}/reports`) → `ReviewSocialService.report`, `ReportQuota.save`, `ReviewRepository.addReport` · `blind` · `unblind`
- port: `review/application/port/UserLock` → `review/infrastructure/UserRepositoryLock`, `UserSuspensionReader` → `UserRepositorySuspensionReader`
- 관리자: `ReviewAdminController` → `ReviewAdminService.reported` · `changeBlind`. 독후감·문장은 `CommunityReportController` → `CommunityReportService`, `CommunityAdminController` → `CommunityAdminService`
- 관리자 화면을 만들지는 미정: [ASK-25](../known-issues.md#ask-25)
- 규칙: [review/rules.md](../domains/review/rules.md) 4·5절

## 13. 상점 구매 → 부스터 사용

구매와 사용은 모두 보상 계정 행을 잠그고, 앱이 알고 있는 보유 개수를 서버 개수와 비교해 응답이 끊긴 요청의 재전송을 막는다. 사용한 부스터는 버프로 저장되고, 이후 9절 보상에서 독서 시간만큼 소비된다.

```mermaid
sequenceDiagram
    autonumber
    actor U as 사용자
    participant SH as ShopScreen
    participant HS as HomeScreen
    participant RWA as rewardApi
    participant SC as ShopController
    participant SS as ShopService
    participant BC as BoosterController
    participant BS as BoosterService
    participant L as RewardLedger
    participant UIR as UserItemRepository
    participant UBR as UserBuffRepository

    U->>SH: 상품 구매
    SH->>RWA: purchaseItem(itemId, 1, 보유 개수)
    RWA->>SC: POST /api/shop/items/{itemId}/purchase
    SC->>SS: purchase(userId, itemId, 수량, 보유 개수)
    rect rgb(232, 242, 255)
        SS->>SS: 수량·보유 개수 범위 확인, 판매 중 상품 조회
        SS->>L: lockAccount(userId)
        SS->>UIR: findByUserIdAndShopItemId
        alt 보유 개수가 다름
            SS-->>SC: 409 ITEM_COUNT_CHANGED
        else 재화 부족
            SS-->>SC: INSUFFICIENT_CURRENCY
        else 구매
            SS->>L: deductCurrency(SHOP_PURCHASE) - 거래 기록
            SS->>UIR: 보유 수량 증가 (묶음 수 x 수량)
        end
    end
    SC-->>RWA: 남은 재화, 보유 수량
    U->>HS: 부스터 사용
    HS->>RWA: activateExpBooster(보유 개수)
    RWA->>BC: POST /api/rewards/boosters/use
    BC->>BS: use(userId, ownedBoosters)
    rect rgb(232, 242, 255)
        BS->>L: lockAccount(userId)
        BS->>UIR: 부스터 합계 비교 - 다르면 409 BOOSTER_COUNT_CHANGED
        BS->>UIR: 재고 있는 부스터 1개 차감 - 없으면 NO_BOOSTER
        BS->>UBR: UserBuff 저장 (남은 시간)
    end
    BC-->>RWA: 남은 버프 시간, 남은 부스터 수
    Note over UBR: 9절 RewardService.grantReadingExperience가 UserBuff.consume으로 독서 시간만큼 소비
```

코드 위치

- 앱: `features/fe2/screens/ShopScreen.tsx` · `features/fe2/screens/HomeScreen.tsx` · `features/fe2/api/rewardApi.ts` `purchaseItem` · `activateExpBooster`, 남은 시간 표시 `features/fe2/components/BoosterFloatingWidget.tsx`
- 서버: `ShopController` → `ShopService.purchase`, `BoosterController` → `BoosterService.use`, `RewardLedger.lockAccount` · `deductCurrency`, `RewardService.grantReadingExperience`, 도메인 `UserBuff.consume`
- 규칙: [reward/rules.md](../domains/reward/rules.md) 3·5·7절, 설계: [스펙 015](../specs/015-booster-use-once/design.md) · [스펙 016](../specs/016-shop-purchase-once/design.md)

## 14. 회원 탈퇴 → UserWithdrawnEvent → 도메인별 정리

탈퇴는 한 트랜잭션이다. `UserWithdrawnEvent`를 받는 리스너는 모두 `@EventListener`(동기)라 같은 트랜잭션에서 각 도메인 데이터를 먼저 지우고, 그 뒤 회원 행을 지운다. 하나라도 실패하면 전부 취소된다.

```mermaid
sequenceDiagram
    autonumber
    actor U as 사용자
    participant MP as MyPageScreen
    participant AC as apiClient
    participant UC as UserController
    participant US as UserService
    participant EP as ApplicationEventPublisher
    participant RVL as ReviewCleanupListener
    participant RWL as RewardCleanupListener
    participant DDL as DdayCleanupListener
    participant RDL as ReadingCleanupListener
    participant RML as ReminderCleanupListener
    participant UREP as User·RefreshToken·PasswordResetToken Repository
    participant TS as tokenStorage

    U->>MP: 현재 비밀번호 입력 후 탈퇴
    MP->>AC: DELETE /api/me (currentPassword)
    AC->>UC: 요청
    UC->>US: withdraw(currentPassword)
    rect rgb(232, 242, 255)
        Note over US,UREP: 트랜잭션 하나
        US->>US: 현재 회원 확인, 비밀번호 비교 - 틀리면 400
        US->>UREP: findByIdForUpdate 회원 행 잠금
        US->>EP: publishEvent(UserWithdrawnEvent)
        Note over EP,RML: 순서 지정(@Order) 없음
        EP->>RVL: ReviewCleanupService.deleteAllOfUser - 좋아요·신고·리뷰·독후감·문장
        EP->>RWL: RewardCleanupService.deleteAllOfUser - 퀘스트·아이템·버프·보상 내역·거래·계정
        EP->>DDL: DdayService.deleteAllOfUser - 목표·달력
        EP->>RDL: ReadingCleanupService.deleteAllOfUser - 인증·세션·회차·책
        EP->>RML: ReminderSettingService.deleteAllOfUser - 알림 설정
        US->>UREP: Refresh Token·재설정 토큰 삭제
        US->>US: LoginAttemptLimiter.deleteAllOf(email)
        US->>UREP: 회원 삭제
    end
    UC-->>AC: 204
    MP->>TS: clearTokens - onTokensCleared로 알림 모두 취소
    MP->>MP: 로그인 화면으로 resetRootTo
```

코드 위치

- 앱: `features/fe2/screens/MyPageScreen.tsx` (apiClient 직접 호출), `utils/tokenStorage.ts` `clearTokens` · `onTokensCleared`, `features/reminder/ReminderSync.tsx`
- 서버: `UserController.withdraw` → `UserService.withdraw`, 이벤트 `user/application/event/UserWithdrawnEvent`
- 리스너: `review/infrastructure/ReviewCleanupListener`, `reward/infrastructure/RewardCleanupListener`, `dday/infrastructure/DdayCleanupListener`, `reading/infrastructure/ReadingCleanupListener`, `reminder/infrastructure/ReminderCleanupListener`
- 규칙: [user/rules.md](../domains/user/rules.md) 5절

## 15. 독서 알림 로컬 예약

서버는 푸시를 보내지 않는다. 앱이 서버에서 알림용 상태(오늘 읽음, 이번 주 읽은 날, 연속 일수, 닉네임, 설정)를 받아 기기 OS에 로컬 알림을 예약한다. 예약할 때마다 우리 알림을 모두 지우고 다시 만든다.

```mermaid
sequenceDiagram
    autonumber
    participant T as 계기 (앱 시작·복귀·로그인·독서 저장·보상·설정 저장)
    participant SCH as reminderScheduler
    participant TS as tokenStorage
    participant NOTI as expo-notifications
    participant RA as reminderApi
    participant RC as ReminderController
    participant RSS as ReminderStatusService
    participant P as Reminder port 3종
    participant RS as ReminderSettingService
    participant OS as 기기 OS 알림

    T->>SCH: rescheduleReminders - 실행 중이면 끝난 뒤 한 번 더
    SCH->>TS: getAccessToken
    alt 토큰 없음
        SCH->>NOTI: 우리 알림 모두 취소
    else 토큰 있음
        SCH->>NOTI: getPermissionsAsync
        alt 권한 없음
            SCH-->>T: 예약하지 않음
        else 권한 있음
            SCH->>RA: getReminderStatus
            RA->>RC: GET /api/me/reminder-status
            RC->>RSS: get(userId)
            rect rgb(232, 242, 255)
                Note over RSS,P: 쓰기 트랜잭션 - 방어권 정산 포함
                RSS->>P: ReminderReadingReader.findEndedBetween - 이번 주 세션
                RSS->>P: ReminderStreakReader.settleAndRead - 방어권 정산 후 연속 일수
                RSS->>P: ReminderUserReader.nicknameOf
                RSS->>RS: get(userId) - 설정, 없으면 기본값
            end
            RC-->>RA: 오늘·이번 주 읽은 날, 분, 연속, 방어권 수, 닉네임, 설정
            alt 조회 실패
                SCH-->>T: 기존 예약 유지
            else 성공
                SCH->>SCH: buildReminderPlan(상태, 지금, 목표 임박 기록, 독서 중 여부)
                SCH->>NOTI: Android 알림 채널 확인
                SCH->>NOTI: 우리 알림 모두 취소
                loop 계획한 알림마다
                    SCH->>NOTI: scheduleNotificationAsync (DATE 트리거)
                end
                opt 그사이 세션이 바뀜 (로그아웃·다른 계정 로그인)
                    SCH->>NOTI: 모두 취소, 로그인 상태면 다시 실행
                end
            end
        end
    end
    NOTI->>OS: 예약 저장
    OS-->>OS: 정한 시각에 로컬 알림 표시 (앱을 보고 있으면 표시 안 함)
```

코드 위치

- 앱: `frontend/src/features/reminder/reminderScheduler.ts` `rescheduleReminders` · `rescheduleOnce` · `markReadingStarted` · `markReadingStopped` · `cancelAllReminders`, `buildReminderPlan.ts`, `reminderApi.ts`, `ReminderSync.tsx` (루트 레이아웃)
- 서버: `ReminderController` → `ReminderStatusService.get`, `ReminderSettingService`
- port: `ReminderReadingReader` → `ReadingSessionReminderReader`, `ReminderStreakReader` → `StreakServiceReminderReader`, `ReminderUserReader` → `UserRepositoryReminderReader`
- 규칙: [reminder/overview.md](../domains/reminder/overview.md) · [reminder/rules.md](../domains/reminder/rules.md), 설계: [스펙 014 design](../specs/014-reading-reminder/design.md)
