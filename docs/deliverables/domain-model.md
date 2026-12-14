> 기준: main@cac7097 · 최종 확인: 2026-12-15 · 담당: 전체

# 도메인 모델 (클래스 다이어그램)

백엔드 `domain` 패키지의 엔티티·값 객체·enum·정책 클래스를 도메인별로 그린다. 필드와 메서드는 설계상 의미 있는 것만 적는다.
테이블 컬럼 전체는 각 도메인 data.md, 규칙 수치는 각 도메인 rules.md에 있다.

## 읽는 법

| 표기 | 뜻 |
|---|---|
| `<<Entity>>` | JPA 엔티티 (`@Entity`) |
| `<<Embeddable>>` | 엔티티 안에 들어가는 값 (`@Embeddable`) |
| `<<ValueObject>>` | 저장하지 않는 값 객체 (`record`) |
| `<<Policy>>` | 상태 없는 계산 규칙 (`final class` + static 메서드) |
| `<<enumeration>>` | enum |
| `<<external>>` | 다른 도메인의 클래스. 경계를 보여주려고 이름만 그린다 |
| `A --> B` (실선) | 객체 참조 (`@ManyToOne` 등 필드로 들고 있음) |
| `A ..> B` (점선) | ID 참조 (숫자 칸만 저장) 또는 사용 관계 |
| 메서드 끝 `$` | static 메서드 |

공통 원칙:

- 같은 도메인 안에서도 대부분 **ID 참조**다. 객체 참조(`@ManyToOne`)는 reading의 회차·세션·인증, review의 신고·좋아요, reward의 `UserQuest → Quest`, user의 토큰 두 개뿐이다.
- 도메인 경계를 넘는 참조는 **모두 ID 참조**다. DB 외래 키도 없다. 다른 도메인의 데이터는 port나 이벤트로 얻는다 ([architecture.md §3](../architecture.md#3-도메인끼리-연결), 아래 [도메인 간 port·이벤트](#도메인-간-port이벤트)).
- 모든 엔티티는 `userId`를 가진다. 이것은 user 도메인 `User.id`에 대한 ID 참조다. 다이어그램에서는 반복을 줄이려고 화살표를 생략한다.

## 공통 (global)

```mermaid
classDiagram
  direction LR
  class BaseTimeEntity {
    <<abstract>>
    +LocalDateTime createdAt
    +LocalDateTime updatedAt
  }
  class ErrorCode {
    <<interface>>
    +getCode() String
    +getStatus() int
    +getMessage() String
  }
  class BusinessException {
    +ErrorCode errorCode
  }
  class PageResponse~T~ {
    <<record>>
    +List~T~ items
    +int page
    +int size
    +long totalElements
    +boolean hasNext
    +from(Page source, Function mapper) PageResponse$
  }
  BusinessException --> ErrorCode
  ErrorCode <|.. ReviewErrorCode
  ErrorCode <|.. RewardErrorCode
  ErrorCode <|.. UserErrorCode
  BusinessException <|-- RewardException
```

- `BaseTimeEntity`를 상속하는 엔티티: `DdayGoal`, `DdayRecord`, `ReminderSetting`, `Sentence`, `Review`, `BookReport`, reward의 `RewardAccount`·`Quest`·`UserQuest`·`ShopItem`·`UserItem`·`UserBuff`·`ReadingSessionReward`. 나머지는 `createdAt`을 직접 가진다.
- reading 도메인은 `ErrorCode`를 쓰지 않고 `ResponseStatusException`·`IllegalArgumentException`을 던진다.

코드 위치: `com.chaekdami.global.entity`, `com.chaekdami.global.error`, `com.chaekdami.global.dto`

## reading — 서재·독서 기록·세션·인증

```mermaid
classDiagram
  direction LR
  class Book {
    <<Entity>>
    +Long id
    +Long userId
    +Long itemId
    +String title
    +String isbn
    +Integer totalPages
  }
  class ReadingRecord {
    <<Entity>>
    +Long id
    +Long userId
    +Integer round
    +ReadingStatus status
    +Integer currentPage
    +LocalDate goalDate
    +Integer goalPage
    +String memo
    +boolean isPublic
    +LocalDateTime startedAt
    +LocalDateTime completedAt
    +start(Book book, int round) ReadingRecord$
    +updatePage(int page, LocalDateTime now)
    +applySession(int endPage, LocalDateTime now)
    +complete(LocalDateTime now)
    +changeGoal(LocalDate goalDate, Integer goalPage)
    +changeMemo(String memo)
    +changePublic(boolean isPublic)
    +isCompleted() boolean
    +getProgressRate() int
  }
  class ReadingSession {
    <<Entity>>
    +int MIN_SECONDS$
    +int MAX_SECONDS$
    +Long id
    +Long userId
    +LocalDateTime startedAt
    +LocalDateTime endedAt
    +Integer durationSeconds
    +Integer startPage
    +Integer endPage
    +of(ReadingRecord record, int durationSeconds, int startPage, int endPage, LocalDateTime endedAt) ReadingSession$
  }
  class Certification {
    <<Entity>>
    +Long id
    +Long userId
    +String normalizedText
    +Integer detectedPage
    +Boolean bookPage
    +CertificationStatus status
    +Boolean aiSkipped
    +Long readingSessionId
    +of(...) Certification$
    +isRewardable() boolean
    +isLinkableToSession() boolean
    +linkSession(Long sessionId)
  }
  class ReadingStatus {
    <<enumeration>>
    NOT_STARTED
    IN_PROGRESS
    COMPLETED
  }
  class CertificationStatus {
    <<enumeration>>
    PASSED
    UNVERIFIED
    FAILED
  }
  ReadingRecord "0..*" --> "1" Book : book 객체 참조
  ReadingSession "0..*" --> "1" ReadingRecord : readingRecord 객체 참조
  Certification "0..*" --> "1" ReadingRecord : readingRecord 객체 참조
  Certification "0..1" ..> "0..1" ReadingSession : readingSessionId ID 참조
  ReadingRecord --> ReadingStatus
  Certification --> CertificationStatus
```

| 관계 | 다중도 | 참조 방식 | 설명 |
|---|---|---|---|
| Book → ReadingRecord | 1 : 0..* | 객체 (`@ManyToOne`) | 다회독이면 회차가 여러 개. (book_id, round) UNIQUE |
| ReadingRecord → ReadingSession | 1 : 0..* | 객체 | 타이머 한 번이 세션 하나 |
| ReadingRecord → Certification | 1 : 0..* | 객체 | 인증 사진 판정 결과 |
| ReadingSession ↔ Certification | 0..1 : 0..1 | ID (`readingSessionId`, UNIQUE) | 세션 저장 때 `PASSED` 인증 하나를 연결 |
| ReadingRecord → `ReadingRecord.getTotalPages()` | — | 객체 탐색 | 전체 쪽수는 `Book.totalPages`를 그대로 쓴다 |

- 회차 상태를 바꾸는 메서드는 `updatePage`·`applySession`·`complete` 셋이다 ([state-diagrams.md](./state-diagrams.md#1-독서-기록-readingstatus)).
- 세션의 시간·쪽 범위 검사는 `ReadingSession.of`에 있다. 수치는 [reading/rules.md](../domains/reading/rules.md).

코드 위치: `com.chaekdami.reading.domain`

## review — 문장·리뷰·독후감·신고

```mermaid
classDiagram
  direction LR
  class Sentence {
    <<Entity>>
    +Long id
    +Long userId
    +Long readingRecordId
    +Long bookId
    +LocalDate readDate
    +Integer pageNumber
    +String content
    +int reportCount
    +boolean isBlinded
    +LocalDateTime blindedAt
    +changeContent(String content)
    +changePageNumber(Integer pageNumber)
    +ownedBy(Long userId) boolean
  }
  class Review {
    <<Entity>>
    +Long id
    +Long userId
    +Long bookId
    +String isbn
    +short rating
    +String oneLine
    +boolean isSpoiler
    +boolean isPublic
    +int likeCount
    +int reportCount
    +boolean isBlinded
    +changeRating(int rating)
    +changeOneLine(String oneLine)
    +changeVisibility(boolean isPublic)
    +syncIsbn(String isbn)
    +ownedBy(Long userId) boolean
    +publiclyVisible() boolean
  }
  class BookReport {
    <<Entity>>
    +Long id
    +Long userId
    +Long readingRecordId
    +Long bookId
    +String content
    +boolean isPublic
    +int revision
    +int reportCount
    +boolean isBlinded
    +changeContent(String content) boolean
    +changeVisibility(boolean isPublic)
    +ownedBy(Long userId) boolean
  }
  class ReviewLike {
    <<Entity>>
    +Long userId
  }
  class ReviewReport {
    <<Entity>>
    +Long userId
    +ReportReason reason
    +String detail
  }
  class BookReportReport {
    <<Entity>>
    +Long userId
    +ReportReason reason
    +String detail
  }
  class SentenceReport {
    <<Entity>>
    +Long userId
    +ReportReason reason
    +String detail
  }
  class ReportReason {
    <<enumeration>>
    SPOILER
    ABUSIVE
    SPAM
    INAPPROPRIATE
    OTHER
  }
  class Book {
    <<external>>
  }
  class ReadingRecord {
    <<external>>
  }
  ReviewLike "0..*" --> "1" Review : review 객체 참조
  ReviewReport "0..*" --> "1" Review : review 객체 참조
  BookReportReport "0..*" --> "1" BookReport : bookReport 객체 참조
  SentenceReport "0..*" --> "1" Sentence : sentence 객체 참조
  ReviewReport --> ReportReason
  BookReportReport --> ReportReason
  SentenceReport --> ReportReason
  Review "0..1" ..> "1" Book : bookId ID 참조
  BookReport "0..1" ..> "1" ReadingRecord : readingRecordId ID 참조
  Sentence "0..*" ..> "1" ReadingRecord : readingRecordId ID 참조
```

| 관계 | 다중도 | 참조 방식 | 설명 |
|---|---|---|---|
| Book(reading) → Review | 1 : 0..1 | ID (`bookId`, UNIQUE) | 리뷰는 회차가 아니라 책 단위 |
| ReadingRecord(reading) → BookReport | 1 : 0..1 | ID (`readingRecordId`, UNIQUE) | 독후감은 회차당 하나 |
| ReadingRecord(reading) → Sentence | 1 : 0..* | ID | `bookId`도 함께 저장 (조회 편의) |
| Review → ReviewLike · ReviewReport | 1 : 0..* | 객체 (`@ManyToOne`, DB `ON DELETE CASCADE`) | (대상, userId) UNIQUE — 한 사람이 한 번 |
| BookReport → BookReportReport, Sentence → SentenceReport | 1 : 0..* | 객체 (같음) | |

- `reportCount`·`isBlinded`·`blindedAt`·`likeCount`는 `updatable = false`다. 엔티티 메서드로 바꾸지 않고 리포지토리의 원자적 UPDATE(`addReport`·`blind`·`unblind`)로만 바꾼다 ([state-diagrams.md](./state-diagrams.md#6-신고와-블라인드-리뷰독후감문장)).
- reading의 책·회차는 port `BookReader`·`ReadingRecordReader`가 값 객체 `BookView`·`ReadingRecordView`로 돌려준다 (아래 port 다이어그램).
- 신고 사유·하루 신고 제한 등 수치는 [review/rules.md](../domains/review/rules.md).

코드 위치: `com.chaekdami.review.domain`

## reward — 경험치·레벨·퀘스트·상점·부스터

### 엔티티

```mermaid
classDiagram
  direction LR
  class RewardAccount {
    <<Entity>>
    +Long userId
    +Integer currency
    +Integer experience
    +Integer level
    +Integer dday
    +Integer maxDday
    +addCurrency(int amount)
    +deductCurrency(int amount)
    +addExperience(int amount) int
    +syncStreak(int currentStreak, int longestStreak)
  }
  class RewardTransaction {
    <<Entity>>
    +Long userId
    +TransactionType type
    +Integer amount
    +TransactionReason reason
    +Long referenceId
  }
  class Quest {
    <<Entity>>
    +Long id
    +String code
    +QuestType type
    +String title
    +Integer targetValue
    +Integer rewardCurrency
    +Integer rewardExperience
    +changeDefinition(QuestType type, String title, int targetValue, int rewardCurrency, int rewardExperience) boolean
  }
  class UserQuest {
    <<Entity>>
    +Long id
    +Long userId
    +Integer progress
    +QuestStatus status
    +LocalDateTime completedAt
    +updateProgress(int val)
    +claimReward()
  }
  class ShopItem {
    <<Entity>>
    +Long id
    +String name
    +Integer price
    +ShopItemType type
    +Integer bundle
    +Boolean active
  }
  class UserItem {
    <<Entity>>
    +Long userId
    +Long shopItemId
    +Integer quantity
    +addQuantity(int count)
    +deductQuantity(int count)
  }
  class UserBuff {
    <<Entity>>
    +Long userId
    +Boolean buffActivated
    +LocalDateTime buffStartAt
    +Integer remainingSeconds
    +consume(List~UserBuff~ buffs, LocalDateTime sessionEndedAt, int durationSeconds) int$
  }
  class ReadingSessionReward {
    <<Entity>>
    +Long userId
    +Long readingSessionId
    +int readingExperience
    +boolean boosted
    +int photoBonusExperience
    +int shieldsUsed
    +boolean shieldRefunded
    +int promotionReward
    +int levelBefore
    +int levelAfter
    +List~CompletedQuest~ completedQuests
    +start(Long userId, Long readingSessionId, int levelBefore) ReadingSessionReward$
    +recordBase(...)
    +recordPhotoBonus(int experience, int promotionReward)
    +recordLevelAfter(int levelAfter)
    +isLeveledUp() boolean
  }
  class CompletedQuest {
    <<Embeddable>>
    +Long userQuestId
    +String title
    +int rewardCurrency
    +int rewardExperience
  }
  class ReadingSession {
    <<external>>
  }
  UserQuest "0..*" --> "1" Quest : quest 객체 참조
  UserItem "0..*" ..> "1" ShopItem : shopItemId ID 참조
  ReadingSessionReward "1" *-- "0..*" CompletedQuest : ElementCollection
  CompletedQuest ..> UserQuest : userQuestId ID 참조
  ReadingSessionReward "0..1" ..> "1" ReadingSession : readingSessionId ID 참조
  RewardTransaction ..> UserQuest : referenceId 퀘스트 보상
  RewardTransaction ..> ReadingSession : referenceId 독서·사진 보상
```

### enum

```mermaid
classDiagram
  direction LR
  class QuestStatus {
    <<enumeration>>
    IN_PROGRESS
    COMPLETED
    REWARDED
  }
  class QuestType {
    <<enumeration>>
    DAILY
    WEEKLY
  }
  class DailyQuest {
    <<enumeration>>
    FIRST_READING_SESSION
    READING_15_MINUTES
    READING_30_MINUTES
    +int DAILY_QUEST_COUNT$
    +ProgressUnit progressUnit
    +boolean alwaysIncluded
    +toEntity() Quest
    +applyTo(Quest quest) boolean
  }
  class WeeklyQuest {
    <<enumeration>>
    WEEKLY_SESSION_5
    WEEKLY_READING_100_MINUTES
    WEEKLY_READING_200_MINUTES
    +ProgressUnit progressUnit
    +toEntity() Quest
    +applyTo(Quest quest) boolean
  }
  class ProgressUnit {
    <<enumeration>>
    SESSION_COUNT
    READING_MINUTES
  }
  class ShopItemType {
    <<enumeration>>
    SHIELD
    EXPERIENCE_BOOSTER
  }
  class TransactionType {
    <<enumeration>>
    INCOME_CURRENCY
    EXPENSE_CURRENCY
    INCOME_EXPERIENCE
  }
  class TransactionReason {
    <<enumeration>>
    DAILY_QUEST
    SHOP_PURCHASE
    READING_COMPLETE
    LEVEL_UP
    PHOTO_CERTIFICATION
  }
  DailyQuest --> ProgressUnit
  WeeklyQuest --> ProgressUnit
  DailyQuest ..> QuestType : DAILY로 Quest 생성
  WeeklyQuest ..> QuestType : WEEKLY로 Quest 생성
```

- `DailyQuest`·`WeeklyQuest` enum이 퀘스트 정의의 원본이고, 서버 시작 때 시더(`DailyQuestSeeder`·`WeeklyQuestSeeder`)가 `toEntity`·`applyTo`로 `quests` 행을 맞춘다. `Quest.code`가 enum 이름이다.
- `ProgressUnit`은 `DailyQuest` 안에 정의된 enum이고 `WeeklyQuest`도 같이 쓴다.
- `TransactionReason.DAILY_QUEST`는 주간 퀘스트 보상에도 쓴다 (`QuestService.grantReward`).

### 정책·값 객체

```mermaid
classDiagram
  direction LR
  class ExperiencePolicy {
    <<Policy>>
    +int MAX_PAGES_PER_MINUTE$
    +Duration BOOSTER_DURATION$
    +int PHOTO_CERTIFICATION_EXPERIENCE$
    +readingExperience(int durationSeconds, int startPage, int endPage) int$
    +readingMinutes(int durationSeconds) int$
    +boostedExperience(int experience, long boostedSeconds, int durationSeconds) int$
  }
  class LevelPolicy {
    <<Policy>>
    +levelName(int level) String$
    +nextLevelName(int level) String$
    +nextLevelNameAt(int level) Integer$
    +requiredExperience(int level) int$
    +totalExperienceToReach(int level) int$
    +promotionReward(int reachedLevel) int$
  }
  class StreakCalculator {
    <<Policy>>
    +summarize(Map~LocalDate, Boolean~ days, LocalDate today) Summary$
    +streakEndingAt(Map~LocalDate, Boolean~ days, LocalDate day) int$
  }
  class Summary {
    <<ValueObject>>
    +int currentStreak
    +int longestStreak
  }
  class DailyQuestPicker {
    <<Policy>>
    +pick(List~Quest~ pool, int count, Random random) List~Quest~$
  }
  class RankingWeek {
    <<ValueObject>>
    +LocalDate startDate
    +LocalDate endDate
    +containing(ZonedDateTime moment) RankingWeek$
    +startAt(ZoneId serverZone) LocalDateTime
    +endAt(ZoneId serverZone) LocalDateTime
  }
  class RewardAccount {
    <<Entity>>
  }
  class UserBuff {
    <<Entity>>
  }
  class Quest {
    <<Entity>>
  }
  class DailyQuest {
    <<enumeration>>
  }
  StreakCalculator ..> Summary : 반환
  RewardAccount ..> LevelPolicy : addExperience에서 레벨업 계산
  UserBuff ..> ExperiencePolicy : BOOSTER_DURATION
  DailyQuestPicker ..> Quest : 후보에서 고름
  DailyQuestPicker ..> DailyQuest : alwaysIncluded로 항상 포함
```

| 클래스 | 역할 | 쓰는 곳 |
|---|---|---|
| `ExperiencePolicy` | 독서 시간·쪽수 → 경험치, 부스터 적용 비율 계산 | `RewardService.grantReadingExperience`, `QuestService` (분 단위 반올림) |
| `LevelPolicy` | 레벨별 필요 경험치, 구간 이름, 승급 보상 | `RewardAccount.addExperience`, `RewardService.getRewardStatus` |
| `StreakCalculator` | D-day 달력(날짜 → 읽음 여부)에서 현재·최고 연속 일수 | `StreakService` (dday도 port `StreakReader`로 결과를 받음) |
| `DailyQuestPicker` | 일일 퀘스트 후보에서 항상 포함 + 무작위로 하루치 선택 | `QuestService.getOrCreateDailyQuests` |
| `RankingWeek` | 한국 시간 월요일 시작 주. 랭킹·주간 퀘스트가 함께 씀 | `RankingService`, `QuestService` |

규칙 수치(경험치 계산식, 레벨 표, 승급 보상, 부스터 시간)는 [reward/rules.md](../domains/reward/rules.md)에 있다.

- `RewardAccount.addExperience`는 레벨이 오르면 승급 보상 재화를 계정에 바로 더하고 그 합을 돌려준다.
- 재화·경험치를 바꿀 때는 `RewardLedger`(application, 패키지 내부 클래스)가 계정 변경과 `RewardTransaction` 기록을 함께 한다. `(userId, type, reason, referenceId)` UNIQUE로 같은 세션·퀘스트에 두 번 지급하지 않는다.

코드 위치: `com.chaekdami.reward.domain`

## dday — 목표·달력

```mermaid
classDiagram
  direction LR
  class DdayGoal {
    <<Entity>>
    +Long id
    +Long userId
    +String title
    +LocalDate targetDate
    +Integer targetBooks
    +Integer completedBooks
    +create(Long userId, String title, LocalDate targetDate, int targetBooks, int completedBooks) DdayGoal$
    +change(String title, LocalDate targetDate, int targetBooks, int completedBooks)
  }
  class DdayRecord {
    <<Entity>>
    +Long id
    +Long userId
    +LocalDate recordDate
    +DdayRecordStatus status
    +create(Long userId, LocalDate recordDate, DdayRecordStatus status) DdayRecord$
    +changeStatus(DdayRecordStatus status)
  }
  class DdayRecordStatus {
    <<enumeration>>
    READ
    PROTECTED
    +code() String
  }
  class User {
    <<external>>
  }
  DdayRecord --> DdayRecordStatus
  DdayGoal "0..*" ..> "1" User : userId ID 참조
  DdayRecord "0..*" ..> "1" User : userId ID 참조
```

- `DdayRecord`는 (userId, recordDate) UNIQUE라 하루 한 건이다. 연속 독서의 유일한 기준이다.
- 달력은 앱이 쓰지 않고 서버만 쓴다. reward가 port `DdayCalendar`로 `READ`·`PROTECTED`를 기록한다 ([dday/rules.md](../domains/dday/rules.md)).
- 연속 일수 계산(`StreakCalculator`)과 방어권 차감(`StreakService`)은 reward에 있다. dday는 port `StreakReader`로 결과만 받는다.
- 목표 권수 범위 검사는 엔티티가 아니라 `DdayService`에 있다.

코드 위치: `com.chaekdami.dday.domain`

## user — 회원·토큰

```mermaid
classDiagram
  direction LR
  class User {
    <<Entity>>
    +Long id
    +String email
    +String passwordHash
    +String nickname
    +String nicknameLower
    +Role role
    +long tokenVersion
    +UserStatus status
    +LocalDateTime suspendedUntil
    +String suspensionReason
    +Long suspendedBy
    +changePassword(String passwordHash)
    +bumpTokenVersion()
    +changeNickname(String nickname)
    +changeRole(Role role)
    +suspend(String reason, LocalDateTime until, Long adminId, LocalDateTime now)
    +unsuspend()
    +isSuspendedAt(LocalDateTime now) boolean
    +effectiveStatus(LocalDateTime now) UserStatus
  }
  class RefreshToken {
    <<Entity>>
    +String tokenHash
    +LocalDateTime expiresAt
    +LocalDateTime revokedAt
    +Long replacedById
    +LocalDateTime graceUsedAt
    +revoke(LocalDateTime revokedAt)
    +replaceWith(Long newTokenId, LocalDateTime now)
    +canUseGrace(LocalDateTime now, Duration window) boolean
    +useGrace(Long newTokenId, LocalDateTime now)
    +isRevoked() boolean
    +isExpired(LocalDateTime now) boolean
  }
  class PasswordResetToken {
    <<Entity>>
    +String tokenHash
    +LocalDateTime expiresAt
    +LocalDateTime usedAt
    +use(LocalDateTime usedAt)
    +isUsed() boolean
    +isExpired(LocalDateTime now) boolean
  }
  class AuthAttempt {
    <<Entity>>
    +String attemptKey
    +int attemptCount
    +LocalDateTime windowStartedAt
    +LocalDateTime lockedUntil
    +isLocked(LocalDateTime now) boolean
    +increase(LocalDateTime now, int maxAttempts, Duration window, Duration lock)
    +clear(LocalDateTime now)
  }
  class Role {
    <<enumeration>>
    USER
    ADMIN
  }
  class UserStatus {
    <<enumeration>>
    ACTIVE
    SUSPENDED
  }
  RefreshToken "0..*" --> "1" User : user 객체 참조
  PasswordResetToken "0..*" --> "1" User : user 객체 참조
  RefreshToken ..> RefreshToken : replacedById ID 참조
  User --> Role
  User --> UserStatus
```

- `AuthAttempt`는 `User`와 연결하지 않는다. 이메일+IP 문자열(`attemptKey`)이 키다 ([user/data.md](../domains/user/data.md)).
- `User.status`는 NULL일 수 있고, 실제 상태는 `effectiveStatus(now)`로 계산한다 (정지 끝 시각이 지나면 ACTIVE).
- 토큰 수명·시도 제한 수치는 [user/rules.md](../domains/user/rules.md).

코드 위치: `com.chaekdami.user.domain`

## reminder — 알림 설정

```mermaid
classDiagram
  direction LR
  class ReminderSetting {
    <<Entity>>
    +boolean DEFAULT_ENABLED$
    +int DEFAULT_WEEKLY_GOAL_MINUTES$
    +Long id
    +Long userId
    +boolean enabled
    +boolean earlyLateMuted
    +int weeklyGoalMinutes
    +create(Long userId, boolean enabled, boolean earlyLateMuted, int weeklyGoalMinutes) ReminderSetting$
    +change(boolean enabled, boolean earlyLateMuted, int weeklyGoalMinutes)
  }
  class ReminderWeek {
    <<ValueObject>>
    +ZoneId ZONE$
    +LocalDate today
    +LocalDate weekStart
    +containing(ZonedDateTime moment) ReminderWeek$
    +weekStartAt(ZoneId serverZone) LocalDateTime
    +weekEndAt(ZoneId serverZone) LocalDateTime
    +koreanDateOf(LocalDateTime serverTime, ZoneId serverZone) LocalDate$
  }
  class User {
    <<external>>
  }
  ReminderSetting "0..1" ..> "1" User : userId ID 참조 UNIQUE
```

- 회원마다 최대 한 행. 행이 없으면 기본값으로 본다.
- 독서 여부·주간 독서량·연속 일수는 저장하지 않고 port로 다른 도메인에서 읽어 계산한다 ([reminder/rules.md](../domains/reminder/rules.md)).
- `ReminderWeek`는 reward의 `RankingWeek`와 같은 "한국 시간 월요일 시작" 주를 따로 정의한 것이다.

코드 위치: `com.chaekdami.reminder.domain`

## 도메인 간 port·이벤트

다른 도메인이 필요한 쪽이 `application/port`에 인터페이스를 정의하고, 데이터를 가진 쪽 근처의 `infrastructure`가 구현한다. 회원 탈퇴는 이벤트로 알린다.

```mermaid
classDiagram
  direction LR
  class SessionSentenceRecorder {
    <<interface>>
    +record(Long userId, Long readingRecordId, String sentence, Integer pageNumber)
  }
  class BookActivityCleaner {
    <<interface>>
    +deleteAllOfBook(Long bookId)
  }
  class BookReader {
    <<interface>>
    +find(Long bookId) Optional~BookView~
    +findAll(Collection~Long~ bookIds) Map~Long, BookView~
  }
  class ReadingRecordReader {
    <<interface>>
    +find(Long readingRecordId) Optional~ReadingRecordView~
    +hasCompletedRound(Long bookId) boolean
    +hasCompletedRoundByIsbn(Long userId, String isbn) boolean
  }
  class UserNicknameReader_review {
    <<interface>>
    +findNicknames(Collection~Long~ userIds) Map~Long, String~
  }
  class UserSuspensionReader {
    <<interface>>
    +isSuspended(Long userId) boolean
  }
  class UserLock {
    <<interface>>
    +lock(Long userId)
  }
  class ReadingSessionReader {
    <<interface>>
    +findOwnSession(Long userId, Long readingSessionId) Optional~Session~
  }
  class WeeklyReadingTimeReader {
    <<interface>>
    +findTop(...) List~UserSeconds~
    +sumOf(Long userId, LocalDateTime start, LocalDateTime end) long
  }
  class PhotoCertificationChecker {
    <<interface>>
    +isPhotoCertified(Long userId, Long readingSessionId) boolean
  }
  class DdayCalendar {
    <<interface>>
    +days(Long userId) List~Day~
    +isProtected(Long userId, LocalDate date) boolean
    +markProtected(Long userId, LocalDate date)
    +markRead(Long userId, LocalDate date)
  }
  class UserNicknameReader_reward {
    <<interface>>
    +findNicknames(Collection~Long~ userIds) Map~Long, String~
  }
  class RankingTargetChecker {
    <<interface>>
    +isTarget(Long userId, LocalDateTime now) boolean
  }
  class StreakReader {
    <<interface>>
    +settleBefore(Long userId, LocalDate date)
    +summarize(Long userId, LocalDate today) Summary
  }
  class ReadingRewardSettler {
    <<interface>>
    +settle(Long userId)
  }
  class ReminderReadingReader {
    <<interface>>
    +findEndedBetween(Long userId, LocalDateTime start, LocalDateTime end) List~EndedSession~
  }
  class ReminderStreakReader {
    <<interface>>
    +settleAndRead(Long userId, LocalDate today) Streak
  }
  class ReminderUserReader {
    <<interface>>
    +nicknameOf(Long userId) String
  }
  class UserWithdrawnEvent {
    <<record>>
    +Long userId
  }

  SessionSentenceRecorder <|.. SentenceServiceSessionSentenceRecorder
  BookActivityCleaner <|.. ReviewBookActivityCleaner
  BookReader <|.. JdbcBookReader
  ReadingRecordReader <|.. JdbcReadingRecordReader
  UserNicknameReader_review <|.. UserRepositoryNicknameReader
  UserSuspensionReader <|.. UserRepositorySuspensionReader
  UserLock <|.. UserRepositoryLock
  ReadingSessionReader <|.. ReadingSessionRepositoryReader
  WeeklyReadingTimeReader <|.. ReadingSessionTimeReader
  PhotoCertificationChecker <|.. CertificationPhotoChecker
  DdayCalendar <|.. RewardDdayCalendar
  UserNicknameReader_reward <|.. RewardUserNicknameReader
  RankingTargetChecker <|.. RewardRankingTargetChecker
  StreakReader <|.. DdayStreakReader
  ReadingRewardSettler <|.. DdayReadingRewardSettler
  ReminderReadingReader <|.. ReadingSessionReminderReader
  ReminderStreakReader <|.. StreakServiceReminderReader
  ReminderUserReader <|.. UserRepositoryReminderReader

  UserService ..> UserWithdrawnEvent : 발행
  UserWithdrawnEvent <.. ReadingCleanupListener : 받음
  UserWithdrawnEvent <.. ReviewCleanupListener : 받음
  UserWithdrawnEvent <.. RewardCleanupListener : 받음
  UserWithdrawnEvent <.. DdayCleanupListener : 받음
  UserWithdrawnEvent <.. ReminderCleanupListener : 받음
```

`UserNicknameReader_review`·`UserNicknameReader_reward`는 코드에서 이름이 둘 다 `UserNicknameReader`다 (패키지가 다름). Mermaid에서 같은 이름을 두 번 쓸 수 없어 뒤에 도메인을 붙였다.

| port (정의한 도메인) | 구현 (위치) | 실제로 부르는 대상 | 비고 |
|---|---|---|---|
| `SessionSentenceRecorder` (reading) | `SentenceServiceSessionSentenceRecorder` (review/infrastructure) | review `SentenceService` | 세션 저장과 같은 트랜잭션 |
| `BookActivityCleaner` (reading) | `ReviewBookActivityCleaner` (review/infrastructure) | review 리포지토리 | 책 삭제와 같은 트랜잭션 |
| `BookReader` (review) | `JdbcBookReader` (review/infrastructure) | `books` 테이블 (JDBC) | 값 객체 `BookView` |
| `ReadingRecordReader` (review) | `JdbcReadingRecordReader` (review/infrastructure) | `reading_records` 테이블 (JDBC) | 값 객체 `ReadingRecordView` (status는 문자열) |
| `UserNicknameReader` · `UserSuspensionReader` · `UserLock` (review) | `UserRepository*` (review/infrastructure) | user `UserRepository` | `UserLock`은 하루 신고 제한용 회원 행 잠금 |
| `ReadingSessionReader` (reward) | `ReadingSessionRepositoryReader` (reward/infrastructure) | reading `ReadingSessionRepository` | 값 객체 `Session` |
| `WeeklyReadingTimeReader` (reward) | `ReadingSessionTimeReader` (reward/infrastructure) | reward `ReadingSessionTimeQueryRepository` (reading_sessions 집계) | 랭킹 |
| `PhotoCertificationChecker` (reward) | `CertificationPhotoChecker` (reward/infrastructure) | reading `CertificationService.isPhotoCertified` | 보상 트랜잭션 밖에서 호출 |
| `DdayCalendar` (reward) | `RewardDdayCalendar` (reward/infrastructure) | dday `DdayCalendarService` | 같은 트랜잭션 |
| `UserNicknameReader` · `RankingTargetChecker` (reward) | `RewardUserNicknameReader` · `RewardRankingTargetChecker` (reward/infrastructure) | user `UserRepository` | 랭킹 닉네임, 정지·관리자 제외 |
| `StreakReader` (dday) | `DdayStreakReader` (dday/infrastructure) | reward `StreakService` | 같은 트랜잭션 |
| `ReadingRewardSettler` (dday) | `DdayReadingRewardSettler` (dday/infrastructure) | reward `ReadingRewardSettlementService` | `GET /api/dday` 전에 받지 못한 보상 정산 |
| `ReminderReadingReader` (reminder) | `ReadingSessionReminderReader` (reminder/infrastructure) | reminder `ReminderSessionQueryRepository` (reading_sessions 조회) | 읽기만 |
| `ReminderStreakReader` (reminder) | `StreakServiceReminderReader` (reminder/infrastructure) | reward `StreakService`, `UserItemRepository` | 방어권 정산 포함 |
| `ReminderUserReader` (reminder) | `UserRepositoryReminderReader` (reminder/infrastructure) | user `UserRepository` | |

| 이벤트 | 발행 | 받는 곳 |
|---|---|---|
| `UserWithdrawnEvent` (user) | `UserService.withdraw` | reading·review·reward·dday·reminder의 `*CleanupListener` (`@EventListener`, 같은 트랜잭션) |
| `ReviewCreatedEvent` · `BookReportCreatedEvent` · `BookReportUpdatedEvent` · `BookReportDeletedEvent` · `SentenceCreatedEvent` (review) | `ReviewService` · `BookReportService` · `SentenceService` | 없음 (발행만) |

### port를 거치지 않는 직접 참조

코드에 아직 남아 있는 도메인 간 직접 import다. infrastructure의 port 구현이 상대 도메인 클래스를 쓰는 것은 원칙대로라 빼고, application·presentation 계층의 것만 적는다.

| 쓰는 쪽 | 가져오는 클래스 | 용도 |
|---|---|---|
| reading `TodayReadingService` | review `SentenceRepository` | 오늘 문장 수 |
| reward `ReadingSessionRewardService` · `ReadingRewardSettlementService` | reading `ReadingSession.MIN_SECONDS` | 3분 미만 세션 보상 거절·정산 제외 |
| user `GlobalExceptionHandler` | reward `RewardException` · `RewardErrorCode` | 보상 오류 응답 |
| 여러 도메인 presentation·application | user `CurrentUser`, `InvalidRequestException` 등 | 로그인 회원 id, 공통 예외 (사실상 공통 모듈로 쓰임) |
