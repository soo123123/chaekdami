> 기준: main@cac7097 · 최종 확인: 2026-12-15 · 담당: 전체

# 화면 정의서

책다듬이 앱(Expo Router)의 화면 목록, 화면 흐름, 화면별 정의를 정리한다. 근거는 코드다.

- 라우트 파일: `frontend/src/app/` (화면 코드를 감싸기만 한다)
- 화면 구현: `frontend/src/features/fe1/screens/`, `frontend/src/features/fe2/screens/`
- 경로 상수: [`frontend/src/constants/routes.ts`](../../frontend/src/constants/routes.ts)의 `ROUTES`·`to*()`
- 화면 흐름의 FE1 부분은 [reading/overview.md](../domains/reading/overview.md#프론트-화면-흐름-fe1)에도 있다.
- 공통 API 규칙(토큰·에러)은 [conventions/api.md](../conventions/api.md)를 본다.

## 1. 화면 목록

담당은 폴더 기준이다 (`features/fe1` → FE1, `features/fe2` → FE2). 호출 API는 화면이 쓰는 훅·컴포넌트·API 모듈까지 따라가서 적었다. 모든 요청은 `apiClient`를 거치며, Access Token이 만료되면 `POST /api/auth/refresh`를 자동으로 부른다 (화면별 표에서는 뺐다).

| ID | 화면 | 라우트 (`ROUTES` 이름) | 구현 파일 | 담당 | 호출 API | 이동하는 화면 |
|---|---|---|---|---|---|---|
| SCR-01 | 로그인 | `/auth/login` (상수 없음) | `fe2/screens/LoginScreen.tsx` | FE2 | `POST /api/auth/login` | SCR-04 (기록 초기화), SCR-02, SCR-03 |
| SCR-02 | 회원가입 | `/auth/signup` (상수 없음) | `fe2/screens/SignupScreen.tsx` | FE2 | `POST /api/auth/signup`, `POST /api/auth/login` | SCR-04 (`/home`), 뒤로 |
| SCR-03 | 비밀번호 찾기 | `/auth/forgot-password` (상수 없음) | `fe2/screens/ForgotPasswordScreen.tsx` | FE2 | `POST /api/auth/password/reset-request` | 뒤로 (SCR-01) |
| SCR-04 | 홈 (로그인 확인 포함) | `/` (`ROUTES.home`), `/home` | `app/home.tsx` → `fe2/screens/HomeScreen.tsx` | FE2 | `GET /api/me`(로그인 확인), `GET /api/books`, `GET /api/me/reading-today`, `GET /api/dday`, `GET /api/quests`, `GET /api/rewards`, `GET /api/shop/items`, `POST /api/rewards/boosters/use` | SCR-01 (토큰 없음·401), SCR-12, SCR-05, SCR-24, SCR-27, SCR-25, SCR-21, SCR-22, 하단 탭 |
| SCR-05 | 서재 | `/fe1/library` (`ROUTES.fe1.library`) | `fe1/screens/LibraryScreen.tsx` | FE1 | `GET /api/books`, 이어서 하기 확인 때 `GET /api/books/{bookId}`·`GET /api/books/{bookId}/reading-records`·`GET /api/reading-records/{id}/sessions`·`GET /api/reading-records/{id}/sentences` | SCR-07, SCR-11, SCR-06, SCR-12·SCR-13 (이어서 하기), 하단 탭 |
| SCR-06 | 서재 꾸미기 | `/fe1/library-customize` (`ROUTES.fe1.customize`) | `fe1/screens/LibraryCustomizeScreen.tsx` | FE1 | 없음 (테마는 기기에 계정별 저장) | 뒤로 |
| SCR-07 | 책 검색 | `/fe1/book-search` (`ROUTES.fe1.search`) | `fe1/screens/BookSearchScreen.tsx` | FE1 | `GET /api/books/search`, `GET /api/books/recommendations`, `GET /api/books` (이미 있는 책 표시) | SCR-08, SCR-09, SCR-10, SCR-11 (서재에 있는 책), 뒤로 |
| SCR-08 | 책 정보 | `/fe1/book-info` (`ROUTES.fe1.info`) | `fe1/screens/BookInfoScreen.tsx` | FE1 | `GET /api/books/search/{itemId}` | SCR-09, SCR-08 (관련 책), 뒤로 |
| SCR-09 | 책 등록 (목표 설정) | `/fe1/book-register` (`ROUTES.fe1.register`) | `fe1/screens/BookRegisterScreen.tsx` | FE1 | `GET /api/books/search/{itemId}`, `GET /api/books`, `POST /api/books`, `PATCH /api/reading-records/{id}` | SCR-05 (`dismissTo`), SCR-11 (설정 저장 실패·이미 있는 책), 뒤로 |
| SCR-10 | 직접 등록 | `/fe1/manual-register` (`ROUTES.fe1.manualRegister`) | `fe1/screens/ManualRegisterScreen.tsx` | FE1 | `GET /api/books`, `POST /api/books`, `PATCH /api/reading-records/{id}` | SCR-05 (`dismissTo`), SCR-11, 뒤로 |
| SCR-11 | 책 상세 | `/fe1/book-detail` (`ROUTES.fe1.detail`, `toBookDetail`) | `fe1/screens/BookDetailScreen.tsx` | FE1 | `GET /api/books/{bookId}`, `GET /api/books/{bookId}/reading-records`, `GET /api/reading-records/{id}/sessions`, `GET /api/reading-records/{id}/sentences`, `GET /api/reading-records/{id}/review`, `PATCH /api/reading-records/{id}`, `DELETE /api/books/{bookId}` | SCR-12, SCR-08, SCR-17, SCR-18, SCR-05 (삭제 후) |
| SCR-12 | 독서 시작 (타이머) | `/fe1/reading-start` (`ROUTES.fe1.readingStart`, `toReadingStart`) | `fe1/screens/ReadingStartScreen.tsx` | FE1 | `GET /api/books/{bookId}` 외 책 상세 조회 4종, `GET /api/me/reading-today`, `GET /api/me/reading-stats` | SCR-13 (`replace`), SCR-12 (남은 기록), 뒤로 (없으면 SCR-11 → SCR-05) |
| SCR-13 | 독서 종료 | `/fe1/reading-end` (`ROUTES.fe1.readingEnd`) | `fe1/screens/ReadingEndScreen.tsx` | FE1 | 책 상세 조회, `POST /api/reading-records/{id}/certifications`, `POST /api/books/{bookId}/reading-records` (완독 뒤 새 회차), `POST /api/reading-sessions` | SCR-16 (`replace`), SCR-11 (기록 보기), SCR-04 |
| SCR-14 | 완독자 커뮤니티 | `/fe1/community` (`ROUTES.fe1.community`) | `fe1/screens/CommunityScreen.tsx` | FE1 | `GET /api/books`, `GET /api/reviews/rating-summary`, `GET /api/reviews`, `GET·POST /api/books/{bookId}/review`, `PATCH·DELETE /api/reviews/{id}`, `PUT·DELETE /api/reviews/{id}/like`, `POST /api/reviews/{id}/reports`, `GET /api/books/{bookId}/community`, `GET /api/books/{bookId}/community/entries`, `GET /api/books/{bookId}/community/entries/{readingRecordId}`, `POST /api/book-reports/{id}/reports`, `POST /api/sentences/{id}/reports` | SCR-05 (빈 상태), 하단 탭 |
| SCR-15 | 주간 랭킹 | `/fe1/ranking` (`ROUTES.fe1.ranking`) | `fe1/screens/RankingScreen.tsx` | FE1 | `GET /api/rewards/rankings/weekly/experience`, `GET /api/rewards/rankings/weekly/reading-time` | 하단 탭 |
| SCR-16 | 독서 완료 (보상) | `/fe2/reading/reading-complete` (`ROUTES.fe2.readingComplete`, `toReadingComplete`) | `fe2/screens/ReadingCompleteScreen.tsx` | FE2 | `POST /api/rewards/reading-sessions/{sessionId}`, `GET /api/rewards`, `GET /api/quests`, `GET /api/reading-records/{id}/review` | SCR-04 (`dismissTo`), SCR-12 (계속 독서, `replace`), SCR-17, SCR-18 |
| SCR-17 | 독후감 작성·수정 | `/fe2/review/review-write` (`ROUTES.fe2.reviewWrite`, `toReviewWrite`) | `fe2/screens/ReviewWriteScreen.tsx` | FE2 | `GET /api/reading-records/{id}/review`, `PUT /api/reading-records/{id}/review`, `GET /api/books/{bookId}` (제목) | SCR-18 (`replace`), 뒤로 (없으면 SCR-05) |
| SCR-18 | 독후감 상세 | `/fe2/review/review-detail` (`ROUTES.fe2.reviewDetail`, `toReviewDetail`) | `fe2/screens/ReviewDetailScreen.tsx` | FE2 | `GET /api/reading-records/{id}/review`, `PATCH /api/book-reports/{id}`, `DELETE /api/book-reports/{id}`, `GET /api/books/{bookId}` (제목) | SCR-17, 뒤로 (없으면 SCR-05) |
| SCR-19 | 내 문장 모음집 목록 | `/fe2/review/sentence-collections` (`ROUTES.fe2.sentenceCollections`) | `fe2/screens/SentenceCollectionsScreen.tsx` | FE2 | `GET /api/me/sentence-collections` | SCR-20, 뒤로 (없으면 SCR-21) |
| SCR-20 | 회차 문장 모음집 | `/fe2/review/sentence-collection` (`ROUTES.fe2.sentenceCollection`, `toSentenceCollection`) | `fe2/screens/SentenceCollectionScreen.tsx` | FE2 | `GET /api/reading-records/{id}/sentence-collection` | 뒤로 (없으면 SCR-19) |
| SCR-21 | 마이페이지 | `/fe2/user/mypage` (`ROUTES.fe2.mypage`) | `fe2/screens/MyPageScreen.tsx` | FE2 | `GET /api/me`, `PATCH /api/me`, `GET /api/rewards`, `GET /api/quests`, `GET /api/dday`, `POST /api/auth/password`, `POST /api/auth/logout`, `POST /api/auth/logout-all`, `DELETE /api/me` | SCR-23, SCR-24, SCR-25, SCR-26, SCR-27, SCR-06, SCR-22, SCR-05, SCR-19, SCR-01 (로그아웃·탈퇴), 하단 탭 |
| SCR-22 | 독서 통계 | `/fe2/user/reading-stats` (`ROUTES.fe2.readingStats`) | `fe2/screens/ReadingStatsScreen.tsx` | FE2 | `GET /api/me/reading-stats`, `GET /api/dday` | SCR-24, 뒤로 (없으면 SCR-21) |
| SCR-23 | 알림 설정 | `/fe2/user/notification-settings` (`ROUTES.fe2.notificationSettings`) | `fe2/screens/NotificationSettingsScreen.tsx` | FE2 | `GET /api/me/reminder-status`, `PUT /api/me/reminder-settings` | 뒤로 (없으면 SCR-21) |
| SCR-24 | D-day | `/fe2/reward/dday` (`ROUTES.fe2.dday`) | `fe2/screens/DdayScreen.tsx` | FE2 | `GET /api/dday`, `PUT /api/dday` | 뒤로 (없으면 SCR-21) |
| SCR-25 | 레벨·보상 | `/fe2/reward/reward` (`ROUTES.fe2.level`), 같은 화면 `/reward/level` | `fe2/screens/RewardScreen.tsx` | FE2 | `GET /api/rewards`, `GET /api/dday`, `GET /api/me/reading-stats` | SCR-26, SCR-27, 뒤로 (없으면 SCR-21) |
| SCR-26 | 퀘스트 | `/fe2/reward/quest` (`ROUTES.fe2.quest`) | `fe2/screens/QuestScreen.tsx` | FE2 | `GET /api/quests` | SCR-25 (`/reward/level`), SCR-27, 뒤로 (없으면 SCR-25) |
| SCR-27 | 상점 | `/fe2/reward/shop` (`ROUTES.fe2.shop`) | `fe2/screens/ShopScreen.tsx` | FE2 | `GET /api/rewards`, `GET /api/shop/items`, `POST /api/shop/items/{itemId}/purchase` | SCR-26, 뒤로 (없으면 SCR-21) |
| SCR-28 | 비밀번호 재설정 (웹) | 앱 밖. 서버 `GET·POST /email/reset` | `backend/.../user/presentation/EmailPageController.java` | BE (user) | `GET /email/reset`, `POST /email/reset` | 없음 (메일 링크로 열림) |

참고:

- `/reward/level`(`frontend/src/app/reward/level.tsx`)은 `RewardScreen`을 다시 내보내는 두 번째 라우트다. `ROUTES`에는 없고 퀘스트 화면만 이 주소로 이동한다.
- `/auth/*`와 `/home`은 `ROUTES`에 상수가 없어 문자열로 이동한다 (`resetRootTo('auth/login')`, `router.replace('/home')` 등).
- SCR-12의 "책 상세 조회 4종"은 `readingApi.getBookDetail`이 부르는 `GET /api/books/{bookId}`, `GET /api/books/{bookId}/reading-records`, `GET /api/reading-records/{id}/sessions`, `GET /api/reading-records/{id}/sentences`다. SCR-13의 "책 상세 조회"도 같다.

### 화면이 아닌 공통 요소

모든 화면 위에 붙거나 여러 화면이 함께 쓴다. 루트 레이아웃은 [`frontend/src/app/_layout.tsx`](../../frontend/src/app/_layout.tsx)다.

| ID | 요소 | 파일 | 담당 | 호출 API | 하는 일 |
|---|---|---|---|---|---|
| CMP-01 | 하단 탭바 | `frontend/src/components/BottomTabBar.tsx` | 공용 | 없음 | 홈·서재·커뮤니티·랭킹·마이페이지 5개 탭. `router.dismissTo`로 이동. 레이아웃이 아니라 각 탭 화면 안에 직접 붙인다 |
| CMP-02 | 부스터 떠 있는 위젯 | `frontend/src/features/fe2/components/BoosterFloatingWidget.tsx` | FE2 | `GET /api/rewards` | 남은 부스터 시간을 보여준다. 탭 화면에서는 탭바 위로 올린다 |
| CMP-03 | 독서 알림 예약 | `frontend/src/features/reminder/ReminderSync.tsx` | BE3 (reminder) | `GET /api/me/reminder-status` | 화면 없음. 앱 시작·복귀·로그인 때 기기 로컬 알림을 다시 예약 ([reminder/rules.md](../domains/reminder/rules.md#3-다시-예약과-취소)) |
| CMP-04 | 상단 토스트 | `frontend/src/components/Toast.tsx` | 공용 | 없음 | 저장 완료·오류 안내 |
| CMP-05 | 이어서 하기 안내 | `frontend/src/features/fe1/components/reading/ReadingDraftPrompt.tsx` | FE1 | 책 상세 조회 | 서재에서 저장하지 못한 독서 기록이 있으면 SCR-12 또는 SCR-13으로 보낸다 |
| CMP-06 | 닉네임 변경 창 | `frontend/src/features/fe2/components/EditNicknameModal.tsx` | FE2 | `PATCH /api/me` | 마이페이지에서 연다 |

### 앱 화면이 없는 기능

서버 API는 있지만 앱에서 부르는 화면이 없다. 관리자 기능은 `backend/http/*.http`로 직접 호출한다.

| 기능 | API | 비고 |
|---|---|---|
| 관리자 회원 관리 | `GET /api/admin/users`, `GET /api/admin/users/{userId}`, `PUT·DELETE /api/admin/users/{userId}/suspension`, `PATCH /api/admin/users/{userId}/role` | 앱에 관리자 화면 없음. `backend/http/admin-users.http` |
| 관리자 신고 처리 | `GET /api/admin/reviews/reported`, `GET /api/admin/book-reports/reported`, `GET /api/admin/sentences/reported`, `PATCH /api/admin/reviews/{id}/blind`, `PATCH /api/admin/book-reports/{id}/blind`, `PATCH /api/admin/sentences/{id}/blind` | `backend/http/review.http` |
| 비밀번호 재설정 실행 | `POST /api/auth/password/reset` | 앱이 아니라 SCR-28(서버 웹 페이지)이 처리 |
| 문장 따로 쓰기·고치기·지우기 | `POST /api/reading-records/{id}/sentences`, `PATCH·DELETE /api/sentences/{id}` | 앱은 세션 저장(`POST /api/reading-sessions`)에 문장을 함께 보낸다 |
| 독후감 단건 조회 | `GET /api/book-reports/{id}` | 앱은 통합 조회 `GET /api/reading-records/{id}/review`를 쓴다 |
| 회차 단건 조회·완독 처리 | `GET /api/reading-records/{id}`, `POST /api/reading-records/{id}/complete` | 앱은 책 상세 조회와 세션 저장으로 처리 |
| 인증 목록 조회 | `GET /api/reading-records/{id}/certifications` | 앱은 인증 결과를 저장 직후 응답으로만 쓴다 |

## 2. 화면 흐름도

### 2.1 로그인 전후와 하단 탭

```mermaid
flowchart TD
    start(["앱 시작 /"]) --> check{"저장된 토큰과 GET /api/me"}
    check -- "토큰 없음 / 401·403" --> login["SCR-01 로그인"]
    check -- "연결 실패" --> retry["다시 시도 안내"]
    retry --> check
    check -- "성공" --> home["SCR-04 홈"]
    login -- "가입하기" --> signup["SCR-02 회원가입"]
    login -- "비밀번호 찾기" --> forgot["SCR-03 비밀번호 찾기"]
    forgot -- "메일 링크" --> webReset["SCR-28 재설정 웹 페이지"]
    signup -- "가입 후 자동 로그인" --> home
    login -- "로그인 성공 (기록 초기화)" --> home

    subgraph tabs["하단 탭 (CMP-01)"]
        home
        library["SCR-05 서재"]
        community["SCR-14 커뮤니티"]
        ranking["SCR-15 랭킹"]
        mypage["SCR-21 마이페이지"]
    end

    mypage -- "로그아웃 / 탈퇴 / 세션 만료" --> login
```

### 2.2 서재와 책 등록

```mermaid
flowchart LR
    library["SCR-05 서재"] -- "책 추가" --> search["SCR-07 책 검색"]
    library -- "꾸미기" --> customize["SCR-06 서재 꾸미기"]
    library -- "책 선택" --> detail["SCR-11 책 상세"]
    search -- "책 선택" --> info["SCR-08 책 정보"]
    search -- "등록" --> register["SCR-09 책 등록"]
    search -- "직접 등록" --> manual["SCR-10 직접 등록"]
    search -- "서재에 있는 책" --> detail
    info -- "등록" --> register
    info -- "관련 책" --> info
    register -- "저장 성공" --> library
    manual -- "저장 성공" --> library
    register -- "설정 저장 실패 / 이미 있는 책" --> detail
    manual -- "설정 저장 실패 / 이미 있는 책" --> detail
    detail -- "책 정보" --> info
    detail -- "삭제" --> library
```

### 2.3 독서 흐름 (시작 → 종료 → 완료 → 독후활동)

```mermaid
flowchart TD
    home["SCR-04 홈"] -- "이어 읽기" --> start["SCR-12 독서 시작"]
    home -- "읽는 책 없음" --> library["SCR-05 서재"]
    library -- "책 선택" --> detail["SCR-11 책 상세"]
    library -- "이어서 하기 (CMP-05)" --> start
    library -- "이어서 하기 (CMP-05)" --> endScreen["SCR-13 독서 종료"]
    detail -- "독서 시작 / 다시 읽기" --> start
    start -- "종료 (3분 이상, replace)" --> endScreen
    endScreen -- "독서 기록 보기" --> detail
    endScreen -- "저장 성공 (replace)" --> complete["SCR-16 독서 완료"]
    complete -- "계속 독서 (replace)" --> start
    complete -- "홈으로" --> home
    complete -- "독후감 쓰기" --> write["SCR-17 독후감 작성"]
    complete -- "독후감 보기" --> reviewDetail["SCR-18 독후감 상세"]
    detail -- "독후감 쓰기" --> write
    detail -- "독후감 보기" --> reviewDetail
    write -- "저장 (replace)" --> reviewDetail
    reviewDetail -- "수정" --> write
```

### 2.4 마이페이지·보상

```mermaid
flowchart LR
    home["SCR-04 홈"] --> dday["SCR-24 D-day"]
    home --> shop["SCR-27 상점"]
    home --> reward["SCR-25 레벨·보상"]
    home --> stats["SCR-22 독서 통계"]
    home --> mypage["SCR-21 마이페이지"]
    mypage --> notify["SCR-23 알림 설정"]
    mypage --> dday
    mypage --> reward
    mypage --> shop
    mypage --> quest["SCR-26 퀘스트"]
    mypage --> stats
    mypage --> customize["SCR-06 서재 꾸미기"]
    mypage --> library["SCR-05 서재"]
    mypage --> sentences["SCR-19 문장 모음집 목록"]
    sentences --> sentence["SCR-20 회차 문장 모음집"]
    reward --> quest
    reward --> shop
    quest -- "/reward/level" --> reward
    quest --> shop
    shop --> quest
    stats --> dday
```

## 3. 화면별 정의

공통 동작:

- 뒤로 가기는 대부분 `goBackOr(대체 화면)`이다. 쌓인 화면이 없으면(알림·딥링크로 바로 연 경우) 괄호 안의 화면으로 간다.
- FE1 화면은 `LoadingView`·`ErrorView`(다시 시도·뒤로)·`EmptyView`로 로딩·오류·빈 상태를 그린다. FE2 화면은 화면마다 문구를 직접 그리거나 `LoadFailedView`·`Alert`·토스트를 쓴다.
- 401·403이면 `apiClient`가 토큰을 재발급하고, 재발급이 거절되면 로그인 화면으로 보낸다.

### SCR-01 로그인

- 목적: 이메일·비밀번호로 로그인한다.
- 구성: 이메일·비밀번호 입력, 로그인 버튼, 회원가입·비밀번호 찾기 링크.
- 동작 → 결과: 로그인 성공 → 토큰 저장 후 화면 기록을 비우고 홈(`resetRootTo('home')`).
- 예외: 실패하면 "로그인 실패" 안내. 응답에 토큰이 없으면 오류 안내. 5번 실패 잠금(429)·정지 계정(403)은 서버 메시지를 보여준다 ([user/rules.md](../domains/user/rules.md#3-로그인비밀번호-재설정-제한)).

### SCR-02 회원가입

- 목적: 새 계정을 만든다.
- 구성: 이메일·비밀번호·닉네임 입력, 가입 버튼.
- 동작 → 결과: 가입 성공 → 같은 값으로 바로 로그인 → `/home`.
- 예외: 입력 규칙 위반(400)·중복(409)이면 "회원가입 실패"와 서버 메시지 ([user/rules.md](../domains/user/rules.md#1-가입-정보)).

### SCR-03 비밀번호 찾기

- 목적: 재설정 메일을 요청한다.
- 구성: 이메일 입력, 요청 버튼.
- 동작 → 결과: 요청하면 가입 여부와 관계없이 같은 안내(204). 메일의 링크는 SCR-28을 연다.
- 예외: 요청 실패·429면 "요청 실패" 안내.

### SCR-04 홈

- 목적: 오늘의 독서 상황과 바로가기를 한 화면에 보여준다.
- 구성: 로그인 확인 단계(`app/home.tsx`), 읽고 있는 책 카드, 오늘 독서(시간·페이지·메모), D-day 요약, 오늘 퀘스트, 레벨·재화, 부스터 사용 버튼, 하단 탭.
- 동작 → 결과: 이어 읽기 → SCR-12 (읽는 책이 없으면 SCR-05). 부스터 사용 → `POST /api/rewards/boosters/use` 후 남은 시간 갱신. 각 카드 → D-day·상점·레벨·통계·마이페이지.
- 예외: 토큰이 없거나 401·403이면 로그인 화면. 서버 연결 실패면 "연결을 확인해주세요"와 다시 시도. 읽는 책 없음·퀘스트 없음은 빈 문구. 부스터 사용 실패·결과 확인 실패는 토스트.

### SCR-05 서재

- 목적: 내 책을 책장 형태로 보여준다.
- 구성: 서재 방(테마), 상태 탭(전체·읽는 중 등), 정렬, 검색, 책장, 책 추가·꾸미기 버튼, 이어서 하기 안내(CMP-05), 하단 탭.
- 동작 → 결과: 책 선택 → SCR-11. 책 추가 → SCR-07. 꾸미기 → SCR-06. 저장하지 못한 독서 기록이 있으면 이어서 하기(SCR-12·SCR-13) 또는 버리기.
- 예외: 빈 서재는 "아직 서재가 비어 있어요", 검색 결과 없음은 따로 안내. 조회 실패는 `ErrorView`와 다시 시도.

### SCR-06 서재 꾸미기

- 목적: 서재 테마를 고른다.
- 구성: 현재 테마 미리보기, 테마 분류 탭, 테마 카드, 방 미리보기.
- 동작 → 결과: 테마 카드를 누르면 바로 화면에 반영하고 기기에 계정별로 저장한다(화면에 머문다). 저장에 실패하면 이전 테마로 되돌린다. 뒤로 버튼으로 서재에 돌아간다.
- 예외: 불러오기 실패는 `ErrorView`, 저장 실패는 `InlineError`. 서버 API는 없다.

### SCR-07 책 검색

- 목적: YES24에서 책을 찾아 등록한다.
- 구성: 검색창(바코드 버튼), 분류 탭, 정렬, 최근 검색어, 추천 도서(최대 3권), 결과 목록, 직접 등록 버튼.
- 동작 → 결과: 결과 선택 → SCR-08, 등록 → SCR-09, 이미 서재에 있는 책 → SCR-11, 직접 등록 → SCR-10. 바코드로 ISBN을 읽으면 바로 검색.
- 예외: 결과 없음은 "검색 결과가 없어요". 추천은 실패하거나 0권이면 숨긴다. 카메라 권한이 없으면 허용 버튼.

### SCR-08 책 정보

- 목적: 등록 전에 책 상세(소개·사양·평점)를 본다.
- 구성: 표지·기본 정보, 별점, 책 소개, 사양 표, 관련 책 2권, 등록 버튼(서재 책 상세에서 들어오면 비활성으로 두고 "이미 서재에 있는 책이에요" 표시).
- 동작 → 결과: 등록 → SCR-09. 관련 책 → 다른 책의 SCR-08.
- 예외: `itemId`가 없으면 "책 정보를 찾을 수 없어요. 다시 검색해주세요." 조회 실패는 다시 시도.

### SCR-09 책 등록

- 목적: 검색한 책을 서재에 넣고 읽기 현황·목표·공개 여부를 정한다.
- 구성: 책 정보, 읽기 현황(현재 쪽), 목표(날짜·쪽), 공개 설정, 등록 버튼.
- 동작 → 결과: 등록 → `POST /api/books` 후 `PATCH /api/reading-records/{id}`(한 번 더 시도) → 서재로.
- 예외: 이미 서재에 있는 책이면(409) 서재에서 그 책을 찾아 안내와 "서재에 있는 책 보기" 버튼. 설정 저장이 끝내 실패하면 책 상세로 보내고 저장하지 못한 값을 알린다 ([ISSUE-BUG-20](../known-issues.md#issue-bug-20)).

### SCR-10 직접 등록

- 목적: 검색되지 않는 책을 직접 입력해 등록한다.
- 구성: 제목·저자·쪽수·출판사·출판일·ISBN 입력, 읽기 현황·목표·공개 설정. 표지 사진은 "준비 중".
- 동작 → 결과: SCR-09와 같다.
- 예외: 필수값 누락·글자 수 초과는 입력 오류. 표지 업로드는 [TODO-2](../known-issues.md#todo-2)로 남아 있다.

### SCR-11 책 상세

- 목적: 서재 책 하나의 진행 상황과 기록을 본다.
- 구성: 책 정보, 진행률, 독서 시간 요약, 회차 안내(다시 읽기), 문장 목록, 독후감 카드·회차별 독후감 목록, 메뉴(책 정보·설정·삭제), 독서 시작 버튼. `mode=records`면 조회 전용.
- 동작 → 결과: 독서 시작 → SCR-12 (완독한 책이면 "다시 읽을까요?" 확인). 설정 → `PATCH /api/reading-records/{id}`. 삭제 확인 → `DELETE /api/books/{bookId}` 후 서재. 독후감 쓰기·보기 → SCR-17·SCR-18.
- 예외: `bookId`가 없으면 "책 정보를 찾을 수 없어요." 조회 실패는 다시 시도. 읽는 중이면 독후감 버튼이 비활성.

### SCR-12 독서 시작 (타이머)

- 목적: 독서 시간을 잰다.
- 구성: 책 정보, 진행률, 오늘·이번 주 시간 요약, 타이머, 일시정지, 집중 모드, 종료 버튼.
- 동작 → 결과: 종료(3분 이상) → 입력값을 기기에 보관하고 SCR-13으로 `replace`. 2시간에 닿으면 멈추고 안내.
- 예외: 3분 전에는 종료 버튼 비활성 ([reading/rules.md](../domains/reading/rules.md#3-독서-세션)). 같은 책의 타이머 기록이면 그 시간을 불러온다. 다른 책의 기록이거나 종료 화면에서 입력하던 기록이면(같은 책이어도) 그 기록으로 갈지 지울지 묻는다. 기기에는 한 건만 보관한다. 기록 없이 나가려 하면 확인 창. 책 조회 실패는 `ErrorView`.

### SCR-13 독서 종료

- 목적: 이번 독서의 시간·페이지·인증 사진·문장을 저장한다.
- 구성: 독서 시간, 시작·끝 페이지, 사진 인증, 기억할 문장, 결과 미리보기, 저장 버튼, "독서 기록 보기".
- 동작 → 결과: 사진 첨부 → `POST /api/reading-records/{id}/certifications` (`PASSED`만 통과, 45초 대기). 저장 → (완독 뒤면 새 회차 생성) `POST /api/reading-sessions` → 토스트 후 SCR-16으로 `replace`.
- 예외: 저장 실패는 토스트와 본문 오류, 다시 시도 가능 ([ISSUE-BUG-3](../known-issues.md#issue-bug-3)). 인증 `UNVERIFIED`·`FAILED`는 사진을 지우고 다시 찍게 한다. 저장하지 않고 나가면 확인 창. `bookId`가 없으면 "기록할 책 정보가 없어요."

### SCR-14 완독자 커뮤니티

- 목적: 완독한 책의 한줄평과 다른 완독자의 공개 기록을 본다.
- 구성: 완독한 책 캐러셀, 책 카드·별점 요약, 내 리뷰(작성·수정·삭제), 한줄평 목록(정렬·좋아요·신고), 완독자 기록 목록과 상세 시트(독후감·문장 신고), 하단 탭.
- 동작 → 결과: 좋아요·리뷰 저장은 바로 목록에 반영된다. 독후감·문장을 신고하면 그 항목을 바로 숨긴다. 한줄평 신고는 접수 안내만 하고 목록은 그대로다.
- 예외: 완독한 책이 없으면 "아직 커뮤니티에 참여할 수 있는 책이 없어요"와 서재 이동 버튼. 완독자가 아니면 항목이 잠긴다(403 `COMMUNITY_LOCKED`). ISBN 없는 책은 대상이 아니다 ([review/rules.md](../domains/review/rules.md#5-완독자-커뮤니티)).

### SCR-15 주간 랭킹

- 목적: 이번 주 독서 시간·경험치 순위를 본다.
- 구성: 독서 시간(기본)·경험치 탭, 상위 30명 목록, 내 순위 바, 하단 탭.
- 동작 → 결과: 탭을 바꾸면 그 랭킹을 조회(탭마다 따로 보관). 당겨서 새로고침. 화면에 다시 들어오면 다시 조회하고, 앱으로 돌아왔을 때는 받아 둔 주가 끝났으면 다시 조회한다. 지난주 결과를 보고 있으면 안내한다.
- 예외: 조회 실패는 `ErrorView`. 0점이거나 제외 대상이면 내 순위가 없다 ([reward/rules.md](../domains/reward/rules.md#8-주간-랭킹)).

### SCR-16 독서 완료

- 목적: 방금 저장한 독서의 보상과 결과를 보여준다.
- 구성: 완료 배너, 보상 상태 안내, 연속 독서·레벨 카드, 오늘의 독서 기록, 퀘스트 진행, 획득 재화, 독후감 버튼, 홈·계속 독서 버튼.
- 동작 → 결과: 들어오면 `POST /api/rewards/reading-sessions/{sessionId}`로 보상을 받는다. 계속 독서 → SCR-12. 독후감 버튼 → SCR-17 또는 SCR-18 (완독일 때만 활성).
- 예외: 보상 실패는 안내와 다시 시도 버튼. `sessionId`가 없으면 보상을 부르지 않는다. 파라미터가 없으면 예시 값 표시.

### SCR-17 독후감 작성·수정

- 목적: 완독한 회차의 독후감(과 별점·한줄평)을 쓴다.
- 구성: 책 제목, 본문 입력(2000자), 공개 설정, 저장 버튼.
- 동작 → 결과: 저장 → `PUT /api/reading-records/{id}/review` → 토스트 후 SCR-18로 `replace`.
- 예외: `readingRecordId`가 없으면 "독서 기록 정보가 없습니다." 불러오기·저장 실패는 Alert. 완독 전 회차는 서버가 거절 ([review/rules.md](../domains/review/rules.md#3-독후감)).

### SCR-18 독후감 상세

- 목적: 쓴 독후감을 보고 공개 여부를 바꾸거나 지운다.
- 구성: 책 제목, 본문, 공개 토글, 수정·삭제 버튼.
- 동작 → 결과: 공개 토글 → `PATCH /api/book-reports/{id}`. 삭제 확인 → `DELETE /api/book-reports/{id}` 후 뒤로. 수정 → SCR-17.
- 예외: 불러오기 실패 안내, 이미 삭제된 독후감이면 토스트 후 뒤로. 공개 변경·삭제 실패는 토스트.

### SCR-19 내 문장 모음집 목록

- 목적: 회차별 문장 모음집을 모아 본다.
- 구성: 모음집 카드 목록(미리보기 문장), 다음 페이지 불러오기.
- 동작 → 결과: 카드 선택 → SCR-20.
- 예외: 목록·다음 페이지 조회 실패는 안내. 모음집이 없으면 "아직 모은 문장이 없어요".

### SCR-20 회차 문장 모음집

- 목적: 한 회차의 문장을 날짜별·쪽순으로 본다.
- 구성: 책·회차 정보, 날짜별 문장 묶음.
- 동작 → 결과: 조회만 한다.
- 예외: 파라미터가 없으면 "모음집 정보를 찾을 수 없어요." 조회 실패 안내.

### SCR-21 마이페이지

- 목적: 내 정보와 각 기능의 입구.
- 구성: 프로필(닉네임 변경), 레벨·재화, D-day·퀘스트·상점 요약, 메뉴(서재 꾸미기·레벨·독서 통계·서재·문장 모음집·알림 설정), 계정(비밀번호 변경·로그아웃·모든 기기 로그아웃·탈퇴), 하단 탭.
- 동작 → 결과: 비밀번호 변경 → `POST /api/auth/password`. 로그아웃·탈퇴 → 토큰 삭제 후 로그인 화면.
- 예외: 정보 조회 실패는 "불러오지 못했어요". 변경·로그아웃·탈퇴 실패는 Alert. 열 수 없는 메뉴는 안내.

### SCR-22 독서 통계

- 목적: 일·주·달 단위 독서 시간과 누적 값을 본다.
- 구성: 누적 합계, 기간 단위 탭, 이전·다음 기간 버튼, 차트, D-day 바로가기.
- 동작 → 결과: 기간 이동 → `GET /api/me/reading-stats?date=…`. 오늘이 속한 기간에서는 다음 버튼 비활성.
- 예외: 지난 기간 조회 실패는 차트 자리에 다시 시도 ([reading/rules.md](../domains/reading/rules.md#4-오늘통계)).

### SCR-23 알림 설정

- 목적: 독서 알림 켜기·끄기와 주간 목표를 정한다.
- 구성: "독서 알림 받기" 스위치, "이른 아침·늦은 저녁 알림 끄기" 스위치, 주간 목표 분(±·미리 정한 값), 권한 안내.
- 동작 → 결과: 값을 바꿀 때마다 `PUT /api/me/reminder-settings`로 저장하고 알림을 다시 예약한다.
- 예외: 저장 실패는 토스트. 권한이 없으면 상태에 맞는 안내 ([reminder/rules.md](../domains/reminder/rules.md#3-다시-예약과-취소)).

### SCR-24 D-day

- 목적: 독서 목표(권수)와 연속 독서 달력을 관리한다.
- 구성: 연속 일수·방어권, 월 달력(읽음·방어), 목표 목록(추가·수정·삭제).
- 동작 → 결과: 목표 저장 → `PUT /api/dday` (보낸 목록이 전체).
- 예외: 불러오기·저장 실패 Alert. 그 달 기록이 없으면 "이 달의 독서 기록이 아직 없어요." 달력은 서버만 기록한다 ([dday/rules.md](../domains/dday/rules.md#2-달력)).

### SCR-25 레벨·보상

- 목적: 레벨·경험치·재화·부스터 상태를 본다.
- 구성: 레벨 이름·진행 바, 재화, 연속 독서, 이번 주 독서, 부스터 남은 시간, 퀘스트·상점 바로가기.
- 동작 → 결과: 퀘스트·상점으로 이동.
- 예외: 레벨·통계 조회가 실패하면 로그만 남기고 이미 받은 값을 그대로 둔다.

### SCR-26 퀘스트

- 목적: 일일·주간 퀘스트 진행을 본다.
- 구성: 일일 3개·주간 목록, 진행 바, 레벨·상점 바로가기.
- 동작 → 결과: 달성 보상은 독서 완료 때 자동 지급되므로 받기 버튼이 없다 ([reward/rules.md](../domains/reward/rules.md#4-일일-퀘스트)).
- 예외: 새로 불러오기 실패는 토스트.

### SCR-27 상점

- 목적: 재화로 방어권·부스터를 산다.
- 구성: 재화 잔액, 상품 목록, 수량 선택, 구매 확인.
- 동작 → 결과: 구매 → `POST /api/shop/items/{itemId}/purchase` (보유 개수를 함께 보냄) 후 잔액·보유 개수 갱신.
- 예외: 재화 부족·개수 불일치(409)는 "구매에 실패했어요" 등 Alert. 결과 확인 실패는 다시 조회를 안내 ([reward/rules.md](../domains/reward/rules.md#5-상점)).

### SCR-28 비밀번호 재설정 (웹)

- 목적: 메일 링크로 새 비밀번호를 정한다. 앱이 아니라 서버가 그리는 HTML 페이지다.
- 구성: 새 비밀번호 입력 폼.
- 동작 → 결과: 제출(`POST /email/reset`) → 성공 문구. 모든 토큰이 무효가 된다.
- 예외: 토큰 만료(15분)·재사용이면 오류 문구 ([user/rules.md](../domains/user/rules.md#4-비밀번호-재설정)).
