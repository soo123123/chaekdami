> 기준: main@cac7097 · 최종 확인: 2026-12-15 · 담당: 전체

# 요구사항 추적표 (RTM)

기능 요구사항(FR)과 비기능 요구사항(NFR)이 유스케이스 · API · 화면 · 테스트 중 어디에 이어지는지 한 표로 본다. 새 ID는 만들지 않고, 다른 문서에 정의된 ID를 잇기만 한다.

## 읽는 법

| 열 | 뜻 | ID를 정의한 곳 |
|---|---|---|
| FR ID · 요구사항 · 상태 | 요구사항과 구현 상태 (✅ 구현 · ⏳ 미구현). 상태는 요구사항 정의서 그대로다 | [requirements.md](./requirements.md) |
| UC | 그 FR을 "관련 FR"로 적은 유스케이스 | [use-cases.md](./use-cases.md) 3절 목록 |
| API | 그 FR을 처리하는 서버 API (메서드 + 경로) | 도메인 api.md: [user](../domains/user/api.md) · [reading](../domains/reading/api.md) · [review](../domains/review/api.md) · [reward](../domains/reward/api.md) · [dday](../domains/dday/api.md) · [reminder](../domains/reminder/api.md) |
| 화면 | 위 API를 호출하는 화면. 화면 정의서의 "호출 API"가 FR의 API와 겹치면 잇는다 | [screens.md](./screens.md) |
| 테스트 | 그 FR의 규칙·클래스를 검증하는 테스트 케이스 | [test-cases.md](./test-cases.md) |
| 비고 | 연결의 한계, 간접 연결, 판단 근거. 문서끼리 명확히 이어지지 않아 판단한 연결은 "(추정)" | — |

- 빈칸 `—`은 연결된 것이 없다는 뜻이다. 역방향 확인(3절)에서 다시 모은다.
- 화면 열은 앱 화면(`SCR-NN`)만 센다. 화면이 아닌 공통 요소(`CMP-NN`)는 비고에 적는다.
- 테스트 열은 그 규칙을 직접 검증하는 TC만 적는다. 전체 흐름을 지나가며 간접 실행하는 `TC-COM-02`(조회 API 30여 개 호출)는 넣지 않았다.
- API 경로의 경로 변수 이름은 도메인 api.md를 따른다. 화면 정의서는 같은 자리를 `{id}`로 줄여 쓴다.
- 이 표는 연결만 적는다. 규칙 수치·세부 동작은 각 ID의 원본 문서를 본다.

## 1. 순방향 추적표 (FR → UC → API → 화면 → 테스트)

### 1.1 USER — 회원과 인증

| FR ID | 요구사항 | 상태 | UC | API | 화면 | 테스트 | 비고 |
|---|---|---|---|---|---|---|---|
| FR-USER-01 | 이메일·비밀번호·닉네임으로 가입 | ✅ | UC-01 | `POST /api/auth/signup` | SCR-02 | TC-USER-08 | 비밀번호 문자 종류·금지 문자·닉네임 형식 같은 입력 규칙은 자동 테스트 없음 (수동 `auth.http`) |
| FR-USER-02 | 로그인, 토큰 발급, 정지 계정 거절 | ✅ | UC-02 | `POST /api/auth/login` | SCR-01, SCR-02 | TC-USER-01, TC-USER-10, TC-USER-14, TC-COM-03, TC-COM-04 | SCR-02는 가입 직후 바로 로그인 |
| FR-USER-03 | Refresh Token 재발급·회전·재사용 감지 | ✅ | UC-03 | `POST /api/auth/refresh` | 전체 화면 (`apiClient` 자동) | TC-USER-05, TC-USER-06 | 화면 정의서는 자동 재발급을 화면별 표에서 뺐다 |
| FR-USER-04 | 이 기기·모든 기기 로그아웃 | ✅ | UC-04 | `POST /api/auth/logout`, `POST /api/auth/logout-all` | SCR-21 | TC-USER-04, TC-USER-06 | |
| FR-USER-05 | 일반 회원 단일 기기 로그인 | ✅ | UC-02 | `POST /api/auth/login` | SCR-01 | TC-USER-07 | |
| FR-USER-06 | 현재 비밀번호 확인 후 변경, 모든 세션 종료 | ✅ | UC-06 | `POST /api/auth/password` | SCR-21 | TC-USER-04 | TC는 변경 때 `token_version` +1만 확인. 현재 비밀번호 확인은 수동 `auth.http` |
| FR-USER-07 | 메일 링크로 비밀번호 재설정, 가입 여부 숨김 | ✅ | UC-05 | `POST /api/auth/password/reset-request`, `POST /api/auth/password/reset`, `GET /email/reset`, `POST /email/reset` | SCR-03, SCR-28 | TC-USER-11, TC-USER-12, TC-COM-05 | 재설정 웹 페이지(`EmailPageController`) 자체는 테스트 없음 |
| FR-USER-08 | 내 정보 보기, 닉네임 변경 | ✅ | UC-06 | `GET /api/me`, `PATCH /api/me` | SCR-04, SCR-21 | TC-USER-09, TC-USER-13 | 닉네임 변경 창은 CMP-06 |
| FR-USER-09 | 비밀번호 확인 후 탈퇴, 모든 도메인 데이터 삭제 | ✅ | UC-07 | `DELETE /api/me` | SCR-21 | TC-USER-13, TC-READ-04, TC-REV-13, TC-RWD-18, TC-DDAY-03, TC-REM-03 | 도메인마다 삭제 TC가 따로 있다 |

### 1.2 READ — 서재·독서·통계

| FR ID | 요구사항 | 상태 | UC | API | 화면 | 테스트 | 비고 |
|---|---|---|---|---|---|---|---|
| FR-READ-01 | YES24 도서 검색과 상세 | ✅ | UC-08 | `GET /api/books/search`, `GET /api/books/search/{itemId}` | SCR-07, SCR-08, SCR-09 | — | `BookSearchService`·`Yes24Client` 테스트 없음 (test-cases 4절) |
| FR-READ-02 | 바코드(ISBN-13)로 검색 | ✅ (앱) | UC-08 | `GET /api/books/search` | SCR-07 | — | 앱이 읽은 ISBN을 검색어로 넣는다. 서버 API는 FR-READ-01과 같다. 프론트 자동 테스트 없음 |
| FR-READ-03 | 검색한 책 등록, 같은 YES24 책 중복 금지, 1회차 생성 | ✅ | UC-09 | `POST /api/books`, `GET /api/books` | SCR-07, SCR-09 | TC-READ-01, TC-READ-02 | 등록 때 1회차 생성은 테스트 없음. SCR-07은 `GET /api/books`로 이미 있는 책을 표시 |
| FR-READ-04 | 직접 등록 | ✅ | UC-09 | `POST /api/books` | SCR-10 | TC-READ-02 | TC-READ-02의 글자 수 규칙은 검색 등록과 직접 등록에 함께 쓰인다 (추정). 필수값(제목·쪽수) 검사는 테스트 없음 |
| FR-READ-05 | 서재 목록·필터, 상세, 삭제(관련 데이터 포함) | ✅ | UC-10 | `GET /api/books`, `GET /api/books/{bookId}`, `GET /api/books/{bookId}/reading-records`, `DELETE /api/books/{bookId}` | SCR-05, SCR-11 | TC-READ-03, TC-REV-13 | 상태 필터는 테스트 없음 |
| FR-READ-06 | 회차의 현재 페이지·목표·메모·공개 여부 수정 | ✅ | UC-10 | `PATCH /api/reading-records/{id}`, `GET /api/reading-records/{id}` | SCR-09, SCR-10, SCR-11 | — | `ReadingRecordService`·`ReadingRecord` 테스트 없음. `GET /api/reading-records/{id}`를 부르는 화면은 없다 |
| FR-READ-07 | 마지막 쪽이면 자동 완독, 다회독 | ✅ | UC-11, UC-14 | `POST /api/reading-sessions`, `POST /api/reading-records/{id}/complete`, `POST /api/books/{bookId}/reading-records` | SCR-11, SCR-13 | — | 자동 완독·진행 중 회차 1개(409)는 테스트 없음. 완독 처리 API는 앱이 쓰지 않는다 (세션 저장으로 완독). SCR-11은 "다시 읽을까요?" 확인, 새 회차 생성은 SCR-13 |
| FR-READ-08 | 타이머 세션 저장, 시간 범위 검사 | ✅ | UC-11 | `POST /api/reading-sessions`, `GET /api/reading-records/{id}/sessions` | SCR-12, SCR-13, SCR-11 | TC-READ-05 | 세션 페이지 범위 검사는 테스트 없음 |
| FR-READ-09 | 세션과 문장을 한 트랜잭션으로 저장 | ✅ | UC-11 | `POST /api/reading-sessions` | SCR-13 | TC-READ-07, TC-REV-01 | TC-REV-01은 세션의 빈 문장을 건너뛰는 규칙 |
| FR-READ-10 | 사진 독서 인증(AI 판정, 사진 재사용 금지) | ✅ | UC-12 | `POST /api/reading-records/{id}/certifications`, `GET /api/reading-records/{id}/certifications` | SCR-13 | TC-READ-06, TC-READ-09, TC-READ-10, TC-COM-06 | 인증 목록 조회 API를 부르는 화면은 없다. 글자 수·쪽 번호·유사도 계산 자체는 테스트 없음 |
| FR-READ-11 | 오늘 요약, 주·월·하루 통계, 지난 기간 이동 | ✅ | UC-16 | `GET /api/me/reading-today`, `GET /api/me/reading-stats` | SCR-04, SCR-12, SCR-22, SCR-25 | TC-READ-08 | 오늘 독서 분 반올림(`TodayReadingService`)은 테스트 없음 |
| FR-READ-12 | AI 추천 도서 | ✅ | UC-15 | `GET /api/books/recommendations` | SCR-07 | TC-READ-11, TC-READ-12 | |
| FR-READ-13 | 재던 시간·입력값 기기 보관, 이어서 하기 | ✅ (앱) | UC-11 | — (앱 기기 저장) | SCR-05, SCR-12, SCR-13 | — | 이어서 하기 안내는 CMP-05. 프론트 자동 테스트 없음 |
| FR-READ-14 | 세션 사진·직접 등록 표지 저장 | ⏳ | — | — | — | — | [TODO-2](../known-issues.md#todo-2). SCR-10의 표지 사진은 "준비 중" |
| FR-READ-15 | 서재 테마 서버 저장·구매 | ⏳ | — | — | — | — | [TODO-7](../known-issues.md#todo-7). 지금은 SCR-06이 기기에만 저장 (API 없음) |
| FR-READ-16 | 통계 목표 달성 값을 실제 목표와 연결 | ⏳ | — | — | — | — | [TODO-12](../known-issues.md#todo-12) |

### 1.3 REVIEW — 독후 활동·커뮤니티

| FR ID | 요구사항 | 상태 | UC | API | 화면 | 테스트 | 비고 |
|---|---|---|---|---|---|---|---|
| FR-REVIEW-01 | 회차 문장 추가·수정·삭제 (완독 전에도) | ✅ | UC-17 | `POST /api/reading-records/{readingRecordId}/sentences`, `GET /api/reading-records/{readingRecordId}/sentences`, `PATCH /api/sentences/{sentenceId}`, `DELETE /api/sentences/{sentenceId}` | SCR-11, SCR-13 | TC-REV-01 | 앱은 문장을 세션 저장(SCR-13)으로만 추가하고 목록만 본다. 수정·삭제 화면은 없다 (screens.md "앱 화면이 없는 기능") |
| FR-REVIEW-02 | 회차별 모음집, 내 모음집 목록, 공개는 회차 설정 | ✅ | UC-18 | `GET /api/reading-records/{readingRecordId}/sentence-collection`, `GET /api/me/sentence-collections`, `PATCH /api/reading-records/{id}` | SCR-19, SCR-20, SCR-11 | TC-REV-02 | 공개 여부는 독서 API로 바꾼다 (SCR-11 설정) |
| FR-REVIEW-03 | 완독 후 리뷰(별점+한줄평) 작성·수정·삭제 | ✅ | UC-17 | `POST /api/books/{bookId}/review`, `GET /api/books/{bookId}/review`, `PATCH /api/reviews/{reviewId}`, `DELETE /api/reviews/{reviewId}` | SCR-14, SCR-17 | TC-REV-03, TC-REV-04, TC-REV-05 | SCR-17은 통합 저장(FR-REVIEW-05)으로 리뷰를 함께 보낸다 |
| FR-REVIEW-04 | 완독 후 회차 독후감 작성·수정·공개·삭제 | ✅ | UC-17 | `GET /api/book-reports/{bookReportId}`, `PATCH /api/book-reports/{bookReportId}`, `DELETE /api/book-reports/{bookReportId}` | SCR-17, SCR-18 | TC-REV-06 | 작성은 통합 저장 API로 한다. 단건 조회 API를 부르는 화면은 없다 |
| FR-REVIEW-05 | 리뷰·독후감 통합 조회·저장 | ✅ | UC-17 | `GET /api/reading-records/{readingRecordId}/review`, `PUT /api/reading-records/{readingRecordId}/review` | SCR-11, SCR-16, SCR-17, SCR-18 | TC-REV-07 | |
| FR-REVIEW-06 | ISBN 공개 한줄평 목록과 별점 통계 | ✅ | UC-19 | `GET /api/reviews`, `GET /api/reviews/rating-summary` | SCR-14 | TC-REV-08 | TC-REV-08은 별점 통계만 직접 확인. 목록 페이지 `size` 검사는 테스트 없음 |
| FR-REVIEW-07 | 남의 한줄평 좋아요·취소 | ✅ | UC-19 | `PUT /api/reviews/{reviewId}/like`, `DELETE /api/reviews/{reviewId}/like` | SCR-14 | TC-REV-08, TC-REV-10 | TC-REV-10은 동시 좋아요 |
| FR-REVIEW-08 | 한줄평·공개 독후감·공개 문장 신고, 하루 한도 | ✅ | UC-21 | `POST /api/reviews/{reviewId}/reports`, `POST /api/book-reports/{bookReportId}/reports`, `POST /api/sentences/{sentenceId}/reports` | SCR-14 | TC-REV-08, TC-REV-09, TC-REV-12 | |
| FR-REVIEW-09 | 신고 기준 이상 자동 블라인드, 정지 회원 글 숨김 | ✅ | UC-21 | 위 신고 API (서버 처리), `GET /api/reviews`, `GET /api/books/{bookId}/community/entries` | SCR-14 | TC-REV-08, TC-REV-12 | 자동 블라인드는 신고 API 안에서 일어나고, 숨김은 목록 조회에 반영된다. 화면 연결은 이 경로로 판단 (추정) |
| FR-REVIEW-10 | 완독자 커뮤니티 (미완독은 요약만) | ✅ | UC-20 | `GET /api/books/{bookId}/community`, `GET /api/books/{bookId}/community/entries`, `GET /api/books/{bookId}/community/entries/{readingRecordId}` | SCR-14 | TC-REV-11, TC-REV-12 | |
| FR-REVIEW-11 | AI 독후감 피드백 | ⏳ | — | — | — | — | [TODO-4](../known-issues.md#todo-4) |
| FR-REVIEW-12 | AI 문장 인증 | ⏳ | — | — | — | — | [TODO-4](../known-issues.md#todo-4) |
| FR-REVIEW-13 | 독후 활동 보상 연결 | ⏳ | — | — | — | — | [TODO-14](../known-issues.md#todo-14) |

### 1.4 REWARD — 경험치·퀘스트·상점·랭킹

| FR ID | 요구사항 | 상태 | UC | API | 화면 | 테스트 | 비고 |
|---|---|---|---|---|---|---|---|
| FR-REWARD-01 | 재화·경험치·레벨·연속 일수·아이템·다음 승급 보상 조회 | ✅ | UC-24 | `GET /api/rewards` | SCR-04, SCR-16, SCR-21, SCR-25, SCR-27 | TC-RWD-05, TC-RWD-08 | 부스터 위젯 CMP-02도 같은 API |
| FR-REWARD-02 | 세션마다 한 번 독서 완료 보상, 재요청은 처음 내역 | ✅ | UC-13 | `POST /api/rewards/reading-sessions/{readingSessionId}` | SCR-16 | TC-RWD-01, TC-RWD-17 | |
| FR-REWARD-03 | 사진 인증 통과 세션 추가 경험치 | ✅ | UC-13 | `POST /api/rewards/reading-sessions/{readingSessionId}` | SCR-16 | TC-RWD-01, TC-RWD-02 | 인증 자체는 SCR-13 (FR-READ-10) |
| FR-REWARD-04 | 레벨업·승급 보상, 쪽수 경험치 상한 | ✅ | UC-13 | `POST /api/rewards/reading-sessions/{readingSessionId}` | SCR-16 | TC-RWD-04, TC-RWD-05 | |
| FR-REWARD-05 | 일일 퀘스트 출제, 달성 즉시 보상 | ✅ | UC-13, UC-24 | `GET /api/quests`, `POST /api/rewards/reading-sessions/{readingSessionId}` | SCR-04, SCR-16, SCR-21, SCR-26 | TC-RWD-10, TC-RWD-12 | TC-RWD-12는 퀘스트 기본 데이터 |
| FR-REWARD-06 | 주간 퀘스트, 달성 즉시 보상 | ✅ | UC-13, UC-24 | `GET /api/quests`, `POST /api/rewards/reading-sessions/{readingSessionId}` | SCR-04, SCR-16, SCR-21, SCR-26 | TC-RWD-11 | |
| FR-REWARD-07 | 방어권·부스터 구매, 중복 처리 방지 | ✅ | UC-25 | `GET /api/shop/items`, `POST /api/shop/items/{itemId}/purchase` | SCR-27, SCR-04 | TC-RWD-13, TC-RWD-12 | SCR-04는 상품 목록만 조회. TC-RWD-12는 상품 기본 데이터 |
| FR-REWARD-08 | 부스터 사용, 중복 처리 방지 | ✅ | UC-26 | `POST /api/rewards/boosters/use` | SCR-04 | TC-RWD-06, TC-RWD-07 | 남은 시간 표시는 CMP-02 |
| FR-REWARD-09 | 받지 못한 보상을 보상·D-day 조회 때 정산 | ✅ | UC-13, UC-24, UC-28 | `GET /api/rewards`, `GET /api/dday` | SCR-04, SCR-21, SCR-24, SCR-25 | TC-RWD-03 | |
| FR-REWARD-10 | 주간 경험치·독서 시간 랭킹 | ✅ | UC-27 | `GET /api/rewards/rankings/weekly/experience`, `GET /api/rewards/rankings/weekly/reading-time` | SCR-15 | TC-RWD-15, TC-RWD-16 | |
| FR-REWARD-11 | 랜덤박스 | ⏳ | — | — | — | — | [TODO-28](../known-issues.md#todo-28) |
| FR-REWARD-12 | 칭호 | ⏳ | — | — | — | — | [TODO-29](../known-issues.md#todo-29) |

### 1.5 DDAY — 목표와 연속 독서

| FR ID | 요구사항 | 상태 | UC | API | 화면 | 테스트 | 비고 |
|---|---|---|---|---|---|---|---|
| FR-DDAY-01 | D-day 목표 여러 개 저장·조회 (보낸 목록이 전체) | ✅ | UC-28 | `GET /api/dday`, `PUT /api/dday` | SCR-24, SCR-04, SCR-21, SCR-22, SCR-25 | — | 목표 규칙(개수·글자 수·권수 범위·전체 교체)은 테스트 없음 (test-cases 4절). SCR-04·21·22·25는 조회만 |
| FR-DDAY-02 | 서버만 달력 기록, 읽은 날은 보상 때 세션 종료 날짜로 | ✅ | UC-13, UC-28 | `POST /api/rewards/reading-sessions/{readingSessionId}`, `GET /api/dday` | SCR-16, SCR-24 | TC-DDAY-01, TC-DDAY-02, TC-RWD-01 | |
| FR-DDAY-03 | 현재·최장 연속 일수 계산 | ✅ | UC-28 | `GET /api/dday`, `GET /api/rewards` | SCR-24, SCR-04, SCR-25 | TC-RWD-08, TC-RWD-09 | 연속 계산 테스트는 reward 패키지(`StreakServiceTest`·`StreakCalculatorTest`)에 있다 |
| FR-DDAY-04 | 방어권 자동 사용, 늦게 읽은 날 방어권 환불 | ✅ | UC-13, UC-28 | `GET /api/dday`, `GET /api/rewards`, `POST /api/rewards/reading-sessions/{readingSessionId}` | SCR-24, SCR-16 | TC-RWD-09, TC-RWD-03 | TC-RWD-03은 정산 뒤 방어권 판단 |
| FR-DDAY-05 | 목표 완료 권수를 완독과 연결 | ⏳ | — | — | — | — | [TODO-12](../known-issues.md#todo-12) |

### 1.6 REMIND — 독서 알림

| FR ID | 요구사항 | 상태 | UC | API | 화면 | 테스트 | 비고 |
|---|---|---|---|---|---|---|---|
| FR-REMIND-01 | 알림 예약에 필요한 값 제공 | ✅ | UC-29 | `GET /api/me/reminder-status` | SCR-23 | TC-REM-01, TC-REM-02 | 앱 시작·복귀 때는 CMP-03이 같은 API를 부른다 |
| FR-REMIND-02 | 알림 켜기·시간대 끄기·주간 목표 설정 | ✅ | UC-29 | `PUT /api/me/reminder-settings` | SCR-23 | TC-REM-03 | |
| FR-REMIND-03 | 기기 로컬 알림 예약·취소 (서버 푸시 없음) | ✅ (앱) | UC-29, UC-30 | `GET /api/me/reminder-status` (값만) | SCR-23 | — | 예약은 CMP-03과 `buildReminderPlan.ts`·`reminderScheduler.ts`. 프론트 자동 테스트 없음 |
| FR-REMIND-04 | 미접속·복귀 단계별 알림 | ✅ (앱) | UC-30 | — (앱 로컬) | — | — | 화면 없이 CMP-03이 예약하고 기기 OS가 표시한다. 프론트 자동 테스트 없음 |

### 1.7 ADMIN — 관리자

| FR ID | 요구사항 | 상태 | UC | API | 화면 | 테스트 | 비고 |
|---|---|---|---|---|---|---|---|
| FR-ADMIN-01 | 신고된 한줄평·독후감·문장 목록 | ✅ (API만) | UC-22 | `GET /api/admin/reviews/reported`, `GET /api/admin/book-reports/reported`, `GET /api/admin/sentences/reported` | — | TC-REV-10 | 수동 `review.http` |
| FR-ADMIN-02 | 블라인드·해제 (해제 시 신고 수 0) | ✅ (API만) | UC-22 | `PATCH /api/admin/reviews/{reviewId}/blind`, `PATCH /api/admin/book-reports/{bookReportId}/blind`, `PATCH /api/admin/sentences/{sentenceId}/blind` | — | TC-REV-10, TC-REV-12 | 수동 `review.http` |
| FR-ADMIN-03 | 회원 목록 검색·상세 | ✅ (API만) | UC-23 | `GET /api/admin/users`, `GET /api/admin/users/{userId}` | — | TC-USER-15 | 수동 `admin-users.http`. 비관리자 403은 테스트 없음 |
| FR-ADMIN-04 | 기한·사유 정지와 해제, 정지 시 세션 종료 | ✅ (API만) | UC-23 | `PUT /api/admin/users/{userId}/suspension`, `DELETE /api/admin/users/{userId}/suspension` | — | TC-USER-15, TC-USER-16, TC-USER-14 | TC-USER-14는 정지된 회원의 로그인 |
| FR-ADMIN-05 | 역할 변경 (자기·다른 관리자 제외) | ✅ (API만) | UC-23 | `PATCH /api/admin/users/{userId}/role` | — | TC-USER-15 | |
| FR-ADMIN-06 | 관리자 앱 화면 | ⏳ (만들지 미정) | — | — | — | — | [ASK-25](../known-issues.md#ask-25) |

## 2. 비기능 요구사항 추적표

확인 방법: **코드** = 코드 위치로만 확인 · **TC** = 자동 테스트 · **하네스** = `scripts/harness/` 검사 · **수동** = 사람이 기기·설정·`backend/http/*.http`로 확인 · **미정** = 목표치가 없어 확인할 수 없음. 코드 위치는 [requirements.md](./requirements.md) 3절에 있다.

| NFR ID | 요약 | 확인 방법 | TC |
|---|---|---|---|
| NFR-SEC-01 | JWT, 짧은 Access·긴 Refresh | TC | TC-USER-01, TC-USER-02 |
| NFR-SEC-02 | Refresh Token 해시 저장·회전·재사용 감지 | TC | TC-USER-05, TC-USER-06 |
| NFR-SEC-03 | `token_version`으로 Access Token 즉시 무효 | TC | TC-USER-02, TC-USER-04, TC-USER-07, TC-USER-15 |
| NFR-SEC-04 | 일반 회원 단일 기기 로그인 | TC | TC-USER-07 |
| NFR-SEC-05 | BCrypt 해시, 비밀번호 규칙 | 코드 + 수동 (`auth.http`) | — (입력 규칙 자동 테스트 없음) |
| NFR-SEC-06 | 로그인 실패 잠금, 계정 존재 숨김 | TC | TC-USER-10, TC-USER-12, TC-COM-03 |
| NFR-SEC-07 | 신고·재설정 요청 횟수 제한 | TC | TC-USER-11, TC-REV-09 |
| NFR-SEC-08 | 관리자 API는 `ADMIN`만, 남의 리소스는 404 | TC (일부) | TC-USER-03, TC-REV-10, TC-READ-03, TC-REV-03, TC-REV-06 (회원 관리자 API 403은 없음) |
| NFR-SEC-09 | 비밀값은 환경변수로만 | 하네스 (`docs-check.py` 비밀값 검사) + 코드 | — |
| NFR-SEC-10 | 외부 API는 서버만 호출 | 코드 | — |
| NFR-SEC-11 | 앱 토큰 보안 저장소, 로그아웃 때 삭제 | 코드 + 수동 (기기) | — |
| NFR-SEC-12 | 허용 Origin만 CORS | 코드 | — |
| NFR-SEC-13 | 비정상 경험치 획득 방지 (⚠️) | TC (쪽수 상한만) | TC-RWD-04 ([ISSUE-SEC-3](../known-issues.md#issue-sec-3), [ISSUE-LIMIT-1](../known-issues.md#issue-limit-1)) |
| NFR-SEC-14 | 탈퇴 시 데이터·제한 기록 같은 트랜잭션 삭제 | TC | TC-USER-13, TC-READ-04, TC-REV-13, TC-RWD-18, TC-DDAY-03, TC-REM-03 |
| NFR-SEC-15 | HTTPS 적용 방식 | 미정 | — |
| NFR-PERF-01 | 목록 페이지 단위, 크기 상한 | TC (일부) + 코드 | TC-USER-15, TC-REV-10 (review `Paging` 크기 검사는 없음) |
| NFR-PERF-02 | DB 연결을 오래 쥐지 않음 | TC | TC-COM-02, TC-COM-03, TC-COM-05, TC-COM-06 |
| NFR-PERF-03 | 외부 AI 시간 제한·다시 시도 | TC | TC-READ-10 |
| NFR-PERF-04 | YES24 시간 제한 (⏳) | 미구현 | — ([TODO-17](../known-issues.md#todo-17)) |
| NFR-PERF-05 | 앱 요청 시간 제한 | 코드 (`apiClient.ts`) | — |
| NFR-PERF-06 | 인증 사진 크기 제한·축소 | 코드 | — |
| NFR-PERF-07 | 추천 결과 캐시 | TC | TC-READ-11 |
| NFR-PERF-08 | 정산 개수 상한 | TC | TC-RWD-03 |
| NFR-PERF-09 | 랭킹 집계 인덱스 (⏳ 일부) | TC (H2에서 생성만) | TC-RWD-15 ([TODO-43](../known-issues.md#todo-43)) |
| NFR-PERF-10 | 응답 시간·동시 사용자 목표 | 미정 | — |
| NFR-AVAIL-01 | 보상 계정 행 잠금, 대기 초과 409 | TC | TC-RWD-14, TC-RWD-07, TC-RWD-13 |
| NFR-AVAIL-02 | 같은 요청 한 번만 처리 | TC | TC-RWD-01, TC-RWD-07, TC-RWD-13 |
| NFR-AVAIL-03 | 여러 데이터 변경은 한 트랜잭션 | TC | TC-READ-07, TC-READ-03, TC-REV-06, TC-USER-13 |
| NFR-AVAIL-04 | 외부 장애가 핵심 기능을 막지 않음 | TC | TC-READ-11, TC-READ-09, TC-RWD-02 |
| NFR-AVAIL-05 | 앱 네트워크 오류에서 데이터 보존 | TC (서버 정산) + 수동 (앱) | TC-RWD-03 |
| NFR-AVAIL-06 | 가동률·백업·복구 목표 | 미정 | — |
| NFR-USAB-01 | 초보자도 부담 없는 기록 | 수동 (기기) | — |
| NFR-USAB-02 | 실패 응답 형식 통일, 한국어 메시지 | TC | TC-RWD-19, TC-READ-05, TC-READ-07 |
| NFR-USAB-03 | 조회 실패 시 안내와 다시 시도 | 수동 (기기) | — |
| NFR-USAB-04 | 알림 금지 시간, 끄기 | 수동 (기기) | — (앱 `buildReminderPlan` 테스트 없음) |
| NFR-USAB-05 | 한국 시간 기준 날짜 | TC | TC-COM-07, TC-REM-01, TC-REM-02, TC-RWD-11, TC-RWD-16, TC-REV-01, TC-REV-09 |
| NFR-USAB-06 | 접근성 기준 | 미정 | — |
| NFR-MAINT-01 | 백엔드 4계층 | 코드 (리뷰) | — |
| NFR-MAINT-02 | 도메인 연결은 port·이벤트 | 코드 (리뷰) | — |
| NFR-MAINT-03 | 프론트 라우트·화면 분리, 파트 분리, `ROUTES` | 코드 (리뷰) | — (린트 규칙으로 막지는 않음) |
| NFR-MAINT-04 | 하네스 자동 검사 | 하네스 (`docs-check.py`, `contract-check.py`, `known-issues.py`, `.claude/hooks/`) | — |
| NFR-MAINT-05 | 백엔드 테스트는 DB·환경변수 없이 | TC (`./gradlew test`) | TC-COM-01 |
| NFR-MAINT-06 | 프론트 타입 검사·린트 | 정적 검사 (`npx tsc --noEmit`, `npm run lint`) | — |
| NFR-MAINT-07 | 스펙 절차, known-issues 한 곳 | 수동 (작업 규칙) + 하네스 (`known-issues.py`) | — |
| NFR-MAINT-08 | DB 마이그레이션 (⏳) | 미구현 | — ([TODO-18](../known-issues.md#todo-18)) |
| NFR-MAINT-09 | main 보호·CI (⏳) | 미구현 | — ([TODO-37](../known-issues.md#todo-37)) |
| NFR-COMPAT-01 | Expo SDK 57 기준 | 코드 (`frontend/package.json`) | — |
| NFR-COMPAT-02 | iOS·Android | 수동 (기기) | — |
| NFR-COMPAT-03 | 개발 빌드로 확인 | 수동 (기기) + 코드 (`app.json` plugins) | — |
| NFR-COMPAT-04 | Java 21·Spring Boot 4.1·PostgreSQL, 테스트는 H2 | 코드 (`backend/build.gradle`) + TC | TC-COM-01 |
| NFR-COMPAT-05 | 웹 빌드는 화면 확인용 | 수동 | — |

## 3. 역방향 확인

### 3.1 테스트(TC)가 없는 ✅ FR

| FR ID | 요구사항 | 이유 |
|---|---|---|
| FR-READ-01 | 도서 검색과 상세 | `BookSearchService`·`Yes24Client` 테스트 없음 |
| FR-READ-02 | 바코드 검색 | 앱 기능, 프론트 자동 테스트 없음 |
| FR-READ-06 | 회차 수정 | `ReadingRecordService`·`ReadingRecord` 테스트 없음 |
| FR-READ-07 | 자동 완독·다회독 | 같은 이유 |
| FR-READ-13 | 이어서 하기 | 앱 기능, 프론트 자동 테스트 없음 |
| FR-DDAY-01 | D-day 목표 저장 | 목표 규칙 테스트 없음 |
| FR-REMIND-03 | 로컬 알림 예약·취소 | 앱 기능, 프론트 자동 테스트 없음 |
| FR-REMIND-04 | 미접속·복귀 알림 | 앱 기능, 프론트 자동 테스트 없음 |

8개 모두 [test-cases.md](./test-cases.md) 4절 "테스트가 없는 곳"과 겹친다. 백엔드 테스트 보강은 [TODO-38](../known-issues.md#todo-38)에서 다룬다.

### 3.2 화면(SCR)이 없는 ✅ FR

| FR ID | 요구사항 | 대신 쓰는 것 |
|---|---|---|
| FR-ADMIN-01 | 신고 글 목록 | API만. `backend/http/review.http` |
| FR-ADMIN-02 | 블라인드·해제 | API만. `backend/http/review.http` |
| FR-ADMIN-03 | 회원 목록·상세 | API만. `backend/http/admin-users.http` |
| FR-ADMIN-04 | 이용 정지·해제 | API만. `backend/http/admin-users.http` |
| FR-ADMIN-05 | 역할 변경 | API만. `backend/http/admin-users.http` |
| FR-REMIND-04 | 미접속·복귀 알림 | 화면 없는 공통 요소 CMP-03과 기기 OS 알림 |

관리자 화면을 만들지는 [ASK-25](../known-issues.md#ask-25)에서 정한다.

### 3.3 FR에 연결되지 않은 UC·SCR·TC

| 종류 | ID | 내용 |
|---|---|---|
| UC | 없음 | UC-01 ~ UC-30 모두 관련 FR이 있다 |
| SCR | SCR-06 서재 꾸미기 | 서버 API가 없다. 서버 저장은 미구현 FR-READ-15에만 관련된다 |
| TC | TC-COM-01 | 앱 기동 → NFR-MAINT-05, NFR-COMPAT-04 |
| TC | TC-COM-02 | `open-in-view=false` 조회 흐름 → NFR-PERF-02 |
| TC | TC-USER-02 | 인증 필터 버전 비교 → NFR-SEC-01, NFR-SEC-03 |
| TC | TC-USER-03 | 토큰 사용자만 자기 자원 접근 → NFR-SEC-08 |
| TC | TC-RWD-14 | 보상 계정 잠금·동시 생성 → NFR-AVAIL-01 |
| TC | TC-RWD-19 | 보상 에러 코드 응답 형식 → NFR-USAB-02 |

위 TC 6개는 FR이 아니라 NFR을 검증한다. 어느 요구사항에도 이어지지 않는 TC는 없다.

## 4. 요약

연결률은 ✅ 구현 FR 중 해당 열이 비어 있지 않은 비율이다. ⏳ FR은 UC·API·화면·테스트가 모두 없어 분모에서 뺐다.

| 도메인 | FR 수 | 구현(✅) | UC 연결 | 화면 연결 | 테스트 연결 |
|---|---|---|---|---|---|
| USER | 9 | 9 | 9 (100%) | 9 (100%) | 9 (100%) |
| READ | 16 | 13 | 13 (100%) | 13 (100%) | 8 (61.5%) |
| REVIEW | 13 | 10 | 10 (100%) | 10 (100%) | 10 (100%) |
| REWARD | 12 | 10 | 10 (100%) | 10 (100%) | 10 (100%) |
| DDAY | 5 | 4 | 4 (100%) | 4 (100%) | 3 (75.0%) |
| REMIND | 4 | 4 | 4 (100%) | 3 (75.0%) | 2 (50.0%) |
| ADMIN | 6 | 5 | 5 (100%) | 0 (0%) | 5 (100%) |
| 합계 | 65 | 55 | 55 (100%) | 49 (89.1%) | 47 (85.5%) |

| 구분 | 개수 | 확인 방법별 |
|---|---|---|
| NFR | 51 | TC가 있는 것 24 · TC 없이 코드·하네스·정적 검사·수동으로 확인 20 · 미구현 3 · 미정 4 |

- FR-USER-03의 화면은 "전체 화면 (`apiClient` 자동)"으로 연결된 것으로 셌다.
- REMIND의 화면 연결은 SCR-23 하나다. 알림 예약 자체는 화면이 아니라 CMP-03이 한다.
