> 기준: feature/003-session-sentence (스펙 003) + 스펙 005 · 최종 확인: 2026-11-23 · 담당: BE1

# 아키텍처

## 1. 전체 구성

```mermaid
flowchart TB
  subgraph Client["앱 (React Native · Expo)"]
    R[Expo Router 화면<br/>src/app] --> S[화면·Hook<br/>src/features/fe1·fe2]
    S --> A[도메인별 API 모듈<br/>features/*/api, src/api]
    A --> C[공통 Axios 클라이언트<br/>src/api/apiClient.ts]
  end
  C -- "HTTP / JSON · Bearer 토큰<br/>(운영 서버는 아직 HTTPS 없음)" --> F
  subgraph Server["서버 (Spring Boot 4.1 · Java 21)"]
    F[JwtAuthenticationFilter] --> P[presentation<br/>Controller · DTO]
    P --> AP[application<br/>Service · port · event]
    AP --> D[domain<br/>Entity · Policy · ErrorCode]
    AP --> I[infrastructure<br/>Repository · 외부 API · 리스너]
  end
  I --> DB[(PostgreSQL<br/>Supabase)]
  I --> Y[YES24 Open API]
  I --> M[Gmail SMTP]
  I --> G[Gemini API<br/>독서 인증·책 추천]
```

| 계층 | 책임 |
|---|---|
| presentation | HTTP 요청·응답, 입력값 검증, DTO 변환. Entity를 그대로 응답하지 않는다 |
| application | 유스케이스 실행, 트랜잭션, 다른 도메인과의 연결. 지연 로딩은 이 계층의 트랜잭션 안에서 끝낸다 (`open-in-view=false`) |
| domain | 핵심 규칙(페이지 범위, 경험치 계산 등)과 상태 변경 |
| infrastructure | DB, 외부 API(YES24·메일·Gemini), port 구현, 이벤트 리스너, 초기 데이터 |

**시간대**: 서버는 시작할 때 기본 시간대를 `Asia/Seoul`로 고정한다 (`ChaekdamiApplication.useServerTimeZone`). 그래서 `LocalDate.now()`·`LocalDateTime.now()`와 DB에 저장하는 시각은 서버 PC·배포 환경과 관계없이 한국 시간이고, 하루는 0시에 바뀐다.

## 2. 백엔드 도메인

| 도메인 | 패키지 | 담당 | 문서 |
|---|---|---|---|
| reading | `com.chaekdami.reading` | BE1 | [domains/reading](./domains/reading/) |
| review | `com.chaekdami.review` | BE3 | [domains/review](./domains/review/) |
| reward | `com.chaekdami.reward` | BE2 | [domains/reward](./domains/reward/) |
| dday | `com.chaekdami.dday` | BE2 | [domains/dday](./domains/dday/) |
| user | `com.chaekdami.user`, `com.chaekdami.config` | BE3 | [domains/user](./domains/user/) |
| reminder | `com.chaekdami.reminder` | BE3 | [domains/reminder](./domains/reminder/) |
| 공통 | `com.chaekdami.global` | — | `ErrorCode`, `BusinessException`, `PageResponse`, `BaseTimeEntity` |

## 3. 도메인끼리 연결

다른 도메인의 데이터가 필요할 때는 **port 인터페이스**(application에 정의, infrastructure에서 구현)나 **이벤트**를 쓰는 것이 원칙이다. 일부는 아직 직접 참조한다.

```mermaid
flowchart LR
  user -- "UserWithdrawnEvent" --> review & reward & dday & reading & reminder
  review -- "port: BookReader, ReadingRecordReader (JDBC)" --> reading
  review -- "UserNicknameReader" --> user
  reward -- "port: ReadingSessionReader, WeeklyReadingTimeReader" --> reading
  reward -- "port: UserNicknameReader, RankingTargetChecker (랭킹)" --> user
  reward -- "port: DdayCalendar" --> dday
  dday -- "port: StreakReader, ReadingRewardSettler" --> reward
  reading -. "직접: SentenceRepository (오늘 메모 수)" .-> review
  reading -- "port: SessionSentenceRecorder, BookActivityCleaner" --> review
  reminder -- "port: ReminderReadingReader, ReminderStreakReader, ReminderUserReader" --> reading & reward & user
```

| 연결 | 방식 | 위치 |
|---|---|---|
| 회원 탈퇴 → 독후활동·보상·D-day·서재·알림 설정 삭제 | 이벤트 `UserWithdrawnEvent` | `*CleanupListener` (reading은 `ReadingCleanupListener`) |
| 독서 세션 저장 → 문장 저장 | port (`SessionSentenceRecorder`), 같은 트랜잭션 | `review/infrastructure/SentenceServiceSessionSentenceRecorder` |
| 책 삭제 → 독후활동 삭제 | port (`BookActivityCleaner`), 같은 트랜잭션 | `review/infrastructure/ReviewBookActivityCleaner` |
| 독후활동 → 책·독서 기록 조회 | port (`BookReader`, `ReadingRecordReader`) + JDBC 구현 | `review/application/port`, `review/infrastructure/Jdbc*` |
| 보상 → 독서 세션 조회 | port (`ReadingSessionReader`) | `reward/infrastructure/ReadingSessionRepositoryReader` |
| 보상 랭킹 → 정지·관리자 제외 | port (`RankingTargetChecker`)와 집계 쿼리의 `RankingTargets` (읽기만) | `reward/infrastructure/RewardRankingTargetChecker` |
| 보상 랭킹 → 닉네임 조회 | port (`UserNicknameReader`) | `reward/infrastructure/RewardUserNicknameReader` |
| 보상 랭킹 → 독서 시간 집계 | port (`WeeklyReadingTimeReader`) | `reward/infrastructure/ReadingSessionTimeReader` |
| 보상 → 사진 인증 여부 | port (`PhotoCertificationChecker`) — 세션에 연결된 독서 인증 조회 | `CertificationPhotoChecker` → `CertificationService.isPhotoCertified` |
| 보상 → D-day 달력 (읽음·방어 기록, 달력 읽기) | port (`DdayCalendar`), 같은 트랜잭션 | `reward/infrastructure/RewardDdayCalendar` → `DdayCalendarService` |
| D-day → 방어권 정산·연속 일수 | port (`StreakReader`), 같은 트랜잭션 | `dday/infrastructure/DdayStreakReader` → `StreakService` |
| D-day 조회 → 받지 못한 독서 보상 정산 | port (`ReadingRewardSettler`) | `dday/infrastructure/DdayReadingRewardSettler` → `ReadingRewardSettlementService` |
| 알림 → 독서 세션·연속 독서·닉네임 | port (`ReminderReadingReader`, `ReminderStreakReader`, `ReminderUserReader`), 읽기만 (연속은 방어권 정산 포함) | `reminder/infrastructure/*ReminderReader` |
| 독서 → 문장 수 | 직접 참조 | `TodayReadingService` |
| 독후활동 이벤트 (`ReviewCreatedEvent` 등) | 발행만 하고 받는 곳 없음 | `review/application/event` |

## 4. 핵심 흐름

### 4.1 독서 → 보상

```
[FE1 독서 종료] POST /api/reading-sessions ──▶ 세션 저장, 현재 페이지·완독 갱신 (보상 처리 없음)
      ◀── { id(=readingSessionId), readingRecordId, status, ... }
[FE2 독서 완료 화면] 진입 시
      POST /api/rewards/reading-sessions/{readingSessionId}
      ──▶ 경험치(+부스터) · 퀘스트 진행·지급 · D-day 기록 · 레벨업 — 세션당 1번
      ◀── 지급 내역 (다시 부르면 처음 내역을 그대로)
      GET /api/quests (퀘스트 표시)
[완료 화면 요청이 실패했을 때] GET /api/rewards · GET /api/dday
      ──▶ 받지 못한 세션(끝난 지 10분~7일)을 같은 방식으로 먼저 지급한 뒤 조회 (스펙 023)
```

자세히: [domains/reward/rules.md](./domains/reward/rules.md), 결정 배경: [decisions/0003](./decisions/0003-reward-on-complete-screen.md)

### 4.2 로그인

```
POST /api/auth/login → Access(15분) + Refresh(90일) 발급
요청마다 Authorization: Bearer … → JwtAuthenticationFilter 검증 (token_version 비교)
401 → 앱이 POST /api/auth/refresh로 재발급 후 재시도
```

자세히: [domains/user/rules.md](./domains/user/rules.md), [conventions/api.md](./conventions/api.md#2-인증)

## 5. 프론트엔드

### 폴더

```text
frontend/src/
├── app/                 # Expo Router 라우트 파일 (얇게: 화면 컴포넌트를 불러오기만)
│   ├── _layout.tsx
│   ├── index.tsx        # → home.tsx (토큰 없으면 /auth/login으로)
│   ├── home.tsx
│   ├── auth/            # login · signup · forgot-password
│   ├── fe1/             # 서재·검색·등록·독서·커뮤니티
│   ├── fe2/             # user · review · reward · reading(완료)
│   └── reward/level.tsx
├── features/
│   ├── fe1/             # api · components · hooks · screens · constants · types · utils · assets
│   └── fe2/             # api · components · hooks · screens · types
├── api/                 # apiClient.ts (공통 Axios), authApi.ts, libraryApi.ts(서재 목록), reviewApi.ts(독후감)
├── components/          # 공용 컴포넌트 (BottomTabBar, Toast, WriteReviewButton …)
├── constants/           # routes.ts(라우트 상수 ROUTES, to*() 이동 함수), reading.ts, completeColors.ts
├── types/               # 두 파트가 함께 쓰는 타입 (book.ts)
└── utils/               # tokenStorage(SecureStore), navigation, alert, date, serverMessage, readingTimerStore
```

### 파트 나눔

| 파트 | 범위 | 화면 |
|---|---|---|
| FE1 | 서재, 도서 검색·등록, 서재 꾸미기, 독서 시작·종료, 커뮤니티, 랭킹 | `features/fe1/screens` |
| FE2 | 홈, 로그인·가입, 마이페이지, 독서 통계, D-day, 보상·퀘스트·상점, 독서 완료, 독후감 | `features/fe2/screens` |

`features/fe1`과 `features/fe2`는 서로 가져다 쓰지 않는다. 함께 쓰는 코드는 `src/`의 공용 폴더에 두고, 공용 코드는 두 파트를 가져오지 않는다 ([스펙 027](./specs/027-fe-part-decoupling/)).

### 라우트

화면 코드에서는 경로 문자열 대신 `ROUTES`와 `to*()` 함수를 쓴다 (`src/constants/routes.ts`).

| 경로 | 화면 |
|---|---|
| `/` | 홈 |
| `/auth/login` · `/auth/signup` · `/auth/forgot-password` | 로그인 · 가입 · 비밀번호 찾기 |
| `/fe1/library` · `/fe1/library-customize` | 서재 · 서재 꾸미기 |
| `/fe1/book-search` · `/fe1/book-info` · `/fe1/book-register` · `/fe1/manual-register` | 검색 · 책 정보 · 등록 · 직접 등록 |
| `/fe1/book-detail` | 서재 책 상세 |
| `/fe1/reading-start` · `/fe1/reading-end` | 독서 시작(타이머) · 독서 종료 |
| `/fe1/community` | 완독자 커뮤니티 |
| `/fe1/ranking` | 주간 랭킹 (경험치·독서 시간, [스펙 008](./specs/008-ranking-screen/)) |
| `/fe2/reading/reading-complete` | 독서 완료(보상) |
| `/fe2/review/review-write` · `/fe2/review/review-detail` | 독후감 작성 · 보기 |
| `/fe2/user/mypage` · `/fe2/user/reading-stats` · `/fe2/user/notification-settings` | 마이페이지 · 독서 통계 · 알림 설정 |
| `/fe2/reward/reward` · `/fe2/reward/quest` · `/fe2/reward/shop` · `/fe2/reward/dday` | 레벨·보상 · 퀘스트 · 상점 · D-day |

### API 모듈

| 모듈 | 부르는 API |
|---|---|
| `src/api/authApi.ts` | `/api/auth/*`, `/api/me` |
| `src/api/libraryApi.ts` | 서재 목록 (`GET /api/books`) |
| `features/fe1/api/readingApi.ts` | 검색·추천, 서재, 독서 기록, 세션, 문장, 오늘·통계(독서 시작 화면의 시간 요약) |
| `features/fe1/api/communityApi.ts` | 리뷰(평점·한줄평), 좋아요, 신고, 평점 요약, 완독자 커뮤니티(요약·항목), 독후감·문장 신고 |
| `features/fe1/api/rankingApi.ts` | 주간 랭킹 (경험치·독서 시간) |
| `features/fe1/api/photoVerifyApi.ts` | `POST /api/reading-records/{id}/certifications` — 독서 인증 (가장 최근 회차) |
| `features/fe2/api/rewardApi.ts` | 보상, 독서 완료 보상, 부스터, 퀘스트, 상점 |
| `features/fe2/api/ddayApi.ts` | D-day |
| `src/api/reviewApi.ts` | 독후감 |
| `features/fe2/api/todayReadingApi.ts`, `readingStatsApi.ts` | 오늘 독서, 독서 통계 |
| `features/fe2/api/userApi.ts` | 내 정보, 비밀번호 변경, 탈퇴 |
| `features/reminder/reminderApi.ts` | 알림용 상태, 알림 설정 (BE3) |

경로 일치 여부는 `python3 scripts/harness/contract-check.py`로 확인한다.
