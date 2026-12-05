> 기준: main@82df578 + 스펙 004 + 스펙 005 + 스펙 013 + 스펙 023 · 최종 확인: 2026-12-04 · 담당: BE2

# reward — 보상

독서 활동을 **경험치·레벨·재화**로 바꾸고, 퀘스트·상점·부스터로 꾸준한 독서를 유도하는 도메인.

## 핵심 개념

| 개념 | 설명 | 자세히 |
|---|---|---|
| 보상 계정 | 사용자별 재화·누적 경험치·레벨·연속일. 보상 API를 처음 부를 때 자동 생성 | [data.md](./data.md#reward_accounts) |
| 독서 완료 보상 | 세션 1건마다 1번: 독서 경험치 + 퀘스트 진행·지급 + D-day 기록 + 레벨업 | [rules.md](./rules.md#1-독서-완료-보상) |
| 경험치·레벨 | 독서 시간·쪽수로 경험치, 구간마다 필요 경험치가 차면 레벨업, 승급 보상 재화 지급 | [rules.md](./rules.md#2-경험치) |
| 일일 퀘스트 | 날마다 사용자별로 출제. 달성하면 자동 지급(수령 API 없음) | [rules.md](./rules.md#4-일일-퀘스트) |
| 주간 퀘스트 | 매주(한국 시간 월요일 시작) 3개 전부 출제. 달성하면 자동 지급 | [rules.md](./rules.md#주간-퀘스트) |
| 상점 | 방어권·경험치 부스터를 재화로 구매 | [rules.md](./rules.md#5-상점) |
| 부스터 | 책 읽는 30분 동안 독서 경험치 2배. 읽지 않으면 시간이 멈추고, 적용된 시간 비율만큼 추가 | [rules.md](./rules.md#3-경험치-부스터) |
| 방어권 | 놓친 날을 자동으로 막아 연속 기록 유지 | [dday/rules.md](../dday/rules.md) |
| 변동 이력 | 재화·경험치가 바뀔 때마다 기록. 중복 지급 방지에도 사용 | [data.md](./data.md#reward_transactions) |
| 주간 랭킹 | 이번 주(한국 시간 월~일) 경험치 랭킹과 독서 시간 랭킹. 각각 상위 30명과 내 순위. 정지 중인 회원과 관리자는 빠짐 | [rules.md](./rules.md#8-주간-랭킹) |

## 코드 위치

```
backend/src/main/java/com/chaekdami/reward/
├── presentation/    RewardController, ReadingSessionRewardController, BoosterController, RankingController,
│                    QuestController, ShopController, dto/
├── application/     ReadingSessionRewardService(독서 완료 보상), RewardService, QuestService,
│                    ShopService, BoosterService, StreakService, RankingService(주간 랭킹), RewardLedger(잠금·지급·이력),
│                    port/(ReadingSessionReader, PhotoCertificationChecker, UserNicknameReader,
│                          WeeklyReadingTimeReader, RankingTargetChecker, DdayCalendar)
├── domain/          ExperiencePolicy, LevelPolicy, DailyQuest, DailyQuestPicker, WeeklyQuest, StreakCalculator, RankingWeek,
│                    RewardErrorCode, 엔티티
└── infrastructure/  Repository, DailyQuestSeeder, WeeklyQuestSeeder, ShopItemSeeder,
                     ReadingSessionRepositoryReader, CertificationPhotoChecker, RewardUserNicknameReader,
                     ReadingSessionTimeReader(+ReadingSessionTimeQueryRepository), RewardRankingTargetChecker, RankingTargets, RewardDdayCalendar,
                     RewardCleanupListener
```

프론트: `frontend/src/features/fe2/api/rewardApi.ts`, 화면 `RewardScreen` · `QuestScreen` · `ShopScreen` · `ReadingCompleteScreen` (FE2)

## 다른 도메인과의 연결

| 방향 | 무엇 | 방식 |
|---|---|---|
| reward → reading | 세션의 독서 시간·쪽수·종료 시각 조회 | port `ReadingSessionReader` |
| reward → reading | 사진 인증 여부 | port `PhotoCertificationChecker` → `CertificationPhotoChecker`가 `CertificationService.isPhotoCertified` 호출 |
| reward → dday | 읽은 날·방어한 날 기록, 달력 읽기 | port `DdayCalendar` → `RewardDdayCalendar` (`DdayCalendarService`) |
| dday → reward | 방어권 정산, 연속일 계산 | dday의 port `StreakReader` → `StreakService` |
| reward → reading | 주간 독서 시간 랭킹 집계 | port `WeeklyReadingTimeReader` → `ReadingSessionTimeReader` (`ReadingSession` 읽기만) |
| reward → user | 랭킹에 보여줄 닉네임 조회 | port `UserNicknameReader` → `RewardUserNicknameReader` (`UserRepository` 읽기만) |
| reward → user | 랭킹 대상인지(정지·관리자) 확인 | port `RankingTargetChecker` → `RewardRankingTargetChecker`, 집계 쿼리의 `RankingTargets` (`User` 읽기만) |
| user → reward | 회원 탈퇴 시 보상 데이터 삭제 | 이벤트 `UserWithdrawnEvent` → `RewardCleanupListener` |
| 앱 | 세션 저장 후 독서 완료 화면에서 보상 API 호출. 받지 못한 보상은 `GET /api/rewards`·`GET /api/dday` 때 서버가 정산 (스펙 023) | [architecture.md](../../architecture.md#41-독서--보상) |
| dday → reward | D-day 조회 전 받지 못한 독서 보상 정산 | dday의 port `ReadingRewardSettler` → `ReadingRewardSettlementService` |

## 현재 상태

- ✅ 보상 상태, 독서 완료 보상, 받지 못한 보상의 조회 때 정산([specs/023](../../specs/023-reward-settlement/)), 일일·주간 퀘스트([specs/013](../../specs/013-weekly-quest/)), 상점, 부스터, 방어권 자동 정산, 주간 랭킹 ([specs/005](../../specs/005-weekly-ranking/))
- ✅ 홈 보유 아이템 표시와 부스터 사용, 부스터 남은 시간 표시 (앱. 위젯은 책을 읽는 동안에만 줄어든다, 스펙 009)
- ⚠️ [ISSUE-DATA-3](../../known-issues.md#issue-data-3) 책 삭제 시 보상 내역이 지워진 세션을 가리킨 채 남음
- ⚠️ [ISSUE-BUG-6](../../known-issues.md#issue-bug-6) 부스터 미적용 문제는 [specs/009](../../specs/009-booster-reading-time/)로 서버·앱 수정, 최신 빌드 재테스트 남음
- ⏳ [TODO-6](../../known-issues.md#todo-6) 레벨 해금 — 미구현
- 랭킹 화면(앱)은 FE1 `/fe1/ranking` ([specs/008](../../specs/008-ranking-screen/))
- ⏳ [TODO-28](../../known-issues.md#todo-28) 랜덤박스 · [TODO-29](../../known-issues.md#todo-29) 칭호
- 결정 배경: [decisions/0003](../../decisions/0003-reward-on-complete-screen.md), [decisions/0004](../../decisions/0004-dday-records.md)
