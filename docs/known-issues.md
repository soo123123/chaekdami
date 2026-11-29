> 기준: main (이 문서는 main에서만 고친다) · 최종 확인: 2026-11-29 · 담당: BE1

# 문제 · 할 일 · 질문

이 프로젝트의 **문제점, 남은 일, 결정할 것을 모으는 유일한 목록**이다. 각 도메인 문서에는 해당 위치에 ID 한 줄만 적고 이 문서로 링크한다.

## 분류 기준

> **"지금 이 기능을 쓰면 잘못된 결과가 나오거나 위험한가?"**
> 그렇다 → ⚠️ **문제** · 아직 없어서 못 쓸 뿐이다 → ⏳ **할 일** · 무엇이 맞는지 사람이 정해야 한다 → ❓ **질문**

| 구분 | ID | 분류 |
|---|---|---|
| ⚠️ 문제 | `ISSUE-<분류>-N` | `SEC` 보안 · `BUG` 잘못 동작 · `DATA` 지워져야 할 데이터가 남음 · `LIMIT` 알고 있는 한계 |
| ⏳ 할 일 | `TODO-N` | 기능(없는 기능) · 개선(동작은 맞고 구조·품질 정리) |
| ❓ 질문 | `ASK-N` | 기획·정책 결정 |

- 분류는 발견한 사람(또는 AI)이 기준에 따라 먼저 정한다. 기준으로 판단이 안 되면 ❓ 질문으로 올린다. 팀원이 분류나 심각도를 바꾸면 그 판단이 우선이다.
- **심각도**: 높음(데이터 오류·보안) · 중간(기능이 기대와 다름) · 낮음(불편·한계). AI는 "높음"을 기록하면 바로 사람에게 알린다.
- **담당**: 주 담당 파트(BE1·BE2·BE3·FE1·FE2·공통)를 먼저 쓰고, 함께 할 파트는 `(+FE1)`처럼 괄호로 붙인다. 파트 범위는 [architecture](./architecture.md)의 도메인 담당·파트 나눔을 따르고, 팀원이 바꾸면 그 판단이 우선이다.
- **비고** (문제·할 일 표의 마지막 칸): 실기기 검토·피드백 제공자처럼 담당은 아니지만 알아둘 것을 적는다. 예: `실기기 검토·피드백: FE1`. 적을 것이 없으면 칸을 생략해도 된다.
- **기획 단계**: 할 일 앞에 `(확정)`(구현하기로 정함) 또는 `(아이디어)`(기획 단계, 우선순위 낮음)를 붙일 수 있다. 순서와 관계없이 병렬로 착수할 수 있다.
- **상태** (문제·할 일 표의 `상태` 칸): 열림 → 진행 중(스펙 번호) → 해결. 할 일 표의 `지금 구현` 칸은 진행 단계가 아니라 지금 코드가 어떤지를 적는다. 해결은 고친 코드가 main에 병합된 뒤에 처리한다. 해결되면 4장으로 옮기고 도메인 문서의 표시 줄을 지운다.
- ID는 한 번 붙이면 바꾸거나 재사용하지 않는다.
- 찾기: 문제 `grep -rn "ISSUE-" docs/` · 할 일 `grep -rn "TODO-" docs/` · 질문 `grep -rn "ASK-" docs/`
- **고치는 법**: 이 문서는 main에서만 고치고 바로 main에 올린다. 브랜치의 사본은 오래됐을 수 있다. `python3 scripts/harness/known-issues.py show`(읽기) · `open` → 수정 → `push -m "docs: 요약"` ([conventions/git](./conventions/git.md))

---

## 🚧 진행 중 작업 — 건드리는 곳

지금 누가 어떤 파일을 고치고 있는지 미리 알려 충돌을 막는 표다.

- 스펙 **design이 승인되면** 그 스펙의 design ③ "수정할 파일"을 "건드리는 곳"에 적고 바로 push한다 (`known-issues.py paths --design <design.md>`가 칸 내용을 만들어 준다).
- 새 스펙의 design을 쓸 때와 구현을 시작하기 전에 `known-issues.py overlap --design <design.md>`로 겹치는 작업을 확인한다. 겹치면 두 담당자가 순서나 나눌 범위를 정한다.
- 구현 중 design이 바뀌면(S10) 이 칸도 고친다. PR이 main에 병합되면 행을 지운다.
- 스펙 없는 큰 작업(여러 파일 리팩터링 등)도 스펙 칸에 `-`를 쓰고 적을 수 있다.

| 스펙 | 대상 | 담당 | 브랜치 | 건드리는 곳 | 갱신 |
|---|---|---|---|---|---|
| 009 | ISSUE-BUG-6 | BE2 (+FE2, FE1) | feature/009-booster-reading-time | `backend/.../reward/domain/UserBuff.java`, `backend/.../reward/infrastructure/UserBuffRepository.java`, `backend/.../reward/application/BoosterService.java`, `backend/.../reward/application/BoosterUseResult.java`, `backend/.../reward/application/RewardService.java`, `backend/.../reward/application/RewardStatusResult.java`, `backend/src/test/.../reward/domain/UserBuffTest.java`, `backend/src/test/.../reward/application/BoosterServiceTest.java`, `backend/src/test/.../reward/application/RewardServiceBoosterTest.java`, `frontend/src/features/fe2/api/rewardApi.ts`, `frontend/src/features/fe2/components/BoosterFloatingWidget.tsx`, `frontend/src/features/fe2/screens/ShopScreen.tsx`, `frontend/src/features/fe2/screens/RewardScreen.tsx`, `frontend/src/features/fe1/hooks/reading/useReadingTimer.ts`, `backend/src/test/.../reward/application/RewardServiceTest.java` | 2026-11-26 |
| 015 | ISSUE-BUG-33 | BE2 (+FE2) | 서버: feature/015-booster-use-once · 앱: main 병합 (PR 55) | `backend/.../reward/presentation/dto/BoosterUseRequest.java`, `backend/.../reward/presentation/BoosterController.java`, `backend/.../reward/application/BoosterService.java`, `backend/.../reward/domain/RewardErrorCode.java`, `backend/src/test/.../reward/application/BoosterServiceTest.java`, `backend/src/test/.../reward/application/BoosterUseConcurrencyTest.java`, `backend/src/test/.../reward/presentation/BoosterControllerTest.java` | 2026-11-25 |
| 017 | ISSUE-BUG-24 | BE1 (+FE1) | feature/017-certification-duplicate-linked | `backend/src/main/java/com/chaekdami/reading/infrastructure/CertificationRepository.java`, `backend/src/main/java/com/chaekdami/reading/application/CertificationService.java`, `backend/src/test/java/com/chaekdami/reading/infrastructure/CertificationRepositoryTest.java`, `backend/src/test/java/com/chaekdami/reading/application/CertificationServiceTest.java` | 2026-11-26 |
| 014 | TODO-8, TODO-42 | BE3 (+FE1, FE2) | feature/014-reading-reminder | `backend/src/main/java/com/chaekdami/reminder/domain/ReminderSetting.java`, `backend/src/main/java/com/chaekdami/reminder/domain/ReminderWeek.java`, `backend/src/main/java/com/chaekdami/reminder/infrastructure/ReminderSettingRepository.java`, `backend/src/main/java/com/chaekdami/reminder/application/port/ReminderReadingReader.java`, `backend/src/main/java/com/chaekdami/reminder/application/port/ReminderStreakReader.java`, `backend/src/main/java/com/chaekdami/reminder/application/port/ReminderUserReader.java`, `backend/src/main/java/com/chaekdami/reminder/infrastructure/ReadingSessionReminderReader.java`, `backend/src/main/java/com/chaekdami/reminder/infrastructure/StreakServiceReminderReader.java`, `backend/src/main/java/com/chaekdami/reminder/infrastructure/UserRepositoryReminderReader.java`, `backend/src/main/java/com/chaekdami/reminder/infrastructure/ReminderCleanupListener.java`, `backend/src/main/java/com/chaekdami/reminder/application/ReminderStatusService.java`, `backend/src/main/java/com/chaekdami/reminder/application/ReminderSettingService.java`, `backend/src/main/java/com/chaekdami/reminder/application/result/ReminderStatusResult.java`, `backend/src/main/java/com/chaekdami/reminder/application/result/ReminderSettingResult.java`, `backend/src/main/java/com/chaekdami/reminder/presentation/ReminderController.java`, `backend/src/main/java/com/chaekdami/reminder/presentation/dto/ReminderSettingRequest.java`, `backend/src/test/java/com/chaekdami/reminder/`, `backend/http/reminder.http`, `frontend/package.json`, `frontend/package-lock.json`, `frontend/app.json`, `frontend/src/features/reminder/`, `frontend/src/app/_layout.tsx`, `frontend/src/utils/tokenStorage.ts`, `frontend/src/features/fe2/screens/LoginScreen.tsx`, `frontend/src/features/fe2/screens/SignupScreen.tsx`, `frontend/src/features/fe1/hooks/reading/useReadingEnd.ts`, `frontend/src/features/fe1/screens/ReadingStartScreen.tsx`, `frontend/src/features/fe2/hooks/useReadingComplete.ts`, `frontend/src/features/fe2/screens/MyPageScreen.tsx`, `frontend/src/features/fe2/screens/NotificationSettingsScreen.tsx`, `frontend/src/app/fe2/user/notification-settings.tsx`, `frontend/src/constants/routes.ts`, `backend/src/main/java/com/chaekdami/reminder/application/ReminderClock.java`, `backend/src/main/java/com/chaekdami/reminder/infrastructure/ReminderSessionQueryRepository.java`, `docs/domains/reminder/` | 2026-11-28 |

---

## 1. ⚠️ 문제

| ID | 담당 | 심각도 | 상태 | 지금 구현 | 문제 | 위치 | 문서 | 스펙 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| <a id="issue-sec-3"></a>ISSUE-SEC-3 | BE1 (+BE2) | 높음 | 열림 | 책 쪽수에 상한이 없고 세션끼리의 시간·구간 겹침을 확인하지 않는다 | 비정상적인 경험치 획득과 서버 부하가 가능하다. 주간 랭킹에도 영향 (자세한 내용은 담당자에게 따로 전달) | `BookService`, `ReadingSession`, `RewardAccount.addExperience` | — | — | 랭킹 공개 전에 먼저 고칠지 BE1·BE2·기획이 정해야 함 (ASK-15에서 합침). 서버 랭킹 API(PR 35)는 2026-11-26 main에 병합됨, 앱 화면(TODO-30)은 병합 전 |
| <a id="issue-bug-3"></a>ISSUE-BUG-3 | BE1 (+FE1) | 낮음 | 열림 | 독서 종료 저장(`POST /api/reading-sessions`)은 한 트랜잭션이지만, 같은 요청을 한 번만 처리하는 장치가 없다 | 서버는 저장했는데 응답만 끊겨(네트워크·시간 초과) 앱이 "다시 시도하기"를 누르면 같은 독서가 세션 2건이 된다 | `ReadingSessionService.create`, 앱 `useReadingEnd` | [reading/api](./domains/reading/api.md#post-apireading-sessions) | 003 범위 밖. FE1(2026-11-28, PR 64 병합): `saveReadingRecord`의 "세션이 2건이 되지 않는다" 주석을 고침(응답만 끊긴 경우는 2건이 됨, 요청 번호는 서버 장치가 생긴 뒤) |
| <a id="issue-bug-6"></a>ISSUE-BUG-6 | BE2 (+FE1) | 중간 | 진행 중 (스펙 009) | 서버는 독서 구간 `[종료-독서시간, 종료)` 중 부스터와 겹친 시간 비율만큼만 2배로 계산한다 (`0979aa9`, 미팅에서 정한 수정 방향과 같음) | 테스트 환경에서 독서 시간이 부스터 시간(30분)보다 길면 부스터가 적용되지 않았다. 의심 원인: ① 테스트 빌드가 `0979aa9` 이전 ② 일시정지가 있으면 계산한 구간이 실제 독서 시각과 어긋남 ③ 완료 화면 표시 문제 | `RewardService.grantReadingExperience`, 앱 `useReadingTimer` | [reward/rules](./domains/reward/rules.md#3-경험치-부스터) | 009 (부스터는 책 읽는 동안에만 시간이 흐르도록 규칙 변경) | 서버 PR 59 (2026-11-26, main 반영). 응답 필드가 바뀌어 앱 수정과 같은 때 병합. FE2 응답 필드 확인·앱 수정, 실제 DB 확인, 재테스트 남음 |
| <a id="issue-bug-16"></a>ISSUE-BUG-16 | FE2 (+BE2) | 중간 | 진행 중 | 앱은 고정 레벨표·혜택·레벨 이름을 지우고 서버의 레벨·경험치만 보여준다 (PR 52, 2026-11-26). 서버에 레벨표·해금이 없다 | 레벨을 올리면 무엇을 받는지 앱에서 알 수 없다 (해금은 TODO-6, 승급 보상 값은 TODO-49) | 앱 `RewardScreen`, `LevelPolicy` | — | — | 잘못된 표시는 PR 52로 없앰. 실제 레벨표·해금이 생기면 화면을 다시 만들어야 해결 |
| <a id="issue-bug-17"></a>ISSUE-BUG-17 | FE2 (+BE1) | 중간 | 진행 중 | 서버는 오늘·이번 주·이번 달만 준다. 앱은 날짜 이동을 지우고 이번 기간만 보여준다 (PR 52, 2026-11-26) | 지난주·지난달 기록을 볼 수 없다 | 앱 `ReadingStatsScreen`, `ReadingStatsService` | — | — | 잘못된 빈 화면은 PR 52로 없앰. 서버가 지난 기간을 주고 앱에 이동을 다시 넣어야 해결 |
| <a id="issue-bug-20"></a>ISSUE-BUG-20 | FE1 (+BE1) | 중간 | 진행 중 | 책 등록이 등록과 설정 저장 2번의 요청이다 | 두 번째가 실패하면 책은 남는데 실패로 보여, 다시 하면 중복되거나 409가 난다 | 앱 `readingApi.ts` `registerBook` | — | — | 앱 쪽은 PR 64로 main 병합(2026-11-29): 앱만 수정. 설정 저장이 실패하면 "책은 담았어요" 안내 후 책 상세로 이동, 409면 서재의 같은 책 바로가기. 한 요청으로 등록하는 API는 BE1 제안으로 남김. 엣지 케이스 추가(2026-11-28): 설정 저장을 한 번 더 보내고, 그래도 실패하면 저장하지 못한 값(현재 쪽·목표·공개, 지금은 비공개)을 알림. 검색 결과에 "내 서재에 있는 책" 표시. 서버에서 한 요청으로 받는 방안(②)은 BE1과 협의로 남음 |
| <a id="issue-bug-24"></a>ISSUE-BUG-24 | BE1 (+FE1) | 중간 | 진행 중 (스펙 017) | 사진 중복 확인이 세션에 쓰지 않은 인증까지 비교한다. `FAILED`·`UNVERIFIED` 인증도 비교한다 | 통과한 사진을 지웠다 다시 붙이면 재사용으로 거절될 수 있다. 재사용으로 거절된 페이지는 다시 찍어도 계속 거절된다 | `CertificationService`, `CertificationVerifier` | — | — |
| <a id="issue-bug-27"></a>ISSUE-BUG-27 | BE1 | 낮음 | 열림 | 일간 통계는 0~4시를 마지막 칸(21시)에 더하고, 월간은 세션마다 분을 버린다 | 새벽 기록이 21시에 보이고 월간 합이 작게 나온다 | `ReadingStatsService` | — | — |
| <a id="issue-bug-28"></a>ISSUE-BUG-28 | BE1·BE3 | 낮음 | 진행 중 | 책 저장의 모든 무결성 오류를 "이미 서재에 있는 책입니다" 409로 바꾼다 | 너무 긴 입력도 중복으로 안내될 수 있다 (리뷰 ISBN 길이도 확인 필요) | `BookService` | — | — | BE3 리뷰 쪽 완료 (PR #29). BE1 `BookService`는 시작 전 |
| <a id="issue-bug-33"></a>ISSUE-BUG-33 | BE2 (+FE2) | 중간 | 진행 중 (스펙 015) | 부스터 사용(`POST /api/rewards/boosters/use`)에 같은 요청을 한 번만 처리하는 장치가 없다. 앱은 실패하면 보유 수량을 다시 조회한다 (PR 46) | 서버는 처리했는데 응답만 끊기면 실패로 보여, 다시 누르면 부스터가 하나 더 쓰일 수 있다 (코드로 확인, 재현하지 않음). 비슷한 문제: ISSUE-BUG-3 | `BoosterService`, 앱 `HomeScreen` | — | 설계 FE2 승인. 앱은 main에 병합됨 (PR 55, 2026-11-28): `ownedBoosters` 전송과 실패 뒤 안내. 서버는 스펙 009 병합 뒤 구현. 서버까지 병합돼야 해결 |
| <a id="issue-data-3"></a>ISSUE-DATA-3 | BE1 (+BE2) | 낮음 | 열림 | 책 삭제 시 보상 데이터는 그대로 둔다 | `reading_session_rewards`·`reward_transactions`가 지워진 세션 번호를 가리킨 채 남는다 (받은 경험치·재화는 유지) | `BookService.deleteBook` | [reward/data](./domains/reward/data.md#삭제) | ASK-4 |
| <a id="issue-data-4"></a>ISSUE-DATA-4 | 프론트 공통 | 중간 | 열림 | 로그아웃 때 토큰만 지운다. 서재 테마 저장에 사용자 구분이 없다 | 같은 기기의 다음 사용자에게 이전 테마 등이 남을 수 있다 (최근 검색어, 뒤로 가기 화면은 확인 필요) | 앱 `MyPageScreen`, `readingApi.ts` | — | 서재 테마는 PR 64(2026-11-29 병합)로 계정별 저장으로 바꿈(FE1). 로그아웃 처리는 그대로 |
| <a id="issue-limit-1"></a>ISSUE-LIMIT-1 | BE1 | 중간 | 열림 | 서버는 독서 시간이 3분~2시간인지만 검증한다 | 앱 종료 화면은 측정 시간 이내로 막지만, 측정값이 없을 때나 API를 직접 부를 때는 실제보다 긴 시간이 저장될 수 있다 (쪽수·겹치는 세션은 ISSUE-SEC-3) | `ReadingSession.of` | [reading/rules](./domains/reading/rules.md#3-독서-세션) | — |
| <a id="issue-limit-3"></a>ISSUE-LIMIT-3 | BE1 | 낮음 | 열림 | 세션 목록 응답의 `status`·`currentPage`·`progressRate`는 회차에서 읽는다 | 저장 당시 값이 아니라 회차의 현재 값이 나온다 | `ReadingSessionResponse` | [reading/api](./domains/reading/api.md#get-apireading-recordsidsessions) | — |
| <a id="issue-limit-4"></a>ISSUE-LIMIT-4 | FE2 (+FE1, BE2) | 높음 | 열림 | 독서 보상 요청은 독서 완료 화면에서만 보낸다 (스펙 001의 알려진 제한) | 실패한 채 나가거나 앱이 꺼지면 보상과 D-day 읽은 날을 놓친다. 서버 정산 기능 필요 | 앱 `useReadingComplete`, 서버 보상 | — | — |
| <a id="issue-limit-8"></a>ISSUE-LIMIT-8 | BE2 (+FE2) | 중간 | 열림 | D-day 목표 저장은 목록 전체를 바꾸고, 그사이 바뀌었는지 확인하지 않는다 | 다른 기기에서 추가했거나 응답이 끊겨 앱이 모르는 목표가 다음 저장 때 지워질 수 있다 (코드로 확인, PR 27 범위 밖) | `DdayService.saveGoals`, 앱 `DdayScreen` | — | — | 여러 기기에서 생기는 문제는 TODO-47(단일 기기 로그인)로 대부분 사라질 것으로 보여 서버 수정은 대기 (BE2, 2026-11-25). 저장 응답이 끊긴 경우는 남음 (앱에서 처리할지 FE2 확인 필요) |
| <a id="issue-limit-9"></a>ISSUE-LIMIT-9 | BE2 | 낮음 | 열림 | 상점 구매 중복 방지는 앱이 보낸 `ownedQuantity`와 서버의 보유 개수를 비교한다 (스펙 016) | 방어권 자동 차감과 겹치면 ① 자동 차감 뒤 예전 화면에서 구매하면 한 번 409가 난다 (다시 조회하면 살 수 있고 재화는 차감되지 않음) ② 구매가 처리된 뒤 자동 차감으로 개수가 원래대로 돌아오면 다시 보낸 요청을 막지 못한다 | `ShopService.purchase` | [reward/rules](./domains/reward/rules.md) | 016 | 스펙 016 requirements "범위 밖"의 한계. 여러 기기에서 개수가 우연히 같아지는 경우는 TODO-47(단일 기기 로그인)로 사라질 예정이라 제외. PR 57로 main에 들어옴 (2026-11-26). 도메인 문서 ⚠️ 표시는 PR 61로 추가 (reward/rules 5장) |

## 2. ⏳ 할 일

### 기능

| ID | 담당 | 할 일 | 상태 | 지금 구현 | 위치 | 문서 | 비고 |
|---|---|---|---|---|---|---|---|
| <a id="todo-2"></a>TODO-2 | BE1 | 세션 요청의 사진 저장 | 열림 | `photos` 받기만 하고 저장 안 함 (사진 저장소 없음). `photoVerificationId`는 스펙 004에서 연결됨 | `CreateReadingSessionRequest` | [reading/api](./domains/reading/api.md#post-apireading-sessions) |
| <a id="todo-4"></a>TODO-4 | BE1 | AI 기능 (독후감 피드백, 문장 인증) | 열림 | 없음. `book_reports.revision`만 준비. 책 추천은 TODO-27로 분리 | — | [review/rules](./domains/review/rules.md#3-독후감) |
| <a id="todo-5"></a>TODO-5 | BE2 (+FE2) | 주간 퀘스트 | 진행 중 (스펙 013) | `QuestType.WEEKLY` 값만 있음 | `QuestType` | [reward/rules](./domains/reward/rules.md#4-일일-퀘스트) | 일일은 서버 시간대 날짜, 주간은 한국 시간 기준(스펙 013). 일일 기준을 한국 시간으로 바꾸는 것은 TODO-52 (ASK-9 결정). 코드는 main에 병합됨 (PR 58, 2026-11-28). 실제 DB·앱 화면 확인(스펙 013 9.4·9.5) 뒤 해결 처리 (BE2 결정) |
| <a id="todo-6"></a>TODO-6 | BE2 (+FE1, BE1) | (확정) 주간 독서 랭킹, 레벨 해금 | 진행 중 (스펙 005) | 서버 랭킹 API 2개(경험치·독서 시간)는 main에 있음 (PR 35, 2026-11-26 병합). 랭킹 화면(TODO-30)과 레벨 해금은 없음. 기획(2026-11-23): 전체 사용자 주간 독서 순위 화면을 새로 만들고 하단 탭에 랭킹 버튼 추가. 집계는 reading 세션을 port로 받음. 화면은 TODO-30으로 분리. 레벨 화면의 해금 혜택 표시는 ISSUE-BUG-16 | — | [reward/rules](./domains/reward/rules.md#2-경험치) | 랭킹 API 병합 완료 (PR 35). 스펙 005의 실제 DB 확인(10.1)·FE1 확인(10.2) 남음. 레벨 해금 미착수. 정지 회원·관리자 제외(ASK-14, ASK-18)는 PR 35에 반영됨. 공개 전 결정: ISSUE-SEC-3. 보강: TODO-43 |
| <a id="todo-7"></a>TODO-7 | FE1 (+BE2) | 서재 꾸미기 저장·구매 | 열림 | 테마 3종이 기기에만 계정별로 저장됨 (PR 64) | 앱 `themeStore` | [reading/overview](./domains/reading/overview.md#현재-상태) | PR 64(2026-11-29 병합): 테마 저장 키에 계정(토큰의 사용자 번호)을 붙임. 서버 저장·구매는 그대로 남음 |
| <a id="todo-8"></a>TODO-8 | BE3 (+FE2) | (확정) 독서 독려 알림 (기기 로컬, Android·iOS) | 진행 중 (스펙 014) | 없음. 기획(2026-11-24, 2026-11-23의 자정까지 반복 알림을 대체): 시간대·요일, 금일 독서 여부, 금일·금주 독서량, 연속 독서, 미접속을 활용해 독서를 유도하는 알림 (듀오링고 방식). 앱이 7일치를 예약하고 독서 저장·접속 때 다시 예약, 마이페이지에서 설정. 저장 성공·보상 처리 뒤와 앱 시작·복귀 때 다시 예약하고, 로그아웃·탈퇴·세션 만료 때 취소 (BE3 결정, 2026-11-25). 서버는 알림용 상태 조회와 `reminder_settings` 테이블(마지막 접속·푸시 수신 값은 서버 푸시를 빼서 필요 없음. 칸은 스펙에서 정함). 독서 여부·독서량은 저장하지 않고 세션에서 계산. 세부 값은 ASK-7에서 정함(제안값 사용), 날짜 기준은 ASK-9. 복귀 알림은 TODO-42, 여러 기기 동기화는 TODO-46 | 앱 `MyPageScreen`, `useReadingEnd`, `app/_layout.tsx` | [overview](./overview.md#3-주요-기능과-현재-상태) | FE1 화면 파일도 고침. ASK-7 결정(BE3, 2026-11-27): 주간 목표는 사용자가 정함(기본 5시간), ~~하루 최대 2개~~ 개수 제한 없음(BE3 변경, 2026-11-28), 22:30~08:00에는 보내지 않음, 복귀 8·14·30일째, 시각·문구는 FE2 예시(20:00 오늘 안 읽음, 21:30 연속 독서가 끊길 때). 저녁·아침 알림을 사용자가 끄는 버튼 추가. 마이페이지의 알림 설정 화면(켜고 끄기, 주간 목표, 끄는 버튼)은 FE2 (BE3 결정, 2026-11-27). 알림 4종(주말 아침·주간 목표 임박·주간 마무리·미접속 2·4·6일째) 추가 (BE3, 2026-11-28, 문구는 스펙 014) |
| <a id="todo-11"></a>TODO-11 | FE1 | 바코드 스캔 검색 | 열림 | 앱에 "준비 중" 안내 | 앱 `BookSearchScreen` | [reading/overview](./domains/reading/overview.md#현재-상태) |
| <a id="todo-12"></a>TODO-12 | BE1 (+BE2, FE2) | 독서 통계 목표·D-day 완료 권수 연결 | 열림 | 통계 `goalBooks`·`goalTarget` 항상 0, D-day 완료 권수는 사용자 입력 | `ReadingStatsService`, `DdayService` | [reading/api](./domains/reading/api.md#get-apimereading-stats), [dday/rules](./domains/dday/rules.md#1-목표) |
| <a id="todo-13"></a>TODO-13 | FE1·FE2 (완독은 미정) | 앱에서 아직 안 쓰는 API 연결 | 진행 중 | 완독, 독후감 개별, 커뮤니티 요약·항목, 문장 모음집, 관리자 API, 리뷰 삭제(TODO-9에서 넘어옴, FE1)를 앱이 부르지 않음 (`contract-check.py --all`) | 앱 | [review/overview](./domains/review/overview.md#현재-상태) | FE1 몫 PR 64(2026-11-29 병합): 커뮤니티 요약·항목·상세(커뮤니티 화면 "완독자 기록"), 리뷰 삭제. 남은 것: 모음집(회차·내 목록), 독후감 개별, 관리자, 완독 — FE2·담당 미정. FE2 몫: 독후감 삭제 앱 연결 완료 (PR 53, 2026-11-28). 독후감 개별은 조회·수정이 남음 |
| <a id="todo-14"></a>TODO-14 | BE2 (+BE3) | 독후활동 이벤트 받기 | 열림 | `ReviewCreatedEvent` 등을 발행하지만 받는 곳 없음 (보상 연동용) | `review/application/event` | [review/overview](./domains/review/overview.md#다른-도메인과의-연결) |
| <a id="todo-27"></a>TODO-27 | BE1 (+FE1) | (확정) LLM 책 추천 | 열림 | 없음. 기획: 내 서재 책 목록으로 LLM에 요청해 최대 3권 추천, 도서 검색 화면 최근 검색어 바로 아래 컴포넌트로 표시. 기존 Gemini 연동 재사용 검토 (TODO-23) | 앱 `BookSearchScreen` | [reading/overview](./domains/reading/overview.md#현재-상태) |
| <a id="todo-28"></a>TODO-28 | BE2 (+FE2 상점, FE1 서재) | (아이디어) 랜덤박스 | 열림 | 없음. 상점에서 구매하면 확률로 피규어·트로피를 얻고 서재 상단에 배치. 확률은 ASK-8. TODO-7과 연결 | — | [reward/rules](./domains/reward/rules.md#5-상점) |
| <a id="todo-29"></a>TODO-29 | BE2 (+FE2) | (아이디어) 칭호 | 열림 | 없음. 칭호 획득·착용, 숨은 조건을 달성하면 히든 칭호. 조건은 ASK-8. BE2 부담이 크면 BE3 담당 검토 | — | — |
| <a id="todo-31"></a>TODO-31 | FE2 | 완독 후 독후감 UI 개선 | 열림 | 노션 Notice에만 적혀 있던 항목. 개선할 내용은 정해지지 않음 | 앱 독후감 화면 | — |
| <a id="todo-34"></a>TODO-34 | FE2 (+BE3) | 마이페이지 준비 중 항목 (프로필 편집·설정·고객센터·약관) | 진행 중 | 닉네임 변경은 완료 (API: 스펙 010, PR #38 · 앱: 프로필 편집의 닉네임 변경 창, PR 50, 2026-11-28). 앱의 설정·고객센터·약관은 준비 중 (알림 설정은 TODO-8) | 앱 `MyPageScreen` | [user/api](./domains/user/api.md) |
| <a id="todo-42"></a>TODO-42 | BE3 | (확정) 미접속 사용자 복귀 알림 (기기 로컬, Android·iOS) | 진행 중 (스펙 014) | 없음. 서버 푸시 대신 로컬 알림으로 통합 (BE3 결정, 2026-11-25. 2026-11-24의 Expo Push·Firebase·`device_tokens`·`push_logs`·스케줄러 기획을 대체). Apple 유료 개발자 계정 없이 두 플랫폼을 같은 방식으로 처리. TODO-8의 7일치 예약과 함께 8일 이상 미접속 시점의 알림도 미리 예약하고, 앱을 열면 다시 예약. 시점은 8·14·30일째 (ASK-7). 무료 Apple 계정으로 설치한 앱은 7일 뒤 서명이 만료돼 8일 이상은 간격을 줄여 테스트. TODO-8과 한 브랜치에서 진행 | 앱 | [overview](./overview.md#3-주요-기능과-현재-상태) | 앱을 열기 전에는 서버가 예약을 바꿀 수 없음 (TODO-46) |
| <a id="todo-46"></a>TODO-46 | BE3 | (아이디어) 독서 알림의 여러 기기 동기화 | 열림 | 없음. TODO-8·42는 기기마다 로컬로 예약하므로, 다른 기기에서 읽거나 설정을 바꿔도 이 기기의 앱을 열기 전까지 옛 예약이 남아 이미 읽었는데 알림이 올 수 있다. 추후 개발 (BE3 결정, 2026-11-25) | 앱 | [overview](./overview.md#3-주요-기능과-현재-상태) | TODO-8·42 범위 밖. 단일 기기 로그인은 TODO-47 |
| <a id="todo-47"></a>TODO-47 | BE3 | 단일 기기 로그인 (다른 기기에서 로그인하면 기존 기기 자동 로그아웃) | 열림 | 여러 기기에서 함께 로그인할 수 있다 (로그인이 기존 세션을 무효화하지 않음). 세션 무효화 기능(`invalidateSessions`)은 있다. 여러 기기를 함께 쓸 때 생기는 문제를 막으려는 것 (BE3, 2026-11-25). 앱이 꺼진 기존 기기는 다시 열어 서버에 요청할 때 로그아웃을 알 수 있어, 그 전까지 예약된 로컬 알림은 울릴 수 있다. 로그아웃될 때 알림 취소(TODO-8)와 안내가 필요하다 | `UserService.login`, 앱 `apiClient.ts` | [user/rules](./domains/user/rules.md) | 관련: TODO-8, TODO-46, ASK-13, ASK-17, ISSUE-BUG-12(PR 28) |
| <a id="todo-48"></a>TODO-48 | FE2 | (아이디어) 부스터 위젯이 가장자리로 붙을 때 애니메이션 | 진행 중 | 손을 떼면 애니메이션 없이 바로 가장자리로 붙는다 (TODO-41, PR 51). 부드럽게 이동하면 좋겠다는 의견이며, 일정에 시간이 남으면 고려 (2026-11-25) | 앱 `BoosterFloatingWidget` | — | PR 51 검토 의견. chore/fe2-lint-widget-cleanup (2026-11-28, 병합 전): 0.2초 동안 가장자리로 미끄러지고, 미끄러지는 중에 잡으면 그 자리에서 이어서 끈다. 웹에서 확인, 기기 미확인 |
| <a id="todo-49"></a>TODO-49 | BE2 (+FE2) | 보상 조회에 다음 레벨 승급 보상 재화 추가 | 열림 | 서버는 레벨이 오르면 승급 보상 재화를 주지만(`LevelPolicy.promotionReward`) `GET /api/rewards`에 그 값이 없어, 앱 레벨 화면은 금액 없이 안내한다 (ASK-21, FE2 제안) | `RewardStatusResult`, `RewardService`, 앱 `RewardScreen` | [reward/rules](./domains/reward/rules.md#2-경험치) | API가 바뀌어 스펙 필요. 같은 응답을 고치는 스펙 009(PR 59) 병합 뒤 진행 (BE2, 2026-11-26). 앱은 규칙을 복사하지 않고 서버 값을 표시 |
| <a id="todo-50"></a>TODO-50 | FE2 (+FE1) | 세션이 끝날 때 독서 기록 즉시 저장과 나가기 확인 창 건너뛰기 | 열림 | 세션이 끝나면 앱이 바로 로그인 화면으로 이동한다 (PR 28·48). FE1의 독서 기록 보관(fix/fe1-reading-bugs, 병합 전)은 30초마다 저장해 마지막 입력을 잃을 수 있고, 독서 시작·종료 화면의 나가기 확인 창(`beforeRemove`)이 이때도 뜬다. FE2가 이동 직전에 "세션 종료" 알림을 보내고, FE1이 그 알림에 기록을 바로 저장하고 확인 창을 건너뛴다 (ASK-17 결정, 2026-11-28) | 앱 `apiClient.ts`, `ReadingStartScreen`, `ReadingEndScreen`, `useReadingTimer` | — | PR 28·48과 fix/fe1-reading-bugs 병합 뒤 진행 |
| <a id="todo-51"></a>TODO-51 | BE3 | 재발급 직후 교체된 Refresh Token을 잠깐 허용 | 열림 | 재발급으로 교체된 Refresh Token이 다시 오면 도난으로 보고 모든 세션을 끊는다 (`UserService.refresh`). 앱(PR 28)은 네트워크 오류 때 토큰을 지우지 않고 다시 재발급하므로, 서버가 처리했는데 응답만 끊기면 모든 기기가 로그아웃된다 (가짜 서버로 재현). 교체된 지 짧은 시간(제안: 1분) 안에 같은 토큰이 다시 오면 도난으로 보지 않고 새로 발급한다 (ASK-13 결정, 2026-11-28) | `UserService.refresh`, `RefreshToken` | [user/rules](./domains/user/rules.md) | PR 28 먼저 병합 뒤 진행. 그 시간 안의 재사용 때 먼저 발급한 새 토큰 처리와 TODO-47(단일 기기 로그인)과 함께 할지는 BE3가 구현 때 정함 |

### 개선

| ID | 담당 | 할 일 | 상태 | 지금 구현 | 위치 | 비고 |
|---|---|---|---|---|---|---|
| <a id="todo-15"></a>TODO-15 | 백엔드 공통 | 에러 코드 방식 통일 | 열림 | review는 이름, reward는 번호, reading은 HTTP 공통 코드 | [conventions/api](./conventions/api.md#5-에러-코드-표) |
| <a id="todo-16"></a>TODO-16 | BE1·BE2·BE3 | `X-User-Id` 헤더 제거 | 열림 | reading·reward·dday 컨트롤러가 헤더로 사용자를 받음 (필터가 토큰 사용자로 채움) | `JwtAuthenticationFilter` |
| <a id="todo-17"></a>TODO-17 | BE1 | YES24 장애를 502로 | 열림 | 지금은 500 `INTERNAL_ERROR`. 호출 시간 제한(연결·읽기) 설정도 없어 함께 추가 필요 | `Yes24Client` |
| <a id="todo-18"></a>TODO-18 | 백엔드 공통 | DB 마이그레이션 도입 | 열림 | `ddl-auto=update` — 컬럼 삭제·이름 변경이 반영되지 않음. enum 값 추가·변경 때 이미 있는 CHECK 제약(`*_check`)도 바뀌지 않아, 오래된 DB(Supabase·로컬)에서만 저장이 실패함 (SQLState 23514). 예: `TransactionReason.PHOTO_CERTIFICATION` 추가 뒤 사진 인증 세션 저장 시 `reward_transactions_reason_check` 위반 → 보상 트랜잭션 전체 롤백·500. 도입 전까지는 enum을 바꾸면 해당 DB 제약도 SQL로 함께 고침 (enum 칸 10개) | `application.properties`, `@Enumerated` 필드 |
| <a id="todo-19"></a>TODO-19 | BE2 | reward ↔ dday 직접 참조 정리 | 열림 | 서로 직접 부름 | [architecture](./architecture.md#3-도메인끼리-연결) |
| <a id="todo-22"></a>TODO-22 | BE2 | 안 쓰는 메서드 정리 | 열림 | `DdayService.markTodayRead` 호출 없음. 호출 없다는 보고(확인 필요): `RewardService.createAccount`, `ReviewLikeRepository.existsByReview_IdAndUserId`, `BookReportReader.find`(TODO-4 준비용). `ReadingRecordService`의 완독 이벤트 TODO 주석도 유지할지 결정 | `DdayService` |
| <a id="todo-23"></a>TODO-23 | BE1 | 독서 인증 429 임시 규칙 되돌리기 | 열림 | Gemini가 임시 API라 사용 한도 초과(429)면 `PASSED`(`ai_skipped`), 사진 인증 보상에서는 제외. 정식 AI API로 바꿀 때 둘 다 다시 정한다 | `GeminiRetryPolicy`, `CertificationVerifier`, `Certification.isRewardable` |
| <a id="todo-24"></a>TODO-24 | BE1 (+FE1) | AI 장애를 앱에 따로 알리기 | 열림 | AI 장애(시간 초과·다시 시도 실패)도 글자 부족과 같은 `UNVERIFIED`로 와서 앱은 "다시 찍어주세요"만 보여준다 | `GeminiPageTextExtractor`, 앱 `useReadingEnd` |
| <a id="todo-36"></a>TODO-36 | 공통 | 출시 준비 정리 | 진행 중 | 비밀번호 재설정 주소 기본값이 `localhost`. 앱 이름·번들 ID 정리 필요. 로그인·통계의 진행 로그와 안 쓰는 템플릿 화면·파일은 삭제함 (PR 50, 2026-11-28). 앱 시작 때 사용자 정보를 남기던 로그(`home.tsx`)도 삭제함 (PR 28). 템플릿 명령 `reset-project`와 스크립트·README 안내는 chore/fe2-lint-widget-cleanup에서 삭제 (2026-11-28, 병합 전) | `application.properties`, 앱 `package.json`, `app.json` |
| <a id="todo-37"></a>TODO-37 | 공통 | main 보호와 자동 검사(CI), 작업 도구 정리 | 열림 | main 보호와 CI 없음. PR 없는 직접 push가 있었음. known-issues 예외를 먼저 정해야 함. Cursor 규칙에 push 규칙, issue-log 스킬에 노션 `완료일` 칸도 추가 | GitHub 설정, `.cursor/rules`, `.claude/skills` |
| <a id="todo-38"></a>TODO-38 | 백엔드 공통 | 핵심 로직 테스트 보강 | 열림 | BE3 몫(user·review)은 완료 (2026-11-25, `test/be3-core-tests`). BE1·BE2 몫이 남음: 인증·통계·독서 기록 등 테스트가 없는 서비스가 있다는 보고 (TODO-21과 별개) | `backend/src/test` |
| <a id="todo-39"></a>TODO-39 | FE1·FE2·BE1·BE2·BE3 | 스펙 001·003·004 실기기 확인 | 열림 | 각 tasks에 4건·4건·6건 남음. 끝나면 스펙을 done으로 | [specs](./specs/README.md) |
| <a id="todo-43"></a>TODO-43 | BE2 | 주간 랭킹 서버 보강 (스펙 005, PR 35) | 열림 | ①② 해결 (PR 35, 2026-11-26 병합): 합계 0인 사용자를 집계에서 제외, H2에서 집계 쿼리 테스트 추가. ④ 해결 (PR 60, 2026-11-28 병합): 내 순위 계산이 다른 주 기록까지 읽던 쿼리를 회원표에서 세도록 수정. 남은 것: ③ 집계용 인덱스가 없음 — `reading_sessions.ended_at`, `reward_transactions`(`type`, `created_at`. 지금은 `user_id`만) (제안) | `RankingService`, `ReadingSessionTimeQueryRepository`, `RewardTransactionRepository` | ③ 인덱스는 BE1과 논의 필요 (reading_sessions는 BE1 테이블). 실제 PostgreSQL 미확인 |
| <a id="todo-45"></a>TODO-45 | 프론트 공통 | 기존 ESLint 오류·경고 정리 | 진행 중 | main에 오류 16·경고 8이 남아 `npm run lint`가 실패한다 (PR 49 병합 시점 37·10, PR 51로 위젯 오류 8개, PR 52로 FE2 오류 5개, PR 50으로 공용 오류 8개 해결). FE1 16·0, FE2 0·5, 공용 0·3 (오류·경고, 2026-11-28 main@0bf603b). 오류는 모두 React Hooks 규칙이고 실제 버그인지는 확인하지 않음 | 앱 `SaveReadingRecordButton`, `Toast` 등 | 제안: 공용 → FE1 순. FE2는 경고만 남음. FE1 16건은 PR 64로 0건 (2026-11-29 병합. 서버 조회를 시작하는 effect 3곳은 이유를 적고 규칙 예외). 공용 오류(`Toast`·템플릿)는 PR 50으로 해결. 남은 것: FE1 오류 16, 경고 8. main@4de365c(PR 28·48 병합 뒤)는 오류 16·경고 11 (FE2 5, 공용 6). FE2·공용 경고 11건은 chore/fe2-lint-widget-cleanup에서 0건 (2026-11-28, 병합 전) |
| <a id="todo-52"></a>TODO-52 | BE2 | 보상·D-day 날짜를 한국 시간 기준으로 맞추기 (ASK-9) | 열림 | 일일 퀘스트 날짜, D-day 오늘·읽은 날, 연속 일수, 방어권 정산이 서버 시간대의 `LocalDate.now()`·`LocalDateTime.now()`와 세션 종료 시각의 날짜를 쓴다. 주간 퀘스트와 랭킹은 이미 한국 시간 | `QuestService`, `RewardService`, `ReadingSessionRewardService`, `StreakService`, `DdayService` | ASK-9 결정(2026-11-28): 한국 시간 통일, 이번에는 알림(스펙 014)만 맞춤. 서버 시간대가 한국이면 차이 없음. 세션 종료 시각(reading, BE1)을 어느 시간대로 저장하는지에 따라 BE1과 함께 봐야 함 |

## 3. ❓ 질문

| ID | 담당 | 질문 | 관련 |
|---|---|---|---|
| <a id="ask-1"></a>ASK-1 | BE1 · 기획 | 초기 기획의 "독서 시간: 상태 변경 5분"은 무슨 뜻인가? | [reading/rules](./domains/reading/rules.md#3-독서-세션) |
| <a id="ask-2"></a>ASK-2 | BE1 · 기획 | 세션 최대 2시간을 유지하나? (지금은 넘기면 저장할 때 거부됨, ISSUE-LIMIT-5) | [reading/rules](./domains/reading/rules.md#3-독서-세션) |
| <a id="ask-3"></a>ASK-3 | BE1 · BE3 | 목록 페이지 번호를 통일하나? (review는 0부터, 도서 검색은 1부터) | [review/rules](./domains/review/rules.md#6-공통) |
| <a id="ask-4"></a>ASK-4 | BE1 · BE2 | 책을 삭제하면 보상 내역도 지우나? | ISSUE-DATA-3 |
| <a id="ask-8"></a>ASK-8 | BE2 · 기획 | 랜덤박스 확률표와 칭호·히든 칭호 획득 조건 | TODO-28, TODO-29 |
| <a id="ask-22"></a>ASK-22 | FE1 · BE1 · 기획 | 독서 목표의 "목표 페이지"는 무엇인가? 앱 등록 화면은 "n쪽까지"(현재 쪽보다 크고 전체 쪽 이하)로 받는데, 서버 `goalPage`는 "하루 목표 페이지"(1 이상)로 정의돼 있다 | TODO-32, 앱 `ReadingGoalSetting`, `ReadingRecord.changeGoal` |

## 4. 해결됨

| ID | 해결 | 날짜 | 스펙 |
|---|---|---|---|
| TODO-30 주간 랭킹 화면과 하단 탭 | 하단 탭 5개, 독서 시간·경험치 주간 랭킹(상위 30명, 메달, 내 순위 고정), 실제 서버 API 연결 (PR 21). 공개 전 순위 조작 문제는 ISSUE-SEC-3 | 2026-11-29 | [008](./specs/008-ranking-screen/) |
| TODO-44 주가 바뀌면 랭킹 다시 불러오기 | 받은 주가 한국 날짜로 지났으면 앱 복귀 때 다시 조회, 실패하면 "지난주 순위예요" 안내. 기기 시계가 앞서도 반복 조회하지 않음 (PR 21) | 2026-11-29 | [008](./specs/008-ranking-screen/) |
| ASK-16 랭킹 30위 동점 | 내 순위 줄에 "공동 n위" 표시, 서버 변경 없음 (FE1 결정, PR 21) | 2026-11-29 | [008](./specs/008-ranking-screen/) |
| ASK-19 랭킹 독서 시간 초 표시 | 모든 줄 초까지 표시 (FE1 결정, PR 21) | 2026-11-29 | [008](./specs/008-ranking-screen/) |
| ASK-20 랭킹 순위 없음 이유 | 점수 0은 "이번 주 기록이 없어요", 점수가 있는데 순위가 없으면 "집계 대상이 아니에요" (FE1 결정, 앱에서 추론, PR 21) | 2026-11-29 | [008](./specs/008-ranking-screen/) |
| ASK-12 책 정보의 찜하기 | 찜하기 버튼을 숨김 (FE1 결정, PR 64). 찜 기능이 필요하면 서버 API와 함께 새 할 일로 기록 | 2026-11-29 | — |
| ISSUE-BUG-19 독서 시작 화면 오늘·이번 주 시간 | 모든 책 합계로 변경: 오늘 `GET /api/me/reading-today`, 이번 주 `reading-stats.weekly` 합(월~일, 분 단위) (PR 64). 독서 시작마다 `reading-stats`를 불러도 되는지는 BE1 확인 남음 | 2026-11-29 | — |
| ISSUE-BUG-21 수동 등록 표지 사진 | 앱에서 표지 선택을 "준비 중"으로 막아 고른 사진이 사라지지 않게 함 (PR 64). 실제 업로드는 이미지 저장소가 필요해 TODO-2와 함께 남음 | 2026-11-29 | — |
| ISSUE-BUG-22 커뮤니티 더 불러오기 로딩 고정 | 첫 페이지를 다시 부를 때 로딩 해제, 더 불러오기 실패 시 "다시 불러오기" 버튼으로만 재시도 (PR 64) | 2026-11-29 | — |
| ISSUE-LIMIT-2 앱 종료 시 독서 시간 사라짐 | 재던 시간과 종료 화면 입력값을 기기에 계정별로 보관(30초마다), 서재에서 이어서 하기·버리기 확인, 다른 기록이 있으면 새로 읽기 전에 확인 (PR 64) | 2026-11-29 | — |
| ISSUE-LIMIT-5 2시간 상한 | 타이머가 2시간에 멈추고 안내, 종료 화면 입력도 2시간까지 (`MAX_READING_SECONDS`, PR 64). 상한 유지는 ASK-2, 부스터 계산과 맞는지 BE2 확인 남음 | 2026-11-29 | — |
| TODO-32 등록 뒤 독서 목표·공개 설정 | 책 상세 더보기 → "독서 설정" 시트 (기존 `PATCH /api/reading-records/{id}`, 완독 회차는 공개만, PR 64). 새 회차 직후 설정 시트는 스펙 014 병합 뒤, 목표 쪽의 뜻은 ASK-22 | 2026-11-29 | — |
| TODO-33 도서 검색 21번째 이후 | 스크롤 끝에서 다음 페이지, 최대 5페이지(100권), "검색 결과 약 n개" (PR 64) | 2026-11-29 | — |
| TODO-35 공개 독후감·문장 신고와 가려진 표시 (앱) | 완독자 기록 상세에서 독후감·문장 신고(내 글 제외, 신고한 글은 바로 숨김), 가려진 내 한줄평·문장 안내 (PR 64) | 2026-11-29 | [012](./specs/012-community-report/) |
| ASK-9 서버 날짜 기준 | 한국 시간으로 통일, 자정을 넘긴 세션은 끝난 날, 응답 시각의 시간대 표기는 이번에 하지 않음 (BE3 결정, 다른 파트 협의 완료). 스펙 014는 알림용 조회만 이 기준으로 맞추고 다른 화면·API는 그대로 둠 | 2026-11-28 | [014](./specs/014-reading-reminder/) |
| ISSUE-BUG-29 보상 계정 생성이 DB 연결 2개 사용 | 별도 트랜잭션(`RewardAccountInitializer`) 대신 같은 트랜잭션에서 없을 때만 저장(`ON CONFLICT DO NOTHING`, `RewardAccountRepository.insertIfAbsent`). 동시 첫 요청 테스트 추가 (PR 42). H2(PostgreSQL 모드)에서만 확인, 실제 PostgreSQL 미확인 | 2026-11-26 | — |
| TODO-9 리뷰(별점) 삭제 | `DELETE /api/reviews/{reviewId}` 추가 (PR 20). 앱 연결은 TODO-13 | 2026-11-24 | [006](./specs/006-review-delete/) |
| TODO-25 홈 보유 아이템 표시 | `HomeScreen`의 "최근 읽은 책"을 "나의 보유 아이템"으로 교체 (`44ff21d`). 완료는 FE2 확인 | 2026-11-24 | — |
| TODO-26 부스터 남은 시간 표시 | `BoosterFloatingWidget`을 최상위 레이아웃에 추가 — 드래그 이동, 남은 시간 (`44ff21d`). 사용 직후 갱신·안전 영역 제한 보완 (PR #23). 완료는 FE2 확인 | 2026-11-24 | — |
| ISSUE-BUG-7 독서 통계의 예시 카테고리 비율 | `ReadingStatsScreen`의 카테고리 비율과 `GENRES` 제거 (`44ff21d`). 완료는 FE2 확인 | 2026-11-24 | — |
| ASK-10 가입 때 이메일 확인 | 하지 않음 (BE3 결정). ISSUE-SEC-4에는 요청 제한 범위만 남음 | 2026-11-25 | — |
| ASK-11 정지된 회원의 글 숨김 | 정지 중에만 숨김 (BE3 결정). 구현은 TODO-35 (스펙 012) | 2026-11-25 | — |
| ASK-6 독서 통계 카테고리 비율 | 없애는 것으로 정리 (앱에서 제거됨, 통계 API 변경 없음) | 2026-11-24 | — |
| ISSUE-SEC-1 메일 비밀번호 평문 커밋 | `application-dev.properties`의 평문 줄을 지우고 `application.properties`의 `${MAIL_PASSWORD}`로 통일. 비밀번호는 교체하지 않기로 함 (사람 결정 2026-11-23): 이전 커밋(`4f29537` 등)에 남은 값은 계속 유효 | 2026-11-23 | — |
| TODO-10 관리자 사용자 관리 | `/api/admin/users` 목록·검색·상세, 이용 정지(기한 선택·사유)·해제, 역할 변경. 정지·역할 변경 시 세션 무효화, 정지된 회원 로그인 403 `ACCOUNT_SUSPENDED`. 자기 자신·ADMIN 대상 변경 금지. 앱 화면 없이 http로만 사용 | 2026-11-23 | [007](./specs/007-admin-users/) |
| ISSUE-BUG-4 독서 완료 화면의 예시 집중도 | `ReadingResultCard`의 집중도 칸과 `focusPercent`·`focusModeUsed` 제거 (목표 시간·쪽수는 아직 예시 값) | 2026-11-24 | — |
| ISSUE-BUG-5 로그인 화면 상단 잘림 | `LoginScreen`에 `SafeAreaView` 적용. Android 에뮬레이터(Pixel 7)에서 확인, iOS는 미확인 | 2026-11-24 | — |
| TODO-1 독서 인증 앱 연결 | 앱이 `POST /api/reading-records/{id}/certifications`로 사진을 보냄 (가장 최근 회차, 45초). `PASSED`만 통과 | 2026-11-22 | [004](./specs/004-reading-certification-app/) |
| TODO-3 사진 인증 추가 보상 연결 | 세션 저장 때 인증을 세션에 연결하고 `CertificationPhotoChecker`가 조회. 429 통과는 제외 | 2026-11-22 | [004](./specs/004-reading-certification-app/) |
| ASK-5 독서 인증 판정 엄격도 | `UNVERIFIED`는 통과 아님(다시 찍기, 보상 없음). 앱은 쪽 범위를 보내지 않아 쪽 번호 비교 안 함(±3쪽 규칙은 범위를 보내는 호출에만). 앱 대기 45초, 서버 AI 호출은 한 번 다시 시도 | 2026-11-22 | [004](./specs/004-reading-certification-app/) |
| ISSUE-BUG-1 문장 저장 실패 후 재시도 시 세션 중복 | 세션·문장을 한 요청·한 트랜잭션으로 저장, 앱은 문장 API를 따로 부르지 않음 (응답만 끊긴 경우는 ISSUE-BUG-3) | 2026-11-22 | [003](./specs/003-session-sentence-and-cleanup/) |
| ISSUE-BUG-2 세션과 문장이 따로 저장됨 | 세션 저장이 port `SessionSentenceRecorder`로 `SentenceService.recordFromSession` 호출 (쪽 번호 = `endPage`) | 2026-11-22 | [003](./specs/003-session-sentence-and-cleanup/) |
| ISSUE-DATA-1 책 삭제 시 독후활동 남음 | 책 삭제가 port `BookActivityCleaner`로 `ReviewCleanupService.deleteAllOfBook` 호출 (같은 트랜잭션) | 2026-11-22 | [003](./specs/003-session-sentence-and-cleanup/) |
| ISSUE-DATA-2 탈퇴 시 reading 데이터 남음 | `ReadingCleanupListener`가 인증·세션·기록·책 삭제 (탈퇴와 같은 트랜잭션) | 2026-11-22 | [003](./specs/003-session-sentence-and-cleanup/) |
| ISSUE-BUG-8 DB 연결을 오래 쥐는 요청 | 로그인·재설정 메일·사진 인증의 트랜잭션을 나눠 비밀번호 비교·메일 발송·AI 호출 중에는 연결을 쥐지 않음. `spring.jpa.open-in-view=false`, H2 연결 테스트 추가 (PR #30). 보상 계정 생성은 ISSUE-BUG-29 | 2026-11-24 | — |
| ISSUE-BUG-30 동시 가입 때 중복 오류 코드가 틀림 | 저장 실패 시 이메일·닉네임을 다시 조회해 구분, DB 오류 문구로 추측하던 코드 삭제 (PR #44) | 2026-11-25 | — |
| ISSUE-SEC-2 팀 노션의 비밀값 평문 | 초대된 팀원만 볼 수 있는 현재 공유 범위를 받아들이기로 함 (사람 결정 BE3). 평문 저장은 그대로이고 값은 바꾸지 않음 | 2026-11-25 | — |
| ISSUE-SEC-4 요청 제한 범위 | 신고를 회원별 하루 20번, 재설정 요청을 이메일별 1시간 10번으로 제한 (PR #39). 가입 이메일 확인(ASK-10)과 로그인·가입의 IP별 제한은 하지 않음 (BE3 결정) | 2026-11-25 | [011](./specs/011-request-limits/) |
| TODO-21 DB 없이 도는 컨텍스트 테스트 | `ChaekdamiApplicationTests`를 H2로 바꿔 환경변수와 DB 없이 전체 테스트 통과 (PR #41). PostgreSQL 연결은 서버 실행으로 확인 | 2026-11-25 | — |
| ISSUE-DATA-5 탈퇴 뒤 인증 기록에 이메일·IP가 남음 | 탈퇴와 같은 트랜잭션에서 그 이메일의 로그인·재설정 제한 기록을 모든 IP에 대해 삭제 (PR #36). 이미 탈퇴한 회원의 기록은 정리하지 않음 | 2026-11-25 | — |
| ISSUE-BUG-23 DB 오류가 401로 나감 | 토큰 버전 확인 중 서버 오류는 401 대신 500 `INTERNAL_ERROR`로 응답 (PR #32). 앱의 로그아웃 처리는 ISSUE-BUG-12 | 2026-11-24 | — |
| ISSUE-BUG-25 옛 Refresh Token 때문에 새 로그인까지 풀림 | 로그아웃·일괄 무효화된 토큰은 삭제해 다시 와도 401만 응답. 재발급으로 교체된 토큰의 재사용 감지는 유지 (PR #37) | 2026-11-25 | — |
| ISSUE-BUG-9 보상 조회가 재화·경험치를 옛값으로 되돌림 | 조회에서 저장하지 않고 달력으로 계산한 연속 일수를 바로 응답 (PR 33). H2에서 재현·수정 확인, 실제 DB 동시 요청 미확인 | 2026-11-25 | — |
| ISSUE-BUG-26 사진 인증 조회 실패 시 기본 보상 취소 | 사진 인증 조회를 보상 트랜잭션 시작 전으로 이동 (PR 34). 실제 DB 조회 오류 미확인 | 2026-11-25 | — |
| ISSUE-BUG-10 D-day 조회 실패 뒤 추가하면 목표가 지워짐 | 조회에 성공하기 전에는 추가·저장 차단, "다시 불러오기" 추가 (PR 27). 실제 서버·기기 미확인, 여러 기기의 덮어쓰기는 ISSUE-LIMIT-8 | 2026-11-25 | — |
| ASK-15 랭킹 공개 전에 ISSUE-SEC-3을 먼저 고치나 | 정해진 것이 아니라 중복 질문이라 ISSUE-SEC-3 비고로 합침 (FE1 결정). 고칠 시점은 아직 안 정함 | 2026-11-25 | — |
| ASK-14 랭킹에 정지된 회원을 보여주나 | 정지 중인 회원은 주간 랭킹에서 제외 (BE2·FE1·BE3 결정). 구현은 TODO-6 (PR 35, 2026-11-26 병합) | 2026-11-25 | 005 |
| ASK-18 랭킹에 관리자 계정을 보여주나 | 관리자 계정은 주간 랭킹에서 제외 (BE2·FE1 결정, BE3 동의). 구현은 TODO-6 (PR 35, 2026-11-26 병합) | 2026-11-25 | 005 |
| TODO-40 홈에서 부스터 사용 | 사용 버튼을 상점에서 홈 "나의 보유 아이템"으로 이동, 사용 전 확인·중복 요청 차단 (PR 46). iOS 시뮬레이터와 실제 서버에서 사용 뒤 홈 개수 0개, 앱을 다시 연 뒤 위젯 표시 확인. 사용 직후 위젯 표시와 Android는 기록된 확인 없음 | 2026-11-25 | [001](./specs/001-reward-integration/) |
| ISSUE-BUG-13 조회 실패를 예시 값으로 표시 | 퀘스트·통계·레벨은 실패 안내와 다시 불러오기, 홈·마이페이지는 "-" 또는 안내 (PR 46). 홈·마이페이지만 iOS 시뮬레이터에서 확인 | 2026-11-25 | — |
| ISSUE-BUG-14 독서 완료 화면의 고정 목표 | `useReadingComplete`·`ReadingResultCard`의 고정 목표 제거 (PR 46). 기기 확인 기록 없음. 실제 목표 연결은 하지 않음 (FE1과 정할 것) | 2026-11-25 | — |
| ISSUE-BUG-15 상점 중복 구매 | 요청 중 구매·취소 차단, 실패하면 재화·보유 수량 재조회 (PR 46). 기기 연속 탭과 구매 실패 뒤 재조회는 확인 기록 없음 | 2026-11-25 | — |
| ISSUE-BUG-18 상점·D-day 테스트용 문구 | 상점 안내 삭제, D-day 문구를 "독서를 완료하면 자동으로 기록돼요."로 수정 (PR 46). 기기 확인 기록 없음 | 2026-11-25 | — |
| TODO-20 프론트 ESLint 설정 | `eslint` 9·`eslint-config-expo` 추가, Expo 기본 규칙 `eslint.config.js` (PR 49). Prettier 없음. 앱 실행은 미확인. 기존 오류 정리는 TODO-45, 자동 검사는 TODO-37 | 2026-11-25 | — |
| TODO-41 부스터 위젯 가장자리 이동 | 손을 떼면 가까운 좌우 가장자리로 이동, 세로 위치 유지 (PR 51). iOS 시뮬레이터와 실제 서버에서 확인. 부스터 만료 때 위젯이 사라지는 것도 확인. Android·실물 기기는 확인 기록 없음. 애니메이션은 TODO-48 | 2026-11-25 | — |
| ISSUE-LIMIT-6 부스터 위젯이 하단 탭을 가림 | 탭바가 있는 화면에서는 탭바 위까지만 이동 (PR 51). 홈·서재·커뮤니티·마이페이지를 iOS 시뮬레이터에서 확인. 키보드가 올라온 상태·Android는 확인 기록 없음. 서재 오른쪽 위 버튼은 여전히 가릴 수 있음. 랭킹 탭(스펙 008)을 추가하면 `TAB_BAR_PATHS`에도 추가 필요 | 2026-11-25 | — |
| ASK-21 레벨 화면에서 레벨업 보상 안내 | 서버가 `GET /api/rewards`에 다음 레벨 승급 보상 값을 서버 규칙(`LevelPolicy.promotionReward`)대로 넣고, 앱은 규칙을 복사하지 않고 그 값을 표시한다 (BE2 결정, FE2 동의). API가 바뀌고 같은 응답을 스펙 009(PR 59)가 고치므로 PR 59 병합 뒤 진행. 할 일은 TODO-49 | 2026-11-26 | — |
| ASK-7 독서 알림의 세부 값 | 기록된 제안값 사용 (BE3 결정): 주간 목표는 사용자가 정함(기본 5시간), ~~하루 최대 2개~~ 개수 제한 없음(BE3 변경, 2026-11-28), 22:30~08:00에는 보내지 않음, 복귀 알림 8·14·30일째. 시각·문구는 FE2 예시 사용 (20:00 오늘 안 읽음 "오늘 한 페이지만 읽어볼까요?", 21:30 연속 독서가 끊길 때 "N일 연속 독서가 이어지려면 오늘 10분만 읽어요!", 복귀 "책다듬이가 기다리고 있어요. 읽던 책을 이어서 읽어볼까요?"). 저녁·아침 알림을 사용자가 끄는 버튼 추가, 알림 설정 화면은 FE2. 구현은 TODO-8·42 | 2026-11-27 | — |
| ISSUE-BUG-36 상점 구매 보유 개수에 소수를 보내면 잘라서 처리 | `ownedQuantity`는 JSON 정수만 받고, 소수·문자열 등은 400 `VALIDATION_ERROR` (PR 61) | 2026-11-28 | [016](./specs/016-shop-purchase-once/) |
| ISSUE-BUG-34 마이페이지 글씨가 배경과 겹침 | 프로필 글씨 뒤에 밝은 반투명 패널, 퀘스트 글씨를 그림의 빈 영역으로 이동 (PR 56). 웹 320·375·430 폭에서 확인, iOS 미확인 | 2026-11-28 | — |
| ISSUE-BUG-35 상점 구매 재시도 시 중복 구매 | 서버가 `ownedQuantity`를 비교해 다르면 409 `SHOP_002` (PR 57), 앱이 그 상품의 보유 개수를 보내고 실패하면 다시 조회해 안내 (PR 56). 가짜 서버로 확인, 실제 서버의 409·기기 미확인. 남은 한계는 ISSUE-LIMIT-9 | 2026-11-28 | [016](./specs/016-shop-purchase-once/) |
| ASK-17 독서 중 세션이 끝날 때 | 바로 로그인 화면으로 이동한다. 독서 시간·종료 화면 입력은 FE1이 기기에 계정별로 보관하고 다시 로그인하면 이어서 하기를 묻는다 (fix/fe1-reading-bugs). 이동 직전 FE2가 "세션 종료" 알림을 보내면 FE1이 바로 저장하고, 지금 뜨는 나가기 확인 창은 건너뛴다 (TODO-50). PR 28을 먼저 병합한다 (FE1·FE2 결정) | 2026-11-28 | — |
| ASK-13 재발급 응답이 끊긴 뒤 교체된 토큰이 다시 오면 | 서버가 교체된 지 짧은 시간(제안: 1분) 안에 같은 토큰이 다시 오면 도난으로 보지 않고 새로 발급한다 (BE3 동의, FE2 제안). 앱은 바꾸지 않고 PR 28을 먼저 병합한다. 할 일은 TODO-51 | 2026-11-28 | — |
| ISSUE-BUG-11 앱 시작 때 재발급 없이 로그인 확인 | 앱 시작 때 `/api/me`도 공용 요청 도구로 보내 Access Token이 만료되면 재발급 뒤 다시 확인 (PR 28). 가짜 서버로 확인, 출시용 빌드·기기 미확인 | 2026-11-28 | — |
| ISSUE-BUG-12 재발급 실패 때 세션 처리 | 재발급이 거절되면 토큰을 지우고 로그인 화면으로 이동, 네트워크 오류는 토큰을 지우지 않음, `/api/auth/` 요청은 재발급 제외 (PR 28). 응답이 끊긴 뒤 교체된 토큰 문제는 TODO-51, 이동 직전 독서 기록 저장은 TODO-50 | 2026-11-28 | — |
| ISSUE-BUG-31 재발급 중 로그아웃·새 로그인 | 토큰 저장을 순서대로 처리하고 세션 번호를 붙여, 끝난 세션의 재발급 결과는 버리고 그 세션의 토큰만 지움 (PR 48). 가짜 서버로 확인 | 2026-11-28 | — |
| ISSUE-BUG-32 D-day 저장 중 입력 창 닫힘 | 저장 중에는 입력 창을 닫지 않고 닫기 버튼을 막음 (PR 48) | 2026-11-28 | — |
| ISSUE-LIMIT-7 앱 시작 오류 화면에 다시 시도 없음 | 서버 연결 오류 화면에 "다시 시도" 버튼 추가 (PR 48) | 2026-11-28 | — |
