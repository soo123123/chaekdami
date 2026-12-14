> 기준: main (이 문서는 main에서만 고친다) · 최종 확인: 2026-12-15 · 담당: BE1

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

---

## 1. ⚠️ 문제

| ID | 담당 | 심각도 | 상태 | 지금 구현 | 문제 | 위치 | 문서 | 스펙 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| <a id="issue-sec-3"></a>ISSUE-SEC-3 | BE1 (+BE2) | 높음 | 진행 중 (스펙 019) | 책 쪽수에 상한이 없고 세션끼리의 시간·구간 겹침을 확인하지 않는다 | 비정상적인 경험치 획득과 서버 부하가 가능하다. 주간 랭킹에도 영향 (자세한 내용은 담당자에게 따로 전달) | `BookService`, `ReadingSession`, `RewardAccount.addExperience` | — | — | 랭킹 공개 전에 먼저 고칠지 BE1·BE2·기획이 정해야 함 (ASK-15에서 합침). 서버 랭킹 API(PR 35, 2026-11-26)와 앱 랭킹 화면(TODO-30, PR 21, 2026-11-29)이 모두 main에 병합돼 랭킹이 앱에 공개됨. 스펙 019 초안(2026-11-29). BE2 승인(2026-12-04), BE3 잠금 동의(2026-12-04: 세션 저장 때 `users` 행 잠금, adapter는 설계대로 user 패키지). BE2 몫: 쪽수 경험치 분당 최대 1. 쪽수 경험치 상한(분당 5쪽)은 BE2 스펙 021로 main에 병합됨 (PR 72, 2026-11-30) |
| <a id="issue-bug-3"></a>ISSUE-BUG-3 | BE1 (+FE1) | 낮음 | 열림 | 독서 종료 저장(`POST /api/reading-sessions`)은 한 트랜잭션이지만, 같은 요청을 한 번만 처리하는 장치가 없다 | 서버는 저장했는데 응답만 끊겨(네트워크·시간 초과) 앱이 "다시 시도하기"를 누르면 같은 독서가 세션 2건이 된다 | `ReadingSessionService.create`, 앱 `useReadingEnd` | [reading/api](./domains/reading/api.md#post-apireading-sessions) | 003 범위 밖. FE1(2026-11-28, PR 64 병합): `saveReadingRecord`의 "세션이 2건이 되지 않는다" 주석을 고침(응답만 끊긴 경우는 2건이 됨, 요청 번호는 서버 장치가 생긴 뒤) |
| <a id="issue-bug-20"></a>ISSUE-BUG-20 | FE1 (+BE1) | 중간 | 진행 중 | 책 등록이 등록과 설정 저장 2번의 요청이다 | 두 번째가 실패하면 책은 남는데 실패로 보여, 다시 하면 중복되거나 409가 난다 | 앱 `readingApi.ts` `registerBook` | — | — | 앱 쪽은 PR 64로 main 병합(2026-11-29): 앱만 수정. 설정 저장이 실패하면 "책은 담았어요" 안내 후 책 상세로 이동, 409면 서재의 같은 책 바로가기. 한 요청으로 등록하는 API는 BE1 제안으로 남김. 엣지 케이스 추가(2026-11-28): 설정 저장을 한 번 더 보내고, 그래도 실패하면 저장하지 못한 값(현재 쪽·목표·공개, 지금은 비공개)을 알림. 검색 결과에 "내 서재에 있는 책" 표시. 서버에서 한 요청으로 받는 방안(②)은 BE1과 협의로 남음 |
| <a id="issue-bug-27"></a>ISSUE-BUG-27 | BE1 | 낮음 | 열림 | 일간 통계는 0~4시를 마지막 칸(21시)에 더하고, 월간은 세션마다 분을 버린다 | 새벽 기록이 21시에 보이고 월간 합이 작게 나온다 | `ReadingStatsService` | — | — |
| <a id="issue-data-3"></a>ISSUE-DATA-3 | BE1 (+BE2) | 낮음 | 열림 | 책 삭제 시 보상 데이터는 그대로 둔다 | `reading_session_rewards`·`reward_transactions`가 지워진 세션 번호를 가리킨 채 남는다 (받은 경험치·재화는 유지) | `BookService.deleteBook` | [reward/data](./domains/reward/data.md#삭제) | ASK-4 |
| <a id="issue-limit-1"></a>ISSUE-LIMIT-1 | BE1 | 중간 | 열림 | 서버는 독서 시간이 3분~2시간인지만 검증한다 | 앱 종료 화면은 측정 시간 이내로 막지만, 측정값이 없을 때나 API를 직접 부를 때는 실제보다 긴 시간이 저장될 수 있다 (쪽수·겹치는 세션은 ISSUE-SEC-3) | `ReadingSession.of` | [reading/rules](./domains/reading/rules.md#3-독서-세션) | — |
| <a id="issue-limit-3"></a>ISSUE-LIMIT-3 | BE1 | 낮음 | 열림 | 세션 목록 응답의 `status`·`currentPage`·`progressRate`는 회차에서 읽는다 | 저장 당시 값이 아니라 회차의 현재 값이 나온다 | `ReadingSessionResponse` | [reading/api](./domains/reading/api.md#get-apireading-recordsidsessions) | — |
| <a id="issue-limit-9"></a>ISSUE-LIMIT-9 | BE2 | 낮음 | 열림 | 상점 구매 중복 방지는 앱이 보낸 `ownedQuantity`와 서버의 보유 개수를 비교한다 (스펙 016) | 방어권 자동 차감과 겹치면 ① 자동 차감 뒤 예전 화면에서 구매하면 한 번 409가 난다 (다시 조회하면 살 수 있고 재화는 차감되지 않음) ② 구매가 처리된 뒤 자동 차감으로 개수가 원래대로 돌아오면 다시 보낸 요청을 막지 못한다 | `ShopService.purchase` | [reward/rules](./domains/reward/rules.md) | 016 | 스펙 016 requirements "범위 밖"의 한계. 여러 기기에서 개수가 우연히 같아지는 경우는 TODO-47(단일 기기 로그인)로 사라질 예정이라 제외 (일반 회원은 스펙 018, PR 69로 해결. 관리자는 여러 기기 허용). PR 57로 main에 들어옴 (2026-11-26). 도메인 문서 ⚠️ 표시는 PR 61로 추가 (reward/rules 5장). 캡스톤 기간에는 알려진 한계로 두고, 이후 구매 요청마다 고유 키(멱등 키)를 받는 방식으로 해결 예정 (BE2, 2026-12-05) |
| <a id="issue-bug-39"></a>ISSUE-BUG-39 | FE2 | 낮음 | 진행 중 | 부스터 위젯의 탭바 화면 목록(`TAB_BAR_PATHS`)에 랭킹이 없다 | 랭킹 화면에서 위젯이 하단 탭을 가릴 수 있다 | 앱 `BoosterFloatingWidget` | — | — | 2026-12-07 코드·docs 정리 점검. 코드로 확인, 화면 재현은 안 함. PR 121(2026-12-07): `TAB_BAR_PATHS`에 랭킹 추가, 웹 목 서버로 탭바 위에서 멈추는 것 확인 |
| <a id="issue-bug-40"></a>ISSUE-BUG-40 | FE2 | 낮음 | 진행 중 | D-day 목표 삭제가 웹에서는 확인 창 없이 실행된다 | 웹에서 삭제를 누르면 바로 지워진다 | 앱 `DdayScreen` | — | — | 2026-12-07 코드·docs 정리 점검. 코드로 확인, 웹 실행은 안 함. PR 121(2026-12-07): 웹에서 `window.confirm` 확인 뒤 삭제, 웹 목 서버로 취소·확인 확인 |
| <a id="issue-bug-41"></a>ISSUE-BUG-41 | FE1 (+BE1) | 낮음 | 열림 | 독서 종료 화면의 시간 수정은 1분부터 받고, 저장 전 확인도 0보다 큰지만 본다 | 서버는 3분 미만 세션을 거부한다. 3분 미만으로 고치면 저장 요청을 보낸 뒤에야 실패한다 | 앱 `ReadingRecordFields.tsx`, `useReadingEnd.ts` `getInputError` | [reading/rules](./domains/reading/rules.md#3-독서-세션) | — | — |
| <a id="issue-bug-42"></a>ISSUE-BUG-42 | BE3 (+백엔드 공통) | 낮음 | 열림 | 로그인·재설정 제한은 "이메일 + 클라이언트 IP"로 세고, IP는 `request.getRemoteAddr()`로 읽는다. 전달 헤더를 믿는 설정(`server.forward-headers-strategy`)이 없다 | 운영 서버는 nginx 뒤라 모든 요청의 IP가 같아 보인다. 제한이 사실상 이메일 단위가 되어, 다른 곳에서 실패한 시도 때문에 본인 로그인도 함께 막힐 수 있다 | `ClientAddress.java`, `LoginAttemptLimiter`, `application.properties` | [user/rules](./domains/user/rules.md#3-로그인비밀번호-재설정-제한) | — | nginx가 `X-Forwarded-For`를 넘기는지도 확인 필요 (저장소에 nginx 설정 없음) |

## 2. ⏳ 할 일

### 기능

| ID | 담당 | 할 일 | 상태 | 지금 구현 | 위치 | 문서 | 비고 |
|---|---|---|---|---|---|---|---|
| <a id="todo-2"></a>TODO-2 | BE1 | 세션 요청의 사진 저장 | 열림 | `photos` 받기만 하고 저장 안 함 (사진 저장소 없음). `photoVerificationId`는 스펙 004에서 연결됨 | `CreateReadingSessionRequest` | [reading/api](./domains/reading/api.md#post-apireading-sessions) |
| <a id="todo-4"></a>TODO-4 | BE1 | AI 기능 (독후감 피드백, 문장 인증) | 열림 | 없음. `book_reports.revision`만 준비. 책 추천은 TODO-27로 분리 | — | [review/rules](./domains/review/rules.md#3-독후감) |
| <a id="todo-6"></a>TODO-6 | BE2 (+FE1, BE1) | (확정) 주간 독서 랭킹, 레벨 해금 | 진행 중 (스펙 005) | 서버 랭킹 API 2개(경험치·독서 시간)는 main에 있음 (PR 35, 2026-11-26 병합). 레벨 해금은 레벨 구간 이름으로 완료 (스펙 025). 기획(2026-11-23): 전체 사용자 주간 독서 순위 화면을 새로 만들고 하단 탭에 랭킹 버튼 추가. 집계는 reading 세션을 port로 받음. 화면은 TODO-30으로 분리. 레벨 화면의 해금 혜택 표시는 ISSUE-BUG-16 | — | [reward/rules](./domains/reward/rules.md#2-경험치) | 랭킹 API 병합 완료 (PR 35). 스펙 005의 실제 DB 확인(10.1)·FE1 확인(10.2) 남음. 레벨 해금은 ASK-24 결정(2026-12-05)대로 레벨 구간 이름만 완료 (스펙 025, PR 107, 2026-12-06): `GET /api/rewards`의 `levelName`·`nextLevelName`·`nextLevelNameAt`과 레벨 화면 표시. 서재 테마 해금은 TODO-7, 칭호는 TODO-29. 정지 회원·관리자 제외(ASK-14, ASK-18)는 PR 35에 반영됨. 공개 전 결정: ISSUE-SEC-3. 보강: TODO-43 |
| <a id="todo-7"></a>TODO-7 | FE1 (+BE2) | 서재 꾸미기 저장·구매 | 열림 | 테마 3종이 기기에만 계정별로 저장됨 (PR 64) | 앱 `themeStore` | [reading/overview](./domains/reading/overview.md#현재-상태) | PR 64(2026-11-29 병합): 테마 저장 키에 계정(토큰의 사용자 번호)을 붙임. 서버 저장·구매는 그대로 남음 |
| <a id="todo-12"></a>TODO-12 | BE1 (+BE2, FE2) | 독서 통계 목표·D-day 완료 권수 연결 | 진행 중 (스펙 026) | 통계 `goalBooks`·`goalTarget` 항상 0, D-day 완료 권수는 사용자 입력 | `ReadingStatsService`, `DdayService` | [reading/api](./domains/reading/api.md#get-apimereading-stats), [dday/rules](./domains/dday/rules.md#1-목표) |
| <a id="todo-14"></a>TODO-14 | BE2 (+BE3) | 독후활동 이벤트 받기 | 열림 | `ReviewCreatedEvent` 등을 발행하지만 받는 곳 없음 (보상 연동용) | `review/application/event` | [review/overview](./domains/review/overview.md#다른-도메인과의-연결) |
| <a id="todo-28"></a>TODO-28 | BE2 (+FE2 상점, FE1 서재) | (아이디어) 랜덤박스 | 열림 | 없음. 상점에서 구매하면 확률로 피규어·트로피를 얻고 서재 상단에 배치. 확률은 ASK-8. TODO-7과 연결 | — | [reward/rules](./domains/reward/rules.md#5-상점) | 보류: (아이디어) 항목은 캡스톤 마무리 뒤 BM 설계 때 다시 검토 (2026-12-04 팀 합의) |
| <a id="todo-29"></a>TODO-29 | BE2 (+FE2) | (아이디어) 칭호 | 열림 | 없음. 칭호 획득·착용, 숨은 조건을 달성하면 히든 칭호. 조건은 ASK-8. BE2 부담이 크면 BE3 담당 검토 | — | — | 보류: (아이디어) 항목은 캡스톤 마무리 뒤 BM 설계 때 다시 검토 (2026-12-04 팀 합의) |
| <a id="todo-54"></a>TODO-54 | FE1 | (아이디어) 최소 독서 시간(3분)이 지나면 알림음 | 열림 | 없음. 독서 타이머가 3분(`MIN_READING_SECONDS`)을 넘으면 종료 버튼만 활성화되고 소리·진동 안내는 없다 | 앱 `ReadingStartScreen`, `TimerControls` | — | 소리 대신 진동, 무음 모드·백그라운드일 때 처리는 정하지 않음. 보류: (아이디어) 항목은 캡스톤 마무리 뒤 BM 설계 때 다시 검토 (2026-12-04 팀 합의) |
| <a id="todo-66"></a>TODO-66 | 프론트 공통 | (아이디어) 앱을 처음 켤 때 로딩 화면 | 열림 | 기본 스플래시(`expo-splash-screen`, 배경색 위 아이콘)만 있고 앱 안의 로딩 화면은 없음 | 앱 `_layout.tsx`, `app.json` | — | 화면 모양·표시 시간·무엇을 불러오는 동안 보일지는 정하지 않음. 보류: (아이디어) 항목은 캡스톤 마무리 뒤 BM 설계 때 다시 검토 (2026-12-04 팀 합의) |
| <a id="todo-67"></a>TODO-67 | FE1 | (아이디어) 독서 타이머 화면에서는 화면이 자동으로 잠기지 않게 | 열림 | 화면 꺼짐을 막는 처리가 없어 휴대폰의 자동 잠금 시간이 지나면 타이머 중에도 화면이 꺼진다 | 앱 `ReadingStartScreen` | — | 일시정지 중에도 유지할지, 설정으로 끌 수 있게 할지는 정하지 않음. 보류: (아이디어) 항목은 캡스톤 마무리 뒤 BM 설계 때 다시 검토 (2026-12-04 팀 합의) |
| <a id="todo-68"></a>TODO-68 | FE1 | (아이디어) 인상 깊은 문장을 쓸 때 입력 위치로 화면 올리기 | 열림 | 독서 종료 화면의 문장 입력칸을 눌러도 그 위치로 자동 스크롤하지 않는다 (공통 `KeyboardAvoidingView`는 iOS에서 여백만 줌) | 앱 `ReadingEndScreen`, `SentenceInput`, `ScreenContainer` | — | 올리는 정도, 여러 줄을 쓸 때 커서를 따라갈지는 정하지 않음. 보류: (아이디어) 항목은 캡스톤 마무리 뒤 BM 설계 때 다시 검토 (2026-12-04 팀 합의) |
| <a id="todo-69"></a>TODO-69 | FE1 (+BE1·BE3) | (아이디어) 한 번의 독서에서 인상 깊은 문장 여러 개 남기기 | 열림 | 독서 종료 화면의 입력칸이 하나이고 세션 저장 요청의 `sentence`도 하나라, 한 번의 독서에 문장 하나만 남는다. 문장 추가 API는 있지만 앱이 부르지 않음 | 앱 `ReadingEndScreen`, `SentenceInput`, 서버 `ReadingSessionService` | — | 타이머 중에도 쓸지, 세션 요청에 여러 문장을 담을지 문장 API를 따로 부를지는 정하지 않음. 보류: (아이디어) 항목은 캡스톤 마무리 뒤 BM 설계 때 다시 검토 (2026-12-04 팀 합의) |
| <a id="todo-70"></a>TODO-70 | FE1 (+BE1·BE3) | (아이디어) 사용자가 독서 기록을 확인하고 수정하기 | 열림 | 책 상세에는 독서 요약과 문장 목록(읽기 전용)만 있고 한 번씩의 기록 목록은 없음. 세션 수정 API는 없음. 문장 수정·삭제 API는 있지만 앱이 부르지 않음 | 앱 `BookDetailScreen`, 서버 `ReadingSessionController` | — | 수정할 항목(시간·쪽수·문장), 삭제 허용, 경험치·퀘스트·통계에 반영할지는 정하지 않음. 문장 수정 API를 지울지 묻는 ASK-26과 관련. 보류: (아이디어) 항목은 캡스톤 마무리 뒤 BM 설계 때 다시 검토 (2026-12-04 팀 합의) |
| <a id="todo-71"></a>TODO-71 | FE1 | (아이디어) 책을 바로 다른 서점 플랫폼으로 이동하는 API | 열림 | 없음. 책 검색·추천은 YES24 API를 쓰지만 서점 상품 페이지로 가는 주소를 응답에 담지 않고, 앱에도 서점으로 이동하는 버튼이 없다 | 서버 `Yes24Client`, `BookRecommendationService` | — | 연결할 서점(YES24 외 교보·알라딘 등), ISBN으로 주소를 만들지 서점 API 응답을 쓸지, 제휴 링크 여부는 정하지 않음. 보류: (아이디어) 항목은 캡스톤 마무리 뒤 BM 설계 때 다시 검토 (2026-12-04 팀 합의) |

### 개선

| ID | 담당 | 할 일 | 상태 | 지금 구현 | 위치 | 비고 |
|---|---|---|---|---|---|---|
| <a id="todo-15"></a>TODO-15 | 백엔드 공통 | 에러 코드 방식 통일 | 열림 | review는 이름, reward는 번호, reading은 HTTP 공통 코드 | [conventions/api](./conventions/api.md#5-에러-코드-표) |
| <a id="todo-16"></a>TODO-16 | BE1·BE2·BE3 | `X-User-Id` 헤더 제거 | 진행 중 | reading 컨트롤러가 헤더로 사용자를 받음 (필터가 토큰 사용자로 채움) | `JwtAuthenticationFilter` | BE2(2026-12-06): reward·dday 컨트롤러를 `CurrentUser.requireId()`로 바꿈 (PR 108 병합). 남은 것: reading(BE1), 모두 끝나면 필터의 헤더 넣기 제거 (담당 미정) |
| <a id="todo-17"></a>TODO-17 | BE1 | YES24 장애를 502로 | 열림 | 지금은 500 `INTERNAL_ERROR`. 호출 시간 제한(연결·읽기) 설정도 없어 함께 추가 필요 | `Yes24Client` |
| <a id="todo-18"></a>TODO-18 | 백엔드 공통 | DB 마이그레이션 도입 | 열림 | `ddl-auto=update` — 컬럼 삭제·이름 변경이 반영되지 않음. enum 값 추가·변경 때 이미 있는 CHECK 제약(`*_check`)도 바뀌지 않아, 오래된 DB(Supabase·로컬)에서만 저장이 실패함 (SQLState 23514). 예: `TransactionReason.PHOTO_CERTIFICATION` 추가 뒤 사진 인증 세션 저장 시 `reward_transactions_reason_check` 위반 → 보상 트랜잭션 전체 롤백·500. 도입 전까지는 enum을 바꾸면 해당 DB 제약도 SQL로 함께 고침 (enum 칸 10개) | `application.properties`, `@Enumerated` 필드 | 공유 DB(Supabase)의 `reward_transactions_reason_check`에 `PHOTO_CERTIFICATION`이 빠져 사진 인증 세션 보상이 500 → BE1이 SQL로 제약을 고침 (enum 5개와 같게, 2026-11-30). 고친 뒤 사진 인증 세션을 보내 500 없이 `PHOTO_CERTIFICATION` 보상 행이 저장되는 것을 확인함 |
| <a id="todo-23"></a>TODO-23 | BE1 | 독서 인증 429 임시 규칙 되돌리기 | 열림 | Gemini가 임시 API라 사용 한도 초과(429)면 `PASSED`(`ai_skipped`), 사진 인증 보상에서는 제외. 정식 AI API로 바꿀 때 둘 다 다시 정한다 | `GeminiRetryPolicy`, `CertificationVerifier`, `Certification.isRewardable` |
| <a id="todo-24"></a>TODO-24 | BE1 (+FE1) | AI 장애를 앱에 따로 알리기 | 열림 | AI 장애(시간 초과·다시 시도 실패)도 글자 부족과 같은 `UNVERIFIED`로 와서 앱은 "다시 찍어주세요"만 보여준다 | `GeminiPageTextExtractor`, 앱 `useReadingEnd` |
| <a id="todo-36"></a>TODO-36 | 공통 | 출시 준비 정리 | 진행 중 | 비밀번호 재설정 주소 기본값이 `localhost`. 앱 이름·번들 ID 정리 필요. 로그인·통계의 진행 로그와 안 쓰는 템플릿 화면·파일은 삭제함 (PR 50, 2026-11-28). 앱 시작 때 사용자 정보를 남기던 로그(`home.tsx`)도 삭제함 (PR 28). 템플릿 명령 `reset-project`와 스크립트·README 안내도 삭제함 (PR 65, 2026-11-29). 남은 것: 재설정 주소 기본값(서버), 앱 이름·번들 ID(팀 결정). 지금 `app.json`의 `name`이 `frontend`라 iOS 알림·알림 권한 창에 앱 이름이 "frontend"로 보이고, `ios.bundleIdentifier`가 없어 iOS 개발 빌드 때마다 물어본다 (iOS 시뮬레이터 확인, 2026-11-29) | `application.properties`, 앱 `app.json` |
| <a id="todo-37"></a>TODO-37 | 공통 | main 보호와 자동 검사(CI) | 열림 | main 보호와 CI 없음. PR 없는 직접 push가 있었음. known-issues 예외를 먼저 정해야 함. (Cursor 규칙은 [0013](./decisions/0013-remove-cursor-rules.md)에서 없앴고, issue-log 스킬에는 노션 `완료일` 칸이 들어감) | GitHub 설정 |
| <a id="todo-38"></a>TODO-38 | 백엔드 공통 | 핵심 로직 테스트 보강 | 진행 중 | BE3 몫(user·review)은 완료 (2026-11-25, `test/be3-core-tests`). BE2 몫(reward 상점 상품 넣기·랭킹 대상·세션·닉네임 읽기)은 PR 85로 main 병합 (2026-11-30, 테스트 14개). BE1 몫이 남음: 인증·통계·독서 기록 등 테스트가 없는 서비스가 있다는 보고 (TODO-21과 별개) | `backend/src/test` |
| <a id="todo-39"></a>TODO-39 | FE1·FE2·BE1·BE2·BE3 | 스펙 001·003·004 실기기 확인 | 진행 중 | 001은 실기기 확인 완료 (BE2, 2026-12-05: 8.1·8.3·8.4·8.5 통과. 8.1의 다시 들어가기는 앱에 길이 없어 8.5 다시 시도로 확인). 003·004 tasks에 4건·6건 남음. 004 5.1(사진 통과 → 완료 화면 +20 EXP)은 BE2가 실기기·공유 DB에서 확인함 (2026-12-05: 44분 독서 + 부스터 + 사진 = 44 + 30 + 20 = 94 EXP). tasks 체크는 담당 BE1이 함. 끝나면 스펙을 done으로 | [specs](./specs/README.md) |
| <a id="todo-43"></a>TODO-43 | BE2 | 주간 랭킹 서버 보강 (스펙 005, PR 35) | 진행 중 | ①② 해결 (PR 35, 2026-11-26 병합): 합계 0인 사용자를 집계에서 제외, H2에서 집계 쿼리 테스트 추가. ④ 해결 (PR 60, 2026-11-28 병합): 내 순위 계산이 다른 주 기록까지 읽던 쿼리를 회원표에서 세도록 수정. 남은 것: ③ 집계용 인덱스가 없음 — `reading_sessions.ended_at`, `reward_transactions`(`type`, `created_at`. 지금은 `user_id`만) (제안) | `RankingService`, `ReadingSessionTimeQueryRepository`, `RewardTransactionRepository` | ③ BE2 몫: `reward_transactions (type, created_at)` 인덱스 추가 (PR 96, main에 병합 2026-12-05. `ddl-auto=update`라 서버 시작 때 만들어짐). `reading_sessions (ended_at)`은 BE1 테이블이라 BE1에 제안 (2026-12-04). `(user_id, ended_at)`은 기존 `(user_id, started_at)`로 충분해 만들지 않음. 공유 DB(PostgreSQL)에 `idx_reward_transactions_type_created_at` 생성 확인 (BE2, 2026-12-06) |
| <a id="todo-57"></a>TODO-57 | BE1 | reading 코드·공통 문서 정리 | 열림 | 코드: `ReadingExceptionHandler`가 공통 처리와 중복, 안 쓰는 `ReadingStatsService.stats(userId)`(테스트만)·`GeminiPageTextExtractor.apiKey`, 낡은 `X-User-Id` 주석, Gemini 호출 코드 중복, ISBN 정규화 2곳, `TodayReadingService`가 review 저장소를 직접 사용, 남은 `.gitkeep`, 테스트용 lombok 설정. 문서: `overview.md`의 책 추천 미구현 표시, 린트 오류가 남았다는 설명, `architecture.md`의 최근 화면·모듈·port 누락, README의 Gemini 누락, `testing.md`의 환경변수·http 파일 누락, reading 책 삭제 설명, 스펙 000 상태와 완료 스펙의 design 빈 체크박스, ISSUE-BUG-27·SEC-3 표시, known-issues의 TODO-37 비고와 ISSUE-BUG-3 표 칸 | `com.chaekdami.reading`, `backend/build.gradle`, `docs/`, `AGENTS.md`, `README.md` | 2026-12-07 코드·docs 정리 점검. ISBN 정규화는 BE3와 함께. `X-User-Id` 제거 자체는 TODO-16 |
| <a id="todo-58"></a>TODO-58 | BE2 (+BE3) | reward·dday 코드·문서 정리 | 열림 | 코드: `GlobalExceptionHandler.handleReward`가 `handleBusiness`와 같음, reward 서비스가 `ReadingSession` 상수를 직접 참조, `DdayService`가 presentation DTO를 직접 사용, 서버가 무시하는 `DdaySaveRequest.records`. 문서: 상점 중복 구매 방지의 "앱 반영 전" 표시, dday 개요의 `ReadingRewardSettler` 누락, known-issues의 TODO-6 비고 | `com.chaekdami.reward`, `com.chaekdami.dday`, `docs/domains/reward`, `docs/domains/dday` | 2026-12-07 코드·docs 정리 점검. `records` 제거는 API 변경이라 스펙 필요 |
| <a id="todo-59"></a>TODO-59 | BE3 | user·review·reminder 코드·문서 정리 | 열림 | 코드: 안 쓰는 `ReviewLikeRepository.existsByReview_IdAndUserId`와 import, 신고 관리 서비스 2개 중복, `UserService` 비대(424줄), 메일 발신 계정이 설정 파일에 직접 적힘, `show_sql`이 기본으로 켜짐, 지난 `auth.http` 예시, `.gitignore`와 추적 파일 불일치, 남은 `.gitkeep`. 문서: 알림의 "병합 전" 표시, 여러 문서의 reminder 도메인 누락, 용어집의 블라인드 설명, user 개요의 상태 줄 중복, 스펙 014·018 상태 줄 | `com.chaekdami.user`, `com.chaekdami.review`, `application.properties`, `docs/domains/{user,review,reminder}` | 2026-12-07 코드·docs 정리 점검. 메일 계정을 환경변수로 옮기면 공용 서버에도 값 필요 (제안) |
| <a id="todo-60"></a>TODO-60 | BE1·BE2·BE3 | 백엔드 계층·패키지 구조 통일 | 열림 | application이 presentation DTO를 직접 참조(reading·dday·user), `result` 폴더·DTO 배치가 도메인마다 다름, AI port가 `infrastructure`에 있음, `config`와 `global/config`가 둘 다 있음 | `backend/src/main/java/com/chaekdami` | 2026-12-07 코드·docs 정리 점검. 큰 작업, 방식은 팀 합의 필요. TODO-15와 겹침 |
| <a id="todo-62"></a>TODO-62 | FE2 | FE2 안 쓰는 코드·이미지 삭제 | 열림 | 안 쓰는 이미지(`home/level-clock`·`shop-exp-1`·`shop-shield-1`, `shop/level-clock`), 나오지 않는 연속 일수 "+N일" 분기, 낡은 주석(`useReadingComplete`·`ReviewDetailScreen`·`reviewApi`) | 앱 `features/fe2`, `assets/images` | 2026-12-07 코드·docs 정리 점검 |
| <a id="todo-63"></a>TODO-63 | FE2 | FE2 경로·중복 코드 정리 | 열림 | 경로 문자열 직접 사용(`ROUTES` 미사용), 레벨 화면 라우트 2개, `app/home.tsx`에 화면 구현, 마이페이지가 API를 직접 호출, 확인 창 함수 4벌, 서버 오류 문구 추출 중복, 보상·퀘스트 타입 재선언, 퀘스트를 제목 문자열로 찾음 | 앱 `features/fe2`, `src/app` | 2026-12-07 코드·docs 정리 점검 |
| <a id="todo-64"></a>TODO-64 | FE2 | FE2 큰 화면 분리와 색상 통합 | 열림 | 700~1,570줄 화면 7개, 화면마다 색상 상수를 따로 선언 | 앱 `features/fe2/screens` | 2026-12-07 코드·docs 정리 점검. 큰 작업 |
| <a id="todo-72"></a>TODO-72 | 백엔드 공통 | 운영 nginx 설정 확인과 저장소 기록 | 열림 | 서버는 사진을 10MB(요청 12MB)까지 받지만 운영 nginx 설정이 저장소에 없어 요청 크기 제한(nginx 기본 1MB)을 모른다. 앱은 사진을 긴 변 1280px JPEG로 줄여 보내 보통 1MB보다 작다 | 운영 서버 nginx, `application.properties`, [deliverables/deployment](./deliverables/deployment.md) | ISSUE-BUG-42 확인과 함께 |

## 3. ❓ 질문

| ID | 담당 | 질문 | 관련 |
|---|---|---|---|
| <a id="ask-1"></a>ASK-1 | BE1 · 기획 | 초기 기획의 "독서 시간: 상태 변경 5분"은 무슨 뜻인가? | [reading/rules](./domains/reading/rules.md#3-독서-세션) |
| <a id="ask-2"></a>ASK-2 | BE1 · 기획 | 세션 최대 2시간을 유지하나? (지금은 넘기면 저장할 때 거부됨, ISSUE-LIMIT-5) | [reading/rules](./domains/reading/rules.md#3-독서-세션) |
| <a id="ask-3"></a>ASK-3 | BE1 · BE3 | 목록 페이지 번호를 통일하나? (review는 0부터, 도서 검색은 1부터) | [review/rules](./domains/review/rules.md#6-공통) |
| <a id="ask-4"></a>ASK-4 | BE1 · BE2 | 책을 삭제하면 보상 내역도 지우나? | ISSUE-DATA-3 |
| <a id="ask-8"></a>ASK-8 | BE2 · 기획 | 랜덤박스 확률표와 칭호·히든 칭호 획득 조건. 보류: TODO-28·29와 함께 BM 설계 때 다시 검토 (2026-12-04 팀 합의) | TODO-28, TODO-29 |
| <a id="ask-22"></a>ASK-22 | FE1 · BE1 · 기획 | 독서 목표의 "목표 페이지"는 무엇인가? 앱 등록 화면은 "n쪽까지"(현재 쪽보다 크고 전체 쪽 이하)로 받는데, 서버 `goalPage`는 "하루 목표 페이지"(1 이상)로 정의돼 있다. FE1 제안(2026-11-29): 앱의 "n쪽까지"로 맞추고 서버는 주석·docs·검증(현재 쪽보다 크고 전체 쪽 이하)만 고친다. 서버는 이 값으로 계산하지 않아 지금 틀린 결과는 없음. 기획 의도·BE1 답 대기 | TODO-32, 앱 `ReadingGoalSetting`, `ReadingRecord.changeGoal` |
| <a id="ask-25"></a>ASK-25 | 기획 · BE1 · BE3 (+FE1·FE2) | 관리자 기능(신고된 문장·리뷰·독후감 목록과 블라인드, 회원 조회·정지·역할 변경)을 앱 화면으로 만드나, 아니면 Swagger·DB로 처리하나? 만든다면 누가 하나? 서버 API 11개는 있고 앱은 부르지 않는다 (2026-12-06 등록, TODO-13) | TODO-13, [review/overview](./domains/review/overview.md#현재-상태) |
| <a id="ask-26"></a>ASK-26 | BE1 · BE3 (+FE1·FE2) | 앱이 부르지 않는 API 5개(독서 기록 단건 조회, 인증 목록 조회, 문장 수정, 독후감 단건 조회, `POST /api/auth/password/reset`)를 지우나, 남기나? 완독 API는 남기기로 이미 정함(TODO-13), 관리자 API는 ASK-25 (2026-12-07 등록) | TODO-57, TODO-59 |

## 4. 해결됨

| ID | 해결 | 날짜 | 스펙 |
|---|---|---|---|
| TODO-52 보상·D-day 날짜를 한국 시간 기준으로 맞추기 | 서버 시작 때 기본 시간대를 `Asia/Seoul`로 고정해 reading·보상·D-day 날짜를 한국 시간으로 맞춤, 하루는 0시에 바뀜 (PR 116, BE1·BE2 합의). 테스트 608개가 서버 시간대 한국·UTC 모두에서 통과. 공용 서버는 이 브랜치를 포함해 배포됨. 하루 기준을 새벽 4시로 옮기는 안은 다음 계획 (모든 파트가 걸려 스펙 필요) | 2026-12-08 | — |
| TODO-65 프론트 공통 정리 | 템플릿 파일(`constants/theme.ts`·`global.css`)·`hasReminderPermission`·`expo-device`·파일 있는 폴더의 `.gitkeep` 제거, API 주소 처리와 날짜·시간 포맷 중복 통합, 앱 README 교체 (PR 122). 내용이 같은 이미지 중복과 다른 미사용 패키지 후보는 이번에 제외. 앱 화면·개발 빌드 확인은 하지 않음 | 2026-12-07 | — |
| TODO-61 FE1 코드·문서 정리 | 안 쓰는 함수·상수·`ContractPendingError` 분기·`wall.webp` 삭제, 낡은 주석 정리, 스펙 008 상태 done (PR 122). 스펙 027은 화면 확인이 남아 in-progress | 2026-12-07 | — |
| TODO-56 가짜 AI를 테스트 코드로 옮기기 | 가짜 사진 글자 추출기·책 추천기를 테스트 폴더로 옮기고 서버 기본값을 `gemini`로 변경 (PR 120). 서버를 띄우려면 `GEMINI_API_KEY` 필요, `OCR_PROVIDER`·`RECOMMEND_PROVIDER`에 `mock`을 넣어 둔 환경은 지워야 함. 테스트는 키 없이 통과. 실제 키로 서버를 띄운 확인은 하지 않음 | 2026-12-07 | — |
| TODO-55 쓰지 않는 목업·더미 코드 정리 | 안 쓰는 이미지 42개, 독후감 Mock·부스터 테스트 모드·홈 로그인 건너뛰기, 지난 주석 제거 (PR 119). 꺼진 개발용 Mock API(서재·독서·커뮤니티·랭킹·사진 인증)는 개발 도구로 남기기로 함. 앱 화면 실행 확인은 하지 않음 | 2026-12-07 | — |
| TODO-13 앱에서 아직 안 쓰는 API 연결 | 커뮤니티 요약·항목·상세와 리뷰 삭제(FE1, PR 64), 독후감 삭제·공개 전환(PR 53·88), 문장 모음집(PR 102), 모든 기기에서 로그아웃(PR 111) 연결. 완독 수동 버튼은 두지 않고 자동 완독을 유지하며 완독 API는 서버에 남김 (FE1 결정). 관리자 API는 ASK-25. 문장 모음집·모든 기기 로그아웃의 실기기 확인은 남음 | 2026-12-07 | — |
| ISSUE-BUG-16 레벨 화면의 레벨표·혜택이 서버와 다름 | 서버가 `GET /api/rewards`에 레벨 구간 이름(`levelName`)과 다음 이름·시작 레벨을 내려주고, 레벨 화면이 그 값을 그대로 보여준다 (BE2·FE2, PR 107). 앱은 레벨표를 들고 있지 않음. 혜택은 이름만 (ASK-24) | 2026-12-06 | 025 |
| TODO-11 바코드 스캔 검색 | 검색창 바코드 버튼이 카메라(`expo-camera`)를 열고, 책 뒷면 ISBN-13(978·979로 시작)을 읽으면 그 숫자로 바로 검색 (FE1, PR 109). 서버·API 변경 없음. 카메라 플러그인이 추가돼 개발 빌드를 다시 만들어야 하고, 실기기 스캔·ISBN 검색 결과 확인 남음 | 2026-12-06 | — |
| ASK-24 레벨을 올리면 무엇을 해금하나 | 우선 레벨 구간마다 이름을 붙인다. 서버가 `GET /api/rewards`에 지금(과 다음) 레벨 이름을 내려주고 앱은 레벨표를 복사하지 않는다. 구간·이름은 BE2가 정한다. 상점 아이템은 재화로 이미 살 수 있어 제외, 서재 테마 해금은 나중에(TODO-7과 함께), 칭호는 TODO-29 (BE2 제안, FE2 동의). 구현은 TODO-6 | 2026-12-05 | — |
| ISSUE-LIMIT-4 보상 요청 기회가 독서 완료 화면뿐 | 보상 조회(`GET /api/rewards`)와 D-day 조회(`GET /api/dday`) 때 서버가 최근 7일 안에 끝나고 10분이 지난 3분 이상 미정산 세션을 한 번에 최대 10개 정산 (PR 94, BE2. 응답 형식 그대로, 실패해도 조회는 성공). 실기기 확인(2026-12-06): 보상 요청을 실패시킨 세션이 10분 뒤 홈·레벨 화면을 열 때 일일·주간 퀘스트·승급 보상까지 정산됨 | 2026-12-05 | [023](./specs/023-reward-settlement/) |
| ISSUE-BUG-6 독서가 부스터보다 길면 부스터 미적용 | 부스터는 책 읽는 동안에만 시간이 흐르고, 독서 중 부스터가 적용된 시간 비율만큼만 2배 (서버 PR 59, 앱 FE1 PR 74·FE2 PR 77). 실기기·공유 DB 재테스트 통과: 44분 독서·부스터 30분 → 44 + 30 + 사진 20 = 94 EXP, `remaining_seconds` 0 (BE2, PR 104) | 2026-12-05 | [009](./specs/009-booster-reading-time/) |
| TODO-5 주간 퀘스트 | 주간 퀘스트 3개(세션 5회·100분·200분), 한국 시간 월요일 시작, 달성 시 바로 지급 (PR 58). 공유 DB에서 `WEEKLY` 저장·제약, 주에 한 벌만 생성, 진행값 확인 (BE2, PR 104). 앱 화면은 FE2 확인(PR 95) | 2026-12-05 | [013](./specs/013-weekly-quest/) |
| ISSUE-BUG-17 통계에서 지난 기간을 볼 수 없음 | 서버 `GET /api/me/reading-stats`에 선택 쿼리 `date`(그 날짜가 속한 주·달·하루, 형식 오류·미래 날짜 400, 합계는 전체 누적), 앱 통계 화면에 이전·다음 기간 이동과 지난 기간 실패 시 다시 시도 (PR 101, FE2 +BE1). 실기기·실제 서버 확인 남음 | 2026-12-05 | [024](./specs/024-reading-stats-past-period/) |
| TODO-34 마이페이지 준비 중 항목 (프로필 편집·설정·고객센터·약관) | 닉네임 변경(API 스펙 010 PR #38, 앱 PR 50), 설정 모음 스크롤·앱 버전 표시(PR 89), 고객센터(메일 앱, 앱 버전 첨부)·이용약관(노션 공개 페이지) 버튼 연결(PR 99, FE2). 알림 설정은 스펙 014. 메일 앱·앱 안 브라우저는 실기기 확인 남음 | 2026-12-04 | [010](./specs/010-nickname-change/) |
| ASK-23 마이페이지 고객센터·약관을 무엇으로 하나 | 고객센터는 캡스톤까지 비밀번호 재설정 메일 주소(BE3)로 받고 이후 공용 주소로 변경 (BE3 답). 약관·처리방침은 노션 공개 페이지, 제출용 예시로 FE2가 작성하고 정식 출시 전 교체. Supabase는 AWS 서울 리전이라 DB 국외 이전 없음 (FE2·BE3, 2026-12-04) | 2026-12-04 | — |
| TODO-31 완독 후 독후감 UI 개선 | 독후감 작성·상세 화면에 책 제목·저자 표시, 저장하지 않고 나갈 때 확인, iOS 키보드가 입력칸을 가리지 않게, 저장·수정 안내 (FE2, PR 97). 키보드·Android 뒤로 가기는 실기기 확인 남음 | 2026-12-04 | — |
| ISSUE-BUG-38 미접속 알림 제목의 이모지가 깨져 보임 | 기기 글꼴에 따라 깨질 수 있어 미접속·복귀 알림 제목 6개에서 이모지를 빼고, 알림 문구에 이모지를 넣지 않기로 함 (BE3 결정, PR 93) | 2026-12-04 | — |
| ISSUE-DATA-4 로그아웃 뒤 이전 사용자 상태가 남음 | 서재 테마 계정별 저장(PR 64), 로그아웃 때 최근 검색어·적용 테마 비우기(PR 73, FE1). 로그인·로그아웃·세션 만료·탈퇴·비밀번호 변경·시작 때 토큰 없음·로그인 뒤 홈 이동 7곳에서 최상위 화면 기록을 한 화면으로 바꿈 (`resetRootTo`, PR 92, FE2). 웹에서 재현·확인, Android 실기기 뒤로 가기는 확인 전 | 2026-12-04 | — |
| TODO-49 보상 조회에 다음 레벨 승급 보상 재화 추가 | `GET /api/rewards`에 `nextPromotionReward`(서버 `LevelPolicy.promotionReward`와 같은 값) 추가 (PR 80), 앱 레벨 화면이 "다음 레벨에 오르면 재화 N개를 받아요."로 표시하고 값이 없으면 금액 없이 안내 (PR 90). 앱은 규칙을 복사하지 않음 | 2026-12-04 | [022](./specs/022-next-promotion-reward/) |
| TODO-46 (아이디어) 독서 알림의 여러 기기 동기화 | 아이디어 변경: 여러 기기 동기화는 만들지 않고 단일 기기 로그인(TODO-47)으로 대신함. 일반 회원은 한 기기에서만 로그인되므로, 다른 기기에서 로그인하면 이 기기의 예약은 앱을 다시 열어 401을 받을 때 모두 취소됨 (그 전까지는 옛 예약이 남을 수 있음) | 2026-11-30 | [018](./specs/018-single-device-login/) |
| ISSUE-BUG-28 책 저장 무결성 오류를 모두 중복으로 안내 | 서재 등록은 유니크 제약 `uk_books_user_id_item_id` 위반일 때만 409, 그 밖의 무결성 오류는 그대로 전달. 제목·저자·ISBN·출판사·출간일·표지 주소 255자 초과는 저장 전 400 (PR 76). 리뷰 쪽은 PR 29 | 2026-11-29 | — |
| TODO-27 LLM 책 추천 | 도서 검색 화면 최근 검색어 아래에 내 서재 기반 추천 최대 3권 (`GET /api/books/recommendations`). Gemini 후보를 YES24에서 실제 책으로 확인, 서재 책 제외, 같은 시리즈 최대 1권, 사용자별 캐시. 환경변수 `RECOMMEND_PROVIDER=gemini` 필요(기본 mock) (PR 75) | 2026-11-29 | [020](./specs/020-book-recommendation/) |
| ISSUE-BUG-24 사진 재사용 확인 범위 | 재사용 비교를 세션에 연결된 내 `PASSED` 인증 최근 50건으로 한정. 세션에 쓰지 않은 인증과 `FAILED`·`UNVERIFIED` 인증은 비교하지 않음 (PR 71) | 2026-11-29 | [017](./specs/017-certification-duplicate-linked/) |
| TODO-47 단일 기기 로그인 | 일반 회원(`USER`)이 로그인하면 다른 기기의 세션을 모두 끊음 (`token_version` 증가 + Refresh Token 전부 삭제). 기존 기기는 일반 401, 로그인 전 확인 없음, 관리자는 여러 기기 허용, 로그인 실패 때는 유지. 독서 중 세션 종료 처리는 TODO-50 (PR 69) | 2026-11-29 | [018](./specs/018-single-device-login/) |
| TODO-51 재발급 직후 교체된 Refresh Token 잠깐 허용 | 교체된 지 3분 안의 첫 재요청은 그때 내준 토큰이 아직 쓰이지 않았으면 새로 발급하고 그 토큰은 지움. 두 번째·3분 뒤·내준 토큰이 쓰인 뒤는 재사용 감지 (`refresh_tokens.replaced_by_id`·`grace_used_at`, PR 69) | 2026-11-29 | [018](./specs/018-single-device-login/) |
| TODO-8 독서 독려 알림 (기기 로컬) | 앱이 서버의 알림용 상태(`GET /api/me/reminder-status`)로 오늘·내일 알림(저녁·연속 독서·주말 아침·주간 목표 임박·주간 마무리)을 기기에 예약. 앱 시작·복귀, 독서 저장·보상, 로그인 때 다시 예약, 로그아웃·탈퇴·세션 만료 때 취소. 마이페이지 알림 설정(켜기·이른 아침·늦은 저녁 끄기·주간 목표, `PUT /api/me/reminder-settings`, `reminder_settings` 테이블). Android 개발 빌드 확인, iOS 개발 빌드는 확인 안 함 (PR 67) | 2026-11-29 | [014](./specs/014-reading-reminder/) |
| TODO-42 미접속 사용자 복귀 알림 (기기 로컬) | 앱을 열 때마다 미접속 2·4·6일째와 복귀 8·14·30일째 알림을 단계별 문구로 미리 예약 (PR 67). 여러 기기 동기화는 TODO-46 | 2026-11-29 | [014](./specs/014-reading-reminder/) |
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
| ISSUE-LIMIT-5 2시간 상한 | 타이머가 2시간에 멈추고 안내, 종료 화면 입력도 2시간까지 (`MAX_READING_SECONDS`, PR 64). 상한 유지는 ASK-2. 부스터 계산과 맞음 (BE2 코드 확인, 2026-12-05): 서버는 2시간을 넘는 세션을 받지 않고 부스터는 독서 시간 안에서만 쓰며(`UserBuff.consume`), 앱 위젯도 2시간으로 잘린 타이머 값(`readingElapsedSeconds`)으로 줄어 2시간에 함께 멈춘다. 2시간을 넘는 남은 부스터 시간은 다음 독서로 넘어간다 | 2026-11-29 | — |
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
| ISSUE-BUG-33 부스터 사용 재시도 시 중복 사용 | 서버가 `ownedBoosters`를 서버의 부스터 보유 개수와 비교해 다르면 409 `REWARD_008` (PR 79, JSON 정수만), 앱이 화면의 보유 개수를 보내고 실패하면 다시 조회해 안내 (PR 55). H2로 재시도·동시 사용 확인, 실제 서버의 409·기기 미확인 | 2026-11-30 | [015](./specs/015-booster-use-once/) |
| TODO-22 안 쓰는 메서드 정리 | `DdayService.markTodayRead` 삭제 (`markRead`로 대체됨), `RewardService.createAccount`는 테스트가 보상 계정 준비에 써서 남기고 용도 주석 추가 (PR 82). 다른 파트 코드(`ReviewLikeRepository.existsByReview_IdAndUserId`, `BookReportReader.find`, 완독 이벤트 주석)는 건드리지 않음 | 2026-11-30 | — |
| ISSUE-BUG-34 마이페이지 글씨가 배경과 겹침 | 프로필 글씨 뒤에 밝은 반투명 패널, 퀘스트 글씨를 그림의 빈 영역으로 이동 (PR 56). 웹 320·375·430 폭에서 확인, iOS 미확인 | 2026-11-28 | — |
| ISSUE-BUG-35 상점 구매 재시도 시 중복 구매 | 서버가 `ownedQuantity`를 비교해 다르면 409 `SHOP_002` (PR 57), 앱이 그 상품의 보유 개수를 보내고 실패하면 다시 조회해 안내 (PR 56). 가짜 서버로 확인, 실제 서버의 409·기기 미확인. 남은 한계는 ISSUE-LIMIT-9 | 2026-11-28 | [016](./specs/016-shop-purchase-once/) |
| ASK-17 독서 중 세션이 끝날 때 | 바로 로그인 화면으로 이동한다. 독서 시간·종료 화면 입력은 FE1이 기기에 계정별로 보관하고 다시 로그인하면 이어서 하기를 묻는다 (fix/fe1-reading-bugs). 이동 직전 FE2가 "세션 종료" 알림을 보내면 FE1이 바로 저장하고, 지금 뜨는 나가기 확인 창은 건너뛴다 (TODO-50). PR 28을 먼저 병합한다 (FE1·FE2 결정) | 2026-11-28 | — |
| ASK-13 재발급 응답이 끊긴 뒤 교체된 토큰이 다시 오면 | 서버가 교체된 지 짧은 시간(제안: 1분) 안에 같은 토큰이 다시 오면 도난으로 보지 않고 새로 발급한다 (BE3 동의, FE2 제안). 앱은 바꾸지 않고 PR 28을 먼저 병합한다. 할 일은 TODO-51 | 2026-11-28 | — |
| ISSUE-BUG-11 앱 시작 때 재발급 없이 로그인 확인 | 앱 시작 때 `/api/me`도 공용 요청 도구로 보내 Access Token이 만료되면 재발급 뒤 다시 확인 (PR 28). 가짜 서버로 확인, 출시용 빌드·기기 미확인 | 2026-11-28 | — |
| ISSUE-BUG-12 재발급 실패 때 세션 처리 | 재발급이 거절되면 토큰을 지우고 로그인 화면으로 이동, 네트워크 오류는 토큰을 지우지 않음, `/api/auth/` 요청은 재발급 제외 (PR 28). 응답이 끊긴 뒤 교체된 토큰 문제는 TODO-51, 이동 직전 독서 기록 저장은 TODO-50 | 2026-11-28 | — |
| ISSUE-BUG-31 재발급 중 로그아웃·새 로그인 | 토큰 저장을 순서대로 처리하고 세션 번호를 붙여, 끝난 세션의 재발급 결과는 버리고 그 세션의 토큰만 지움 (PR 48). 가짜 서버로 확인 | 2026-11-28 | — |
| ISSUE-BUG-32 D-day 저장 중 입력 창 닫힘 | 저장 중에는 입력 창을 닫지 않고 닫기 버튼을 막음 (PR 48) | 2026-11-28 | — |
| ISSUE-LIMIT-7 앱 시작 오류 화면에 다시 시도 없음 | 서버 연결 오류 화면에 "다시 시도" 버튼 추가 (PR 48) | 2026-11-28 | — |
| TODO-45 기존 ESLint 오류·경고 정리 | FE2 오류(PR 51·52), 공용 오류(PR 50), FE1 오류 16건(PR 64), FE2·공용 경고 11건(PR 65)을 정리해 main@1ba88c7에서 `eslint .` 오류·경고 0건. 서버 조회를 시작하는 effect 등 몇 곳은 이유를 적고 규칙 예외. 오류가 실제 버그였는지는 확인하지 않음 | 2026-11-29 | — |
| TODO-48 부스터 위젯 가장자리 애니메이션 | 손을 떼면 0.2초 동안 가장자리로 미끄러지고, 미끄러지는 중에 잡으면 그 자리에서 이어서 끈다 (PR 65). 웹에서 확인, 기기 미확인 | 2026-11-29 | — |
| TODO-53 마이페이지 종 버튼 연결 | 종 버튼이 "준비 중" 안내 대신 알림 설정 화면(스펙 014)을 연다 (PR 78). 받은 알림 목록 화면은 만들지 않음(알림은 기기 로컬 예약). 웹에서 확인, 기기 미확인 | 2026-11-30 | — |
| ISSUE-BUG-37 알림 권한을 아직 묻지 않았는데 꺼짐으로 안내 | 권한 상태를 허용·아직 묻지 않음·거부로 나눠(`getReminderPermissionState`), 아직 묻지 않음이면 앱 권한 창을 띄우는 안내, 거부면 휴대폰 설정 안내. 앱으로 돌아올 때 다시 확인 (PR 81). FE2가 직접 기기 확인 뒤 병합 | 2026-11-30 | — |
| TODO-19 reward ↔ dday 직접 참조 정리 | reward는 port `DdayCalendar`(구현 `RewardDdayCalendar` → `DdayCalendarService`)로 달력을 읽고 쓰고, dday는 port `StreakReader`(구현 `DdayStreakReader` → `StreakService`)로 방어권 정산·연속 일수를 읽는다. 같은 트랜잭션, 동작 변화 없음 (PR 83) | 2026-11-30 | — |
| ISSUE-LIMIT-8 D-day 목표 덮어쓰기 | 여러 기기 문제는 단일 기기 로그인(스펙 018)으로 해소. 저장 응답이 끊긴 경우는 앱에서 처리: 저장 실패·응답 끊김 때 목록을 다시 불러오고, 저장하려던 목록과 같으면 저장 성공으로 처리, 다르면 실패 안내 (PR 87, BE2·FE2 결정). 서버 수정 없음. 웹 가짜 서버로 확인, 기기 미확인 | 2026-11-30 | — |
| TODO-50 세션이 끝날 때 독서 기록 즉시 저장 | 토큰을 지우기 전에 세션 종료 알림(`sessionEvents`)을 보내, 독서 시작·종료 화면이 기록을 바로 보관하고 나가기 확인 창 없이 떠남 (PR 86, FE2가 FE1 화면까지). 웹 가짜 서버로 확인, 기기 미확인 | 2026-11-30 | — |
