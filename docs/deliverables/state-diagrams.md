> 기준: main@cac7097 · 최종 확인: 2026-12-15 · 담당: 전체

# 상태 다이어그램

코드의 enum과 상태를 바꾸는 메서드를 읽고 그렸다. **코드에 있는 전이만** 그린다. 규칙 수치(기준 시간·개수)는 다시 쓰지 않고 각 도메인 rules.md로 링크한다.
클래스 구조는 [domain-model.md](./domain-model.md)에 있다.

| # | 대상 | 상태를 가진 곳 |
|---|---|---|
| 1 | [독서 기록](#1-독서-기록-readingstatus) | `ReadingRecord.status` (`ReadingStatus`) |
| 2 | [독서 인증](#2-독서-인증-certificationstatus) | `Certification.status` (`CertificationStatus`) + `readingSessionId` |
| 3 | [회원 상태와 역할](#3-회원-상태-userstatus와-역할-role) | `User.status` (`UserStatus`), `User.role` (`Role`) |
| 4 | [퀘스트](#4-퀘스트-queststatus) | `UserQuest.status` (`QuestStatus`) |
| 5 | [D-day 달력](#5-d-day-달력-ddayrecordstatus) | `DdayRecord.status` (`DdayRecordStatus`) |
| 6 | [신고와 블라인드](#6-신고와-블라인드-리뷰독후감문장) | `reviews`·`book_reports`·`sentences`의 `report_count`·`is_blinded` |
| 7 | [경험치 부스터와 방어권](#7-경험치-부스터와-방어권) | `UserItem.quantity`, `UserBuff.remainingSeconds` |
| 8 | [독서 세션 보상 지급](#8-독서-세션-보상-지급) | `reward_transactions` 지급 기록 + `ReadingSessionReward` |
| 9 | [Refresh Token](#9-refresh-token) | `RefreshToken.revokedAt`·`replacedById`·`graceUsedAt` |
| 10 | [비밀번호 재설정 토큰](#10-비밀번호-재설정-토큰) | `PasswordResetToken.usedAt`·`expiresAt` |
| 11 | [로그인·재설정 시도 제한](#11-로그인재설정-시도-제한) | `AuthAttempt.attemptCount`·`lockedUntil` |

상태로 그리지 않은 것: `ReadingRecord.isPublic`·`Review.isPublic`·`BookReport.isPublic`(공개 여부 켜고 끄기), `ReminderSetting.enabled`(설정 값), `ShopItem.active`(코드에서 바꾸는 곳 없음). 모두 값 하나를 그대로 바꾸는 설정이라 전이 규칙이 없다.

---

## 1. 독서 기록 (ReadingStatus)

한 회차(`ReadingRecord`)의 상태다. 다회독은 완독한 회차를 되돌리지 않고 **새 회차를 만든다** (새 인스턴스가 `NOT_STARTED`로 시작).

```mermaid
stateDiagram-v2
  state "읽기 전 NOT_STARTED" as NOT_STARTED
  state "읽는 중 IN_PROGRESS" as IN_PROGRESS
  state "완독 COMPLETED" as COMPLETED

  [*] --> NOT_STARTED : 회차 생성
  NOT_STARTED --> IN_PROGRESS : 페이지 1 이상 저장 또는 세션 저장
  NOT_STARTED --> COMPLETED : 완독 처리 또는 마지막 쪽 저장
  IN_PROGRESS --> IN_PROGRESS : 페이지 변경 또는 세션 저장
  IN_PROGRESS --> COMPLETED : 완독 처리 또는 마지막 쪽 도달
  COMPLETED --> COMPLETED : 완독 처리 다시 요청
  NOT_STARTED --> [*] : 책 삭제 또는 탈퇴
  IN_PROGRESS --> [*] : 책 삭제 또는 탈퇴
  COMPLETED --> [*] : 책 삭제 또는 탈퇴

  note right of COMPLETED
    페이지 수정과 세션 추가는 거절된다
    다시 읽으려면 새 회차를 만든다
  end note
```

| 현재 상태 | 이벤트 / API | 다음 상태 | 조건 | 코드 위치 |
|---|---|---|---|---|
| (없음) | `POST /api/books/{bookId}/reading-records` | `NOT_STARTED` | 그 책에 끝나지 않은 회차가 없음 (있으면 409). 회차 = 마지막 회차 + 1 | `ReadingRecordService.create` → `ReadingRecord.start` |
| (없음) | `POST /api/reading-sessions` | `NOT_STARTED` → 바로 `IN_PROGRESS`/`COMPLETED` | 그 책에 회차가 하나도 없을 때 1회차를 만들고 같은 요청에서 세션을 적용 | `ReadingSessionService.findOrStartCurrentRecord` |
| `NOT_STARTED` | `PATCH /api/reading-records/{id}` (`currentPage`) | `IN_PROGRESS` | 0 < 페이지 < 전체 쪽수. `startedAt` 기록 | `ReadingRecord.updatePage` |
| `NOT_STARTED` | `POST /api/reading-sessions` | `IN_PROGRESS` | 종료 페이지와 관계없이 세션이 저장되면 시작. `startedAt` 기록 | `ReadingRecord.applySession` |
| `NOT_STARTED`, `IN_PROGRESS` | `PATCH /api/reading-records/{id}` (`currentPage` = 전체 쪽수) | `COMPLETED` | `currentPage`·`completedAt` 기록 | `ReadingRecord.updatePage` → `complete` |
| `NOT_STARTED`, `IN_PROGRESS` | `POST /api/reading-sessions` (`endPage` = 전체 쪽수) | `COMPLETED` | 종료 페이지가 현재 페이지보다 클 때만 페이지 갱신 | `ReadingRecord.applySession` → `complete` |
| `NOT_STARTED`, `IN_PROGRESS` | `POST /api/reading-records/{id}/complete` | `COMPLETED` | 페이지를 전체 쪽수로 맞춤. `startedAt`이 없으면 지금으로 | `ReadingRecordService.complete` → `ReadingRecord.complete` |
| `NOT_STARTED` | `POST /api/books/{bookId}/reading-records` (본문에 `currentPage`) | `IN_PROGRESS`/`COMPLETED` | 생성 직후 위의 `updatePage` 규칙을 그대로 적용 | `ReadingRecordService.create` → `apply` |
| `IN_PROGRESS` | `PATCH` 페이지 변경, 세션 저장 | `IN_PROGRESS` | 페이지를 0으로 내려도 `NOT_STARTED`로 돌아가지 않음 | `updatePage`, `applySession` |
| `COMPLETED` | `PATCH` 페이지 변경 | `COMPLETED` (거절) | `IllegalArgumentException` — "새 회차를 시작해주세요" | `ReadingRecord.updatePage` |
| `COMPLETED` | `POST /api/reading-sessions` | `COMPLETED` (거절) | 최근 회차가 완독이면 409 | `ReadingSessionService.findOrStartCurrentRecord` |
| `COMPLETED` | `POST .../complete` | `COMPLETED` | 아무것도 바꾸지 않음 | `ReadingRecord.complete` |
| 모든 상태 | `DELETE /api/books/{bookId}` | (삭제) | 인증·세션·회차·독후활동을 함께 지움 | `BookService.deleteBook` |
| 모든 상태 | `DELETE /api/me` (탈퇴) | (삭제) | `UserWithdrawnEvent` | `ReadingCleanupListener` |

페이지 범위·세션 시간 규칙: [reading/rules.md](../domains/reading/rules.md)

---

## 2. 독서 인증 (CertificationStatus)

판정은 **만들 때 한 번** 정해지고 바뀌지 않는다. 그 뒤에 바뀌는 것은 `PASSED` 인증이 세션에 연결되는지(`readingSessionId`)뿐이다.

```mermaid
stateDiagram-v2
  state judge <<choice>>
  state "실패 FAILED" as FAILED
  state "확인 불가 UNVERIFIED" as UNVERIFIED
  state "통과 PASSED" as PASSED
  state PASSED {
    state "세션 미연결" as Unlinked
    state "세션 연결됨" as Linked
    [*] --> Unlinked
    Unlinked --> Linked : 세션 저장 때 이 인증 id를 보냄
  }

  [*] --> judge : 인증 사진 올림
  judge --> FAILED : 책 페이지가 아님 또는 사진 재사용
  judge --> UNVERIFIED : 글자 부족 또는 쪽 번호가 범위 밖
  judge --> PASSED : 문제 없음 또는 AI 사용 한도 초과
  FAILED --> [*] : 책 삭제 또는 탈퇴
  UNVERIFIED --> [*] : 책 삭제 또는 탈퇴
  PASSED --> [*] : 책 삭제 또는 탈퇴
```

| 현재 상태 | 이벤트 / API | 다음 상태 | 조건 | 코드 위치 |
|---|---|---|---|---|
| (없음) | `POST /api/reading-records/{id}/certifications` | `FAILED` | AI가 책 페이지가 아니라고 확실히 판단, 또는 세션에 연결된 내 `PASSED` 인증과 글자가 거의 같음. 실패 사유가 확인 불가보다 우선 | `CertificationVerifier.verify` |
| (없음) | 같음 | `UNVERIFIED` | 실패 사유는 없고, 읽은 글자가 너무 적거나 쪽 번호가 보낸 범위 밖 | `CertificationVerifier.verify` |
| (없음) | 같음 | `PASSED` (미연결) | 위 사유가 없음. AI 사용 한도 초과(429)도 검사 없이 `PASSED` + `aiSkipped = true` | `CertificationVerifier.verify`, `Certification.of` |
| `PASSED` 미연결 | `POST /api/reading-sessions` (`photoVerificationId`) | `PASSED` 연결됨 | 내 인증 + `PASSED` + 아직 다른 세션에 안 쓰임. 아니면 연결 없이 세션만 저장 | `ReadingSessionService.linkCertification` → `Certification.linkSession` |
| `FAILED`, `UNVERIFIED` | 세션 저장 | 변화 없음 | `isLinkableToSession()`이 false | `Certification.isLinkableToSession` |
| 모든 상태 | 책 삭제, 탈퇴 | (삭제) | | `BookService.deleteBook`, `ReadingCleanupListener` |

- 사진 인증 추가 보상은 **연결됨 + `aiSkipped`가 아님**일 때만 준다 (`Certification.isRewardable`). AI 한도 초과 통과는 보상에서 빠진다.
  > ⚠️ [TODO-23](../known-issues.md#todo-23)
- 판정 기준 수치: [reading/rules.md](../domains/reading/rules.md)

---

## 3. 회원 상태 (UserStatus)와 역할 (Role)

### 회원 상태

DB에 저장된 `status`와 실제로 쓰는 상태(`effectiveStatus(now)`)가 다를 수 있다. 정지 끝 시각이 지나면 `status`는 `SUSPENDED` 그대로지만 정지가 아닌 것으로 본다 (스케줄러 없음).

```mermaid
stateDiagram-v2
  state "ACTIVE (status NULL)" as Fresh
  state "ACTIVE" as Active
  state "SUSPENDED 저장됨" as Suspended
  state Suspended {
    state "정지 중" as SuspendedNow
    state "끝 시각 지남 (실제로는 ACTIVE)" as SuspensionOver
    [*] --> SuspendedNow
    SuspendedNow --> SuspensionOver : 끝 시각이 지남
  }

  [*] --> Fresh : 가입
  Fresh --> Suspended : 관리자 정지
  Active --> Suspended : 관리자 정지
  Suspended --> Suspended : 관리자 다시 정지
  Suspended --> Active : 관리자 정지 해제
  Fresh --> [*] : 탈퇴
  Active --> [*] : 탈퇴
  Suspended --> [*] : 탈퇴, 끝 시각이 지난 뒤만
```

| 현재 상태 | 이벤트 / API | 다음 상태 | 조건 | 코드 위치 |
|---|---|---|---|---|
| (없음) | `POST /api/auth/signup` | `status = NULL` (ACTIVE로 봄) | | `UserService.signup` |
| NULL, `ACTIVE`, `SUSPENDED` | `PUT /api/admin/users/{userId}/suspension` | `SUSPENDED` (정지 중) | 관리자만. 대상이 자기 자신·ADMIN이면 400. 끝 시각은 없거나 지금 뒤. 다시 정지하면 사유·끝 시각을 새 값으로. 세션 무효화 | `UserAdminService.suspend` → `User.suspend` |
| `SUSPENDED` 정지 중 | 시간 경과 | `SUSPENDED` 끝 시각 지남 | `suspendedUntil`이 지금 이전 (끝 시각이 NULL이면 무기한) | `User.isSuspendedAt`, `effectiveStatus` |
| `SUSPENDED` | `DELETE /api/admin/users/{userId}/suspension` | `ACTIVE` | 정지 정보 전부 지움. ADMIN에게도 가능. `SUSPENDED`가 아니면 아무것도 안 함 | `UserAdminService.unsuspend` → `User.unsuspend` |
| NULL, `ACTIVE`, 끝 시각 지남 | `DELETE /api/me` | (삭제) | 현재 비밀번호 확인. 정지 중에는 로그인이 403이고 세션이 무효화돼 부를 수 없다 | `UserService.withdraw` |

정지된 회원에게 생기는 일(로그인 403, 글 숨김, 랭킹 제외): [user/rules.md](../domains/user/rules.md), [review/rules.md](../domains/review/rules.md)

### 역할

```mermaid
stateDiagram-v2
  [*] --> USER : 가입
  USER --> ADMIN : 관리자가 역할 변경
  USER --> USER : 같은 역할로 변경 요청
  note right of ADMIN
    API로 ADMIN을 USER로 바꿀 수 없다
    첫 관리자와 강등은 DB에서 직접
  end note
```

| 현재 상태 | 이벤트 / API | 다음 상태 | 조건 | 코드 위치 |
|---|---|---|---|---|
| (없음) | `POST /api/auth/signup` | `USER` | 항상 `USER` | `UserService.signup` |
| `USER` | `PATCH /api/admin/users/{userId}/role` (`ADMIN`) | `ADMIN` | 관리자만, 자기 자신 아님. 바뀌면 세션 무효화 | `UserAdminService.changeRole` → `User.changeRole` |
| `USER` | 같은 API (`USER`) | `USER` | 같은 역할이면 아무것도 안 함 | `UserAdminService.changeRole` |
| `ADMIN` | 같은 API | `ADMIN` (거절) | 대상이 ADMIN이면 400 `CANNOT_MODIFY_ADMIN` | `UserAdminService.requireModifiable` |

---

## 4. 퀘스트 (QuestStatus)

회원에게 배정된 퀘스트 한 건(`UserQuest`)의 상태다. 일일·주간이 같은 상태 기계를 쓰고, 다른 것은 만드는 시점과 기간뿐이다.
보상 수령 API는 없다. 목표에 닿으면 **같은 요청 안에서 바로 지급**하므로 `COMPLETED`는 보통 저장되지 않고 지나간다.

```mermaid
stateDiagram-v2
  state "진행 중 IN_PROGRESS" as IN_PROGRESS
  state "달성 COMPLETED" as COMPLETED
  state "보상 지급됨 REWARDED" as REWARDED

  [*] --> IN_PROGRESS : 그날 또는 그 주 첫 조회나 첫 보상 때 생성
  IN_PROGRESS --> IN_PROGRESS : 독서 세션 반영, 목표 미달
  IN_PROGRESS --> COMPLETED : 독서 세션 반영, 목표 도달
  COMPLETED --> REWARDED : 같은 요청에서 재화와 경험치 지급
  REWARDED --> [*] : 탈퇴

  note right of COMPLETED
    기간이 지난 퀘스트는 상태가 바뀌지 않고
    목록에서만 빠진다
  end note
```

| 현재 상태 | 이벤트 / API | 다음 상태 | 조건 | 코드 위치 |
|---|---|---|---|---|
| (없음) | `GET /api/quests` | `IN_PROGRESS` | 오늘의 일일 퀘스트가 없으면 `DailyQuestPicker`로 뽑아 생성, 이번 주 주간 퀘스트가 없으면 `WeeklyQuest` 전부 생성. 계정 잠금 뒤 다시 확인해 중복 생성 방지 | `QuestService.getTodayQuests` → `getOrCreate` |
| (없음) | `POST /api/rewards/reading-sessions/{id}`, 정산 | `IN_PROGRESS` | 세션이 **오늘·이번 주**에 끝났을 때만 없으면 생성. 지난 날·지난 주 세션은 이미 있던 퀘스트에만 반영 | `QuestService.recordReadingSession` |
| `IN_PROGRESS` | 독서 완료 보상 (세션 1건) | `IN_PROGRESS` | 진행값 += 세션 1회 또는 독서 분. 목표 미달 | `UserQuest.updateProgress` |
| `IN_PROGRESS` | 같음 | `COMPLETED` | 진행값이 목표 이상 (목표에서 멈춤). `completedAt` 기록 | `UserQuest.updateProgress` |
| `COMPLETED` | 같은 요청 | `REWARDED` | 상태가 `COMPLETED`인 퀘스트는 모두 지급. 진행값이 0인 세션이어도 남아 있던 `COMPLETED`를 지급 | `QuestService.grantReward` → `UserQuest.claimReward` |
| `REWARDED` | 독서 완료 보상 | `REWARDED` | `updateProgress`가 아무것도 안 함. `claimReward`를 다시 부르면 `QUEST_ALREADY_REWARDED` | `UserQuest.updateProgress`, `claimReward` |
| 모든 상태 | 탈퇴 | (삭제) | | `RewardCleanupListener` |

| | 일일 | 주간 |
|---|---|---|
| 정의 | `DailyQuest` enum (하루치를 골라 배정) | `WeeklyQuest` enum (전부 배정) |
| 기간 | 서버 날짜 하루 | 한국 시간 월요일 시작 한 주 (`RankingWeek`) |
| 지급 기록 사유 | `DAILY_QUEST` | `DAILY_QUEST` (같은 값) |

퀘스트 목록·목표·보상 수치: [reward/rules.md](../domains/reward/rules.md)

---

## 5. D-day 달력 (DdayRecordStatus)

하루 한 건(`DdayRecord`)의 상태다. 기록이 없는 날은 "빈 날"이다. 달력은 서버만 쓴다 (`PUT /api/dday`는 목표만 저장하고 `records`를 무시).

```mermaid
stateDiagram-v2
  state "읽음 READ" as READ
  state "방어 PROTECTED" as PROTECTED

  [*] --> READ : 독서 완료 보상
  [*] --> PROTECTED : 방어권 자동 차감
  PROTECTED --> READ : 독서 완료 보상, 방어권 1개 환불
  READ --> READ : 독서 완료 보상
  READ --> [*] : 탈퇴
  PROTECTED --> [*] : 탈퇴
```

| 현재 상태 | 이벤트 / API | 다음 상태 | 조건 | 코드 위치 |
|---|---|---|---|---|
| 빈 날 | `POST /api/rewards/reading-sessions/{id}`, 정산 | `READ` | 세션이 **끝난 날짜**로 기록 (요청 날짜가 아님) | `DdayCalendarService.markRead` (port `DdayCalendar`) |
| 빈 날 | `GET /api/rewards`, `GET /api/dday`, `GET /api/me/reminder-status`, 독서 완료 보상 | `PROTECTED` | 기준일 전날까지의 빈 날마다 방어권 1개. 연속 일수가 0이면 쓰지 않음. 방어권이 떨어지면 멈춤 | `StreakService.settleBefore` → `DdayCalendarService.markProtected` |
| `PROTECTED` | 독서 완료 보상 (그날 끝난 세션) | `READ` | 보상이 늦게 처리돼 이미 방어로 막힌 날이면 먼저 방어권 1개를 돌려주고 `READ`로 바꿈 | `StreakService.refundShieldIfProtected`, `DdayRecord.changeStatus` |
| `READ` | 독서 완료 보상 | `READ` | 아무것도 안 함 | `DdayCalendarService.markRead` |
| 모든 상태 | 탈퇴 | (삭제) | | `DdayCleanupListener` |

연속 일수는 `READ`만 센다 (`PROTECTED`는 끊기지 않게만 함, `StreakCalculator`). 자세히: [dday/rules.md](../domains/dday/rules.md), [reward/rules.md](../domains/reward/rules.md)

---

## 6. 신고와 블라인드 (리뷰·독후감·문장)

리뷰(`Review`), 독후감(`BookReport`), 문장(`Sentence`)이 **같은 규칙**을 쓴다. 상태는 enum이 아니라 `report_count`·`is_blinded` 두 칸으로 정해지고, 엔티티 메서드가 아니라 리포지토리의 원자적 UPDATE로만 바뀐다.

```mermaid
stateDiagram-v2
  state "정상 (신고 0)" as Normal
  state "신고됨 (기준 미만)" as Reported
  state "블라인드" as Blinded

  [*] --> Normal : 작성
  Normal --> Reported : 다른 회원 신고
  Reported --> Reported : 다른 회원 신고, 기준 미만
  Reported --> Blinded : 신고 수가 기준에 닿음
  Normal --> Blinded : 관리자 블라인드
  Reported --> Blinded : 관리자 블라인드
  Blinded --> Normal : 관리자 해제, 신고 수 0
  Reported --> Normal : 관리자 해제 요청, 신고 수 0
  Normal --> [*] : 작성자 삭제 또는 탈퇴
  Reported --> [*] : 작성자 삭제 또는 탈퇴
  Blinded --> [*] : 작성자 삭제 또는 탈퇴
```

| 현재 상태 | 이벤트 / API | 다음 상태 | 조건 | 코드 위치 |
|---|---|---|---|---|
| 정상, 신고됨 | `POST /api/reviews/{reviewId}/reports`, `POST /api/book-reports/{bookReportId}/reports`, `POST /api/sentences/{sentenceId}/reports` | 신고됨 | 볼 수 있는 글(공개·블라인드 아님·작성자 정지 아님. 독후감·문장은 완독한 회차의 글이고 신고자도 같은 ISBN을 완독)이고 내 글이 아님. 같은 사람 한 번, 하루 신고 제한 안. 신고 수 + 1이 기준 미만 | `ReviewSocialService.report`, `CommunityReportService.reportBookReport`·`reportSentence` → `*Repository.addReport` |
| 신고됨 | 같음 | 블라인드 | 신고 수 + 1 ≥ 기준 (`review.blind-threshold`). `blinded_at` 기록 | `*Repository.addReport` (UPDATE 한 문장) |
| 블라인드 | 같음 | 블라인드 (거절) | 블라인드 글은 볼 수 없는 글이라 404 | `ReviewSocialService.requireVisible`, `CommunityQueryRepository.findVisible*Author` |
| 정상, 신고됨 | `PATCH /api/admin/reviews/{reviewId}/blind`, `PATCH /api/admin/book-reports/{bookReportId}/blind`, `PATCH /api/admin/sentences/{sentenceId}/blind` (블라인드) | 블라인드 | 관리자만. 이미 블라인드면 아무것도 안 함 | `ReviewAdminService.changeBlind`, `CommunityAdminService.change*Blind` → `*Repository.blind` |
| 블라인드, 신고됨 | 같은 API (해제) | 정상 | `is_blinded = false`, `report_count = 0`. 신고 기록은 남아 같은 사람이 다시 신고할 수 없음. 블라인드가 아니어도 신고 수를 0으로 | `*Repository.unblind` |
| 모든 상태 | 작성자 삭제 API, 책 삭제, 탈퇴 | (삭제) | 신고·좋아요 행은 DB `ON DELETE CASCADE` | `ReviewService`, `BookReportService`, `SentenceService`, `ReviewCleanupListener` |

- 정지된 작성자의 글이 숨겨지는 것은 이 상태와 별개다. 작성자 상태(3장)로 조회 때 거른다.
- 기준 신고 수·하루 신고 제한: [review/rules.md](../domains/review/rules.md)

---

## 7. 경험치 부스터와 방어권

둘 다 상점 아이템이고 보유 개수는 `UserItem.quantity`다. 부스터는 쓰면 `UserBuff` 한 행이 생기고, 그 행의 남은 시간이 독서 보상 때 줄어든다.
**유효 기간·만료 시각은 없다.** "적용 중"도 저장되는 상태가 아니다. 남은 시간은 독서 완료 보상을 받을 때만 줄어든다 (앱 위젯은 독서 중 화면에서만 줄여 보여준다).

### 경험치 부스터 (한 개 기준)

```mermaid
stateDiagram-v2
  state "보유 (UserItem 수량)" as Owned
  state "남은 시간 있음 (UserBuff)" as Remaining
  state "소진 (남은 시간 0)" as Exhausted

  [*] --> Owned : 상점 구매
  Owned --> Remaining : 부스터 사용
  Remaining --> Remaining : 독서 보상이 일부 시간 사용
  Remaining --> Exhausted : 독서 보상이 남은 시간을 다 사용
  Owned --> [*] : 탈퇴
  Remaining --> [*] : 탈퇴
  Exhausted --> [*] : 탈퇴
```

| 현재 상태 | 이벤트 / API | 다음 상태 | 조건 | 코드 위치 |
|---|---|---|---|---|
| (없음) | `POST /api/shop/items/{itemId}/purchase` | 보유 | 재화 충분, 앱이 보낸 보유 개수가 서버와 같음. 수량 += 묶음 × 구매 수량 | `ShopService.purchase` → `UserItem.addQuantity` |
| 보유 | `POST /api/rewards/boosters/use` | 남은 시간 있음 | 부스터 보유 1개 이상, 앱이 보낸 보유 개수가 서버와 같음. 수량 − 1, `UserBuff`(켜짐, 30분) 생성. 이미 남은 부스터가 있어도 한 행 더 생김 | `BoosterService.use` → `UserItem.deductQuantity` |
| 남은 시간 있음 | `POST /api/rewards/reading-sessions/{id}`, 정산 (세션당 기본 보상 1번) | 남은 시간 있음 / 소진 | 켠 순서대로, 남은 시간·켠 뒤 세션 종료까지 지난 시간·아직 적용 안 된 독서 시간 중 가장 작은 만큼 차감 | `RewardService.grantReadingExperience` → `UserBuff.consume` |
| 소진 | — | 소진 | 행은 지우지 않고 조회에서만 빠짐 (`remainingSeconds > 0` 조건). `buffActivated`는 true 그대로 | `UserBuffRepository.findRemainingBuffs` |
| 모든 상태 | 탈퇴 | (삭제) | | `RewardCleanupService` |

`remaining_seconds`가 NULL인 옛 행은 적용하지 않는다 ([reward/data.md](../domains/reward/data.md)).

### 방어권 (한 개 기준)

```mermaid
stateDiagram-v2
  state "보유" as Owned
  state "사용됨 (빈 날을 방어)" as Used

  [*] --> Owned : 상점 구매
  Owned --> Used : 빈 날 자동 차감
  Used --> Owned : 그날 독서 보상이 늦게 들어와 환불
  Owned --> [*] : 탈퇴
  Used --> [*] : 다음 날 이후로 계속 사용됨
```

| 현재 상태 | 이벤트 / API | 다음 상태 | 조건 | 코드 위치 |
|---|---|---|---|---|
| (없음) | `POST /api/shop/items/{itemId}/purchase` | 보유 | 부스터와 같음 | `ShopService.purchase` |
| 보유 | 보상·D-day·알림 조회, 독서 완료 보상 | 사용됨 | 5장의 `PROTECTED` 기록과 함께 | `StreakService.settleBefore` → `UserItem.deductQuantity` |
| 사용됨 | 독서 완료 보상 (방어된 날에 끝난 세션) | 보유 | 방어권 상품 중 첫 보유 행에 1개 더함 | `StreakService.refundShieldIfProtected` → `UserItem.addQuantity` |

수치(부스터 시간·배율, 상품·가격): [reward/rules.md](../domains/reward/rules.md)
> ⚠️ [ISSUE-LIMIT-9](../known-issues.md#issue-limit-9)

---

## 8. 독서 세션 보상 지급

독서 세션 한 건에 대한 보상 처리 상태다. 전용 상태 칸은 없고, `reward_transactions`에 그 세션 id로 남은 지급 기록(`READING_COMPLETE`·`PHOTO_CERTIFICATION`)으로 판단한다. 지급 내역은 `reading_session_rewards`에 남겨 다시 요청하면 그대로 돌려준다.

```mermaid
stateDiagram-v2
  state "미지급" as Unpaid
  state "기본 보상 지급됨" as BasePaid
  state "기본 + 사진 보상 지급됨" as AllPaid
  state photo <<choice>>

  [*] --> Unpaid : 독서 세션 저장
  Unpaid --> Unpaid : 3분 미만이라 거절
  Unpaid --> photo : 완료 화면 요청 또는 조회 때 정산
  photo --> BasePaid : 사진 인증 없음 또는 조회 실패
  photo --> AllPaid : 보상 대상 사진 인증 있음
  BasePaid --> BasePaid : 다시 요청, 저장된 내역 반환
  BasePaid --> AllPaid : 다시 요청, 사진 인증 확인됨
  AllPaid --> AllPaid : 다시 요청, 저장된 내역 반환
  BasePaid --> [*] : 탈퇴
  AllPaid --> [*] : 탈퇴
  Unpaid --> [*] : 탈퇴
```

| 현재 상태 | 이벤트 / API | 다음 상태 | 조건 | 코드 위치 |
|---|---|---|---|---|
| (없음) | `POST /api/reading-sessions` | 미지급 | 세션 저장 때 보상은 주지 않음 | `ReadingSessionService.create` |
| 미지급 | `POST /api/rewards/reading-sessions/{readingSessionId}` | 미지급 (거절) | 내 세션이 아니면 404, 3분 미만이면 `READING_SESSION_TOO_SHORT` | `ReadingSessionRewardService.grantInTransaction` |
| 미지급 | 같은 API | 기본 보상 지급됨 | 독서 경험치(부스터)·퀘스트·방어권 정산·D-day `READ`·레벨업을 한 트랜잭션으로. 내역 행 생성 | `ReadingSessionRewardService.grantBase` |
| 미지급 | 같은 API | 기본 + 사진 | 위에 더해, 트랜잭션 전에 조회한 사진 인증이 보상 대상 (2장) | `ReadingSessionRewardService.grant`, `ReadingSessionReward.recordPhotoBonus` |
| 미지급 | `GET /api/rewards`, `GET /api/dday` | 기본 보상 지급됨 / 기본 + 사진 | 끝난 지 10분 ~ 7일, 3분 이상, 한 번에 최대 10개. 실패하면 멈추고 다음 조회 때 다시 | `ReadingRewardSettlementService.settle` (dday는 port `ReadingRewardSettler`) |
| 기본 보상 지급됨 | 같은 API 다시 | 기본 + 사진 | 이전 요청 때 사진 인증 조회가 실패했고 이번에는 보상 대상으로 확인됨 | `ReadingSessionRewardService.grantInTransaction` |
| 기본 보상 지급됨, 기본 + 사진 | 같은 API 다시 | 같은 상태 | 지급하지 않고 저장된 내역 + 지금 레벨·재화 반환 (`baseGranted = false`) | `ReadingSessionRewardService.toResult` |
| 모든 상태 | 탈퇴 | (삭제) | | `RewardCleanupListener` |

- 7일보다 오래된 미지급 세션은 조회 때 정산하지 않는다. 완료 화면 API는 기간을 보지 않아 직접 부르면 지급된다.
- 처리 순서·정산 기준: [reward/rules.md](../domains/reward/rules.md)

---

## 9. Refresh Token

기기마다 한 행이다. 회전(재발급)하면 이전 토큰은 지우지 않고 `revokedAt`·`replacedById`를 남겨 재사용을 알아챈다.

```mermaid
stateDiagram-v2
  state "사용 가능" as Usable
  state "만료 (계산상)" as Expired
  state "교체됨" as Replaced
  state "유예 재발급 사용됨" as GraceUsed

  [*] --> Usable : 로그인 또는 재발급으로 발급
  Usable --> Replaced : 재발급 요청
  Usable --> Expired : 만료 시각 지남
  Replaced --> GraceUsed : 유예 시간 안에 이전 토큰으로 다시 요청
  Usable --> [*] : 로그아웃 또는 세션 무효화
  Replaced --> [*] : 유예 밖 재사용, 회원 세션 전부 무효화
  GraceUsed --> [*] : 다시 재사용, 회원 세션 전부 무효화
  Expired --> [*] : 세션 무효화 또는 탈퇴
```

| 현재 상태 | 이벤트 / API | 다음 상태 | 조건 | 코드 위치 |
|---|---|---|---|---|
| (없음) | `POST /api/auth/login`, `POST /api/auth/refresh` | 사용 가능 | 새 토큰 행 저장 | `UserService.issueTokens` |
| 사용 가능 | `POST /api/auth/refresh` | 교체됨 | 만료 전. 새 토큰 발급 후 `revokedAt`·`replacedById` 기록 | `RefreshToken.replaceWith` |
| 사용 가능 | 시간 경과 | 만료 | 재발급 요청은 401 (행은 남음) | `RefreshToken.isExpired` |
| 교체됨 | `POST /api/auth/refresh` (이전 토큰) | 유예 재발급 사용됨 | 교체 후 유예 시간 안, 유예를 아직 안 씀, 교체 때 내준 토큰이 아직 안 쓰임. 그 토큰은 지우고 새로 발급 | `RefreshToken.canUseGrace`, `useGrace` |
| 교체됨, 유예 사용됨 | 같은 API | (삭제) | 위 조건이 아니면 재사용으로 보고 `token_version` + 1, 회원의 Refresh 전부 삭제, 401 | `UserService.refresh` → `invalidateSessions` |
| 사용 가능 | `POST /api/auth/logout` | (삭제) | 그 토큰만 | `UserService.logout` |
| 모든 상태 | `POST /api/auth/logout-all`, 비밀번호 변경·재설정, 관리자 정지·역할 변경, 탈퇴 | (삭제) | 회원의 Refresh 전부 | `UserService.invalidateSessions`, `withdraw` |

수명·유예 시간: [user/rules.md](../domains/user/rules.md)

---

## 10. 비밀번호 재설정 토큰

```mermaid
stateDiagram-v2
  state "미사용" as Unused
  state "사용됨" as Used
  state "만료 (계산상)" as Expired

  [*] --> Unused : 재설정 메일 요청
  Unused --> Used : 비밀번호 재설정 성공
  Unused --> Used : 더 새 재설정 요청
  Unused --> Expired : 만료 시각 지남
  Unused --> [*] : 메일 발송 실패 또는 탈퇴
  Used --> [*] : 탈퇴
  Expired --> [*] : 탈퇴
```

| 현재 상태 | 이벤트 / API | 다음 상태 | 조건 | 코드 위치 |
|---|---|---|---|---|
| (없음) | `POST /api/auth/password/reset-request` | 미사용 | 가입된 이메일, 요청 제한 안 (11장). 메일 발송이 실패하면 지움 | `UserService.requestPasswordReset`, `discardResetToken` |
| 미사용 | 같은 API (다시 요청) | 사용됨 | 같은 회원의 **더 먼저 만든** 미사용 토큰만 무효화 | `UserService.invalidateOlderResetTokens` → `PasswordResetToken.use` |
| 미사용 | `POST /api/auth/password/reset` | 사용됨 | 만료 전. 새 비밀번호가 규칙에 맞음. 세션 무효화 | `UserService.resetPassword` |
| 사용됨, 만료 | 같은 API | 같은 상태 (거절) | 400 "재설정 링크가 유효하지 않습니다" | `UserService.resetPassword` |
| 모든 상태 | 탈퇴 | (삭제) | | `UserService.withdraw` |

---

## 11. 로그인·재설정 시도 제한

`AuthAttempt` 한 행이 키(이메일+IP 또는 이메일 전체) 하나의 실패·요청 횟수를 센다.

```mermaid
stateDiagram-v2
  state "세는 중" as Counting
  state "잠김" as Locked

  [*] --> Counting : 첫 실패 또는 첫 재설정 요청
  Counting --> Counting : 실패, 횟수 미달
  Counting --> Locked : 실패, 횟수 도달
  Counting --> Counting : 창 시간이 지나 처음부터 다시
  Locked --> Counting : 잠금이 끝난 뒤 다음 실패에서 초기화
  Counting --> Counting : 로그인 성공으로 초기화
  Counting --> [*] : 탈퇴
  Locked --> [*] : 탈퇴
```

| 현재 상태 | 이벤트 / API | 다음 상태 | 조건 | 코드 위치 |
|---|---|---|---|---|
| (없음), 세는 중 | `POST /api/auth/login` 실패, `POST /api/auth/password/reset-request` | 세는 중 / 잠김 | 횟수 + 1. 최대 횟수에 닿으면 `lockedUntil` 설정. 창 시간이나 잠금이 끝났으면 먼저 0으로 | `LoginAttemptLimiter.recordLoginFailure`·`consumePasswordResetRequest` → `AuthAttempt.increase` |
| 잠김 | 같은 API | 잠김 (거절) | 잠금 중이면 요청 거절 | `LoginAttemptLimiter.checkLoginAllowed`, `AuthAttempt.isLocked` |
| 세는 중 | `POST /api/auth/login` 성공 | 세는 중 (0) | 그 이메일+IP의 로그인 기록만 | `LoginAttemptLimiter.clearLoginFailures` → `AuthAttempt.clear` |
| 모든 상태 | 탈퇴 | (삭제) | 그 이메일의 모든 IP 기록 | `LoginAttemptLimiter.deleteAllOf` |

횟수·창 시간·잠금 시간: [user/rules.md](../domains/user/rules.md)
