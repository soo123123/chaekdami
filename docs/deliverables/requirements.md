> 기준: main@cac7097 · 최종 확인: 2026-12-15 · 담당: 전체

# 요구사항 정의서

책다듬이(독서 게이미피케이션 앱)의 기능 요구사항과 비기능 요구사항을 한곳에 모은 설계 산출물이다.

- 사실의 근거는 코드 → [docs/](../README.md) → [specs/](../specs/README.md) 순서다. 세부 값(시간 제한, 경험치 수치 등)은 이 문서에 다시 쓰지 않고 도메인 문서로 링크한다.
- 상태: ✅ 구현(이 기준 커밋의 코드에 있음) · ⏳ 미구현(근거: [overview §3](../overview.md#3-주요-기능과-현재-상태), [known-issues](../known-issues.md)).
- 우선순위: **필수**는 [overview §3](../overview.md#3-주요-기능과-현재-상태) 표의 핵심 기능(회원·도서·독서·독후 활동·보상·연속 독서)과 그것이 돌아가는 데 꼭 필요한 기능, **선택**은 보조 기능과 `(아이디어)` 항목이다. 이 구분은 문서 작성 때 정한 것이다 (추정).
- 용어와 식별자: [glossary.md](../glossary.md) · API 공통 규칙: [conventions/api.md](../conventions/api.md)

## 1. 범위

| 항목 | 내용 |
|---|---|
| 시스템 | 모바일 앱(React Native · Expo) + API 서버(Spring Boot) + DB(PostgreSQL) |
| 도메인 | USER(회원·인증) · READ(서재·독서·통계) · REVIEW(독후 활동·커뮤니티) · REWARD(경험치·퀘스트·상점·랭킹) · DDAY(목표·연속 독서) · REMIND(독서 알림) · ADMIN(관리자) |
| 외부 시스템 | YES24 Open API(도서), Gmail SMTP(재설정 메일), Gemini API(독서 인증 글자 추출, 책 추천) |
| 사용자 유형 | 비회원, 회원(`USER`), 관리자(`ADMIN`) — [overview §5](../overview.md#5-사용자-유형) |

## 2. 기능 요구사항

### 2.1 USER — 회원과 인증

| ID | 요구사항 | 우선순위 | 상태 | 근거 |
|---|---|---|---|---|
| FR-USER-01 | 비회원은 이메일·비밀번호·닉네임으로 가입한다. 이메일·닉네임 중복과 비밀번호 규칙을 검사한다 | 필수 | ✅ 구현 | [user/rules §1](../domains/user/rules.md#1-가입-정보) |
| FR-USER-02 | 회원은 이메일·비밀번호로 로그인해 Access Token과 Refresh Token을 받는다. 정지된 계정은 로그인할 수 없다 | 필수 | ✅ 구현 | [user/rules §2](../domains/user/rules.md#2-토큰), [user/rules §6](../domains/user/rules.md#6-관리자) |
| FR-USER-03 | Access Token이 만료되면 Refresh Token으로 재발급한다. 재발급마다 Refresh Token을 바꾸고(회전), 교체된 토큰의 재사용을 감지한다 | 필수 | ✅ 구현 | [user/rules §2](../domains/user/rules.md#2-토큰), [스펙 018](../specs/018-single-device-login/) |
| FR-USER-04 | 회원은 이 기기에서 로그아웃하거나 모든 기기에서 로그아웃한다 | 필수 | ✅ 구현 | [user/rules §2](../domains/user/rules.md#2-토큰) |
| FR-USER-05 | 일반 회원은 한 기기에서만 로그인된다. 새로 로그인하면 다른 기기의 세션을 끊는다. 관리자는 여러 기기를 허용한다 | 필수 | ✅ 구현 | [스펙 018](../specs/018-single-device-login/) |
| FR-USER-06 | 로그인한 회원은 현재 비밀번호를 확인한 뒤 비밀번호를 바꾼다. 바꾸면 모든 세션이 끊긴다 | 필수 | ✅ 구현 | [user/rules §2](../domains/user/rules.md#2-토큰) |
| FR-USER-07 | 비밀번호를 잊은 사용자는 메일 링크로 비밀번호를 재설정한다. 가입 여부는 드러내지 않는다 | 필수 | ✅ 구현 | [user/rules §4](../domains/user/rules.md#4-비밀번호-재설정) |
| FR-USER-08 | 회원은 내 정보를 보고 닉네임을 바꾼다 | 필수 | ✅ 구현 | [스펙 010](../specs/010-nickname-change/), [user/rules §1](../domains/user/rules.md#1-가입-정보) |
| FR-USER-09 | 회원은 비밀번호를 확인한 뒤 탈퇴한다. 탈퇴하면 모든 도메인의 내 데이터를 같은 트랜잭션에서 지운다 | 필수 | ✅ 구현 | [user/rules §5](../domains/user/rules.md#5-회원-탈퇴) |

### 2.2 READ — 서재·독서·통계

| ID | 요구사항 | 우선순위 | 상태 | 근거 |
|---|---|---|---|---|
| FR-READ-01 | 회원은 제목·저자 등으로 도서를 검색하고 상세(쪽수·소개)를 본다. 검색은 서버가 YES24를 호출한다 | 필수 | ✅ 구현 | [reading/rules §1](../domains/reading/rules.md#1-도서-검색과-서재) |
| FR-READ-02 | 회원은 책 뒷면 바코드(ISBN-13)를 찍어 검색한다 | 선택 | ✅ 구현 (앱) | [reading/overview](../domains/reading/overview.md#프론트-화면-흐름-fe1) |
| FR-READ-03 | 회원은 검색한 책을 내 서재에 등록한다. 같은 YES24 책은 두 번 등록할 수 없다. 등록하면 1회차 독서 기록이 생긴다 | 필수 | ✅ 구현 | [reading/rules §1](../domains/reading/rules.md#1-도서-검색과-서재) |
| FR-READ-04 | 회원은 검색되지 않는 책을 제목·쪽수 등을 입력해 직접 등록한다 | 필수 | ✅ 구현 | [reading/rules §1](../domains/reading/rules.md#1-도서-검색과-서재) |
| FR-READ-05 | 회원은 서재 목록을 읽기 상태로 거르고, 책 상세를 보고, 책을 지운다. 책을 지우면 기록·세션·인증·독후 활동도 지운다 | 필수 | ✅ 구현 | [reading/rules §1](../domains/reading/rules.md#1-도서-검색과-서재), [스펙 003](../specs/003-session-sentence-and-cleanup/) |
| FR-READ-06 | 회원은 회차의 현재 페이지·목표·메모·공개 여부를 바꾼다. 독서율은 현재 페이지로 계산한다 | 필수 | ✅ 구현 | [reading/rules §2](../domains/reading/rules.md#2-독서-기록회차) |
| FR-READ-07 | 마지막 쪽에 닿으면 자동으로 완독 처리한다. 완독한 책은 새 회차로 다시 읽는다(다회독) | 필수 | ✅ 구현 | [reading/rules §2](../domains/reading/rules.md#2-독서-기록회차) |
| FR-READ-08 | 회원은 타이머로 읽은 시간과 시작·끝 페이지를 세션으로 저장한다. 시간 범위를 벗어난 세션은 거절한다 | 필수 | ✅ 구현 | [reading/rules §3](../domains/reading/rules.md#3-독서-세션) |
| FR-READ-09 | 세션을 저장할 때 인상 깊은 문장 하나를 함께 저장한다 (한 트랜잭션) | 필수 | ✅ 구현 | [스펙 003](../specs/003-session-sentence-and-cleanup/), [reading/rules §3](../domains/reading/rules.md#3-독서-세션) |
| FR-READ-10 | 회원은 책 페이지 사진으로 독서를 인증한다. AI가 글자를 읽어 통과·확인 불가·실패로 판정하고, 같은 사진 재사용을 막는다 | 필수 | ✅ 구현 | [스펙 004](../specs/004-reading-certification-app/), [스펙 017](../specs/017-certification-duplicate-linked/), [reading/rules §5](../domains/reading/rules.md#5-독서-인증) |
| FR-READ-11 | 회원은 오늘 독서 요약과 주·월·하루 독서 시간 통계를 보고, 지난 기간으로 이동한다 | 필수 | ✅ 구현 | [스펙 024](../specs/024-reading-stats-past-period/), [reading/rules §4](../domains/reading/rules.md#4-오늘통계) |
| FR-READ-12 | 회원은 내 서재를 바탕으로 AI가 고르고 YES24에서 확인한 추천 도서를 본다 | 선택 | ✅ 구현 | [스펙 020](../specs/020-book-recommendation/), [reading/rules §6](../domains/reading/rules.md#6-책-추천) |
| FR-READ-13 | 앱이 꺼지거나 로그인이 끝나도 재던 독서 시간과 입력값을 기기에 보관하고, 다시 들어오면 이어서 하기를 묻는다 | 선택 | ✅ 구현 (앱) | [reading/rules §3](../domains/reading/rules.md#3-독서-세션) |
| FR-READ-14 | 세션 요청의 사진과 직접 등록한 책의 표지 사진을 저장한다 | 선택 | ⏳ 미구현 | [TODO-2](../known-issues.md#todo-2) |
| FR-READ-15 | 서재 꾸미기 테마를 서버에 저장하고 구매한다 (지금은 기기에만 저장) | 선택 | ⏳ 미구현 | [TODO-7](../known-issues.md#todo-7) |
| FR-READ-16 | 독서 통계의 목표 달성 값을 실제 목표와 연결한다 | 선택 | ⏳ 미구현 | [TODO-12](../known-issues.md#todo-12) |

### 2.3 REVIEW — 독후 활동·커뮤니티

| ID | 요구사항 | 우선순위 | 상태 | 근거 |
|---|---|---|---|---|
| FR-REVIEW-01 | 회원은 회차에 인상 깊은 문장을 추가·수정·삭제한다. 완독 전에도 쓸 수 있다 | 필수 | ✅ 구현 | [review/rules §1](../domains/review/rules.md#1-문장과-모음집) |
| FR-REVIEW-02 | 회원은 회차별 문장 모음집과 내 모음집 목록을 본다. 모음집 공개 여부는 회차 설정을 따른다 | 필수 | ✅ 구현 | [review/rules §1](../domains/review/rules.md#1-문장과-모음집) |
| FR-REVIEW-03 | 완독한 회원은 책마다 리뷰(별점 + 한줄평)를 하나 쓰고, 고치고, 지운다 | 필수 | ✅ 구현 | [review/rules §2](../domains/review/rules.md#2-리뷰별점한줄평), [스펙 006](../specs/006-review-delete/) |
| FR-REVIEW-04 | 완독한 회원은 회차마다 독후감을 하나 쓰고, 고치고, 공개 여부를 바꾸고, 지운다 | 필수 | ✅ 구현 | [review/rules §3](../domains/review/rules.md#3-독후감) |
| FR-REVIEW-05 | 독후 활동 화면은 리뷰와 독후감을 한 요청으로 조회·저장한다 | 필수 | ✅ 구현 | [review/rules §3](../domains/review/rules.md#3-독후감) |
| FR-REVIEW-06 | 회원은 같은 ISBN의 공개 한줄평 목록과 별점 통계를 본다 | 필수 | ✅ 구현 | [review/rules §4](../domains/review/rules.md#4-한줄평-목록좋아요신고) |
| FR-REVIEW-07 | 회원은 남의 한줄평에 좋아요를 누르고 취소한다 | 선택 | ✅ 구현 | [review/rules §4](../domains/review/rules.md#4-한줄평-목록좋아요신고) |
| FR-REVIEW-08 | 회원은 남의 한줄평·공개 독후감·공개 문장을 사유와 함께 신고한다. 하루 신고 횟수를 제한한다 | 필수 | ✅ 구현 | [스펙 012](../specs/012-community-report/), [스펙 011](../specs/011-request-limits/), [review/rules §4](../domains/review/rules.md#4-한줄평-목록좋아요신고) |
| FR-REVIEW-09 | 신고가 기준 이상 쌓인 글은 자동으로 블라인드한다. 정지 중인 회원의 글은 숨긴다 | 필수 | ✅ 구현 | [review/rules §4](../domains/review/rules.md#4-한줄평-목록좋아요신고), [review/rules §5](../domains/review/rules.md#5-완독자-커뮤니티) |
| FR-REVIEW-10 | 같은 책(ISBN)을 완독한 회원끼리 공개 모음집·독후감을 본다. 완독하지 않으면 요약만 보고 항목은 잠긴다 | 필수 | ✅ 구현 | [review/rules §5](../domains/review/rules.md#5-완독자-커뮤니티) |
| FR-REVIEW-11 | AI가 독후감에 피드백을 준다 | 선택 | ⏳ 미구현 | [TODO-4](../known-issues.md#todo-4) |
| FR-REVIEW-12 | AI가 저장한 문장이 실제 책의 문장인지 인증한다 | 선택 | ⏳ 미구현 | [TODO-4](../known-issues.md#todo-4) |
| FR-REVIEW-13 | 독후 활동(리뷰·문장·독후감 작성)에 보상을 연결한다 (이벤트는 발행만 함) | 선택 | ⏳ 미구현 | [TODO-14](../known-issues.md#todo-14) |

### 2.4 REWARD — 경험치·퀘스트·상점·랭킹

| ID | 요구사항 | 우선순위 | 상태 | 근거 |
|---|---|---|---|---|
| FR-REWARD-01 | 회원은 재화·누적 경험치·레벨·레벨 이름·연속 일수·보유 아이템·다음 승급 보상을 본다 | 필수 | ✅ 구현 | [스펙 022](../specs/022-next-promotion-reward/), [스펙 025](../specs/025-level-name/), [reward/rules §2](../domains/reward/rules.md#2-경험치) |
| FR-REWARD-02 | 독서 세션마다 한 번 독서 완료 보상(경험치, 퀘스트 진행, D-day 기록, 레벨업)을 준다. 다시 요청하면 처음 내역을 그대로 돌려준다 | 필수 | ✅ 구현 | [스펙 001](../specs/001-reward-integration/), [reward/rules §1](../domains/reward/rules.md#1-독서-완료-보상) |
| FR-REWARD-03 | 사진 인증을 통과한 세션에는 추가 경험치를 준다 | 필수 | ✅ 구현 | [스펙 004](../specs/004-reading-certification-app/), [reward/rules §2](../domains/reward/rules.md#2-경험치) |
| FR-REWARD-04 | 경험치가 차면 레벨업하고 승급 보상 재화를 준다. 쪽수 경험치에는 독서 시간에 따른 상한이 있다 | 필수 | ✅ 구현 | [스펙 021](../specs/021-page-experience-cap/), [reward/rules §2](../domains/reward/rules.md#2-경험치) |
| FR-REWARD-05 | 날마다 일일 퀘스트를 내고, 달성하면 바로 보상한다 (수령 버튼 없음) | 필수 | ✅ 구현 | [reward/rules §4](../domains/reward/rules.md#4-일일-퀘스트) |
| FR-REWARD-06 | 매주 주간 퀘스트를 내고, 달성하면 바로 보상한다 | 필수 | ✅ 구현 | [스펙 013](../specs/013-weekly-quest/), [reward/rules](../domains/reward/rules.md#주간-퀘스트) |
| FR-REWARD-07 | 회원은 재화로 방어권·경험치 부스터를 산다. 같은 구매 요청이 두 번 처리되지 않게 한다 | 필수 | ✅ 구현 | [스펙 016](../specs/016-shop-purchase-once/), [reward/rules §5](../domains/reward/rules.md#5-상점) |
| FR-REWARD-08 | 회원은 경험치 부스터를 써서 책 읽는 동안 독서 경험치를 늘린다. 같은 사용 요청이 두 번 처리되지 않게 한다 | 필수 | ✅ 구현 | [스펙 009](../specs/009-booster-reading-time/), [스펙 015](../specs/015-booster-use-once/), [reward/rules §3](../domains/reward/rules.md#3-경험치-부스터) |
| FR-REWARD-09 | 완료 화면에서 받지 못한 독서 보상은 보상·D-day 조회 때 서버가 대신 지급한다 | 필수 | ✅ 구현 | [스펙 023](../specs/023-reward-settlement/), [reward/rules](../domains/reward/rules.md#받지-못한-보상-정산) |
| FR-REWARD-10 | 회원은 이번 주 경험치 랭킹과 독서 시간 랭킹(상위권과 내 순위)을 본다. 정지 회원과 관리자는 빠진다 | 선택 | ✅ 구현 | [스펙 005](../specs/005-weekly-ranking/), [스펙 008](../specs/008-ranking-screen/), [reward/rules §8](../domains/reward/rules.md#8-주간-랭킹) |
| FR-REWARD-11 | 상점 랜덤박스로 피규어·트로피를 얻는다 | 선택 | ⏳ 미구현 | [TODO-28](../known-issues.md#todo-28) |
| FR-REWARD-12 | 조건을 달성하면 칭호를 얻고 착용한다 | 선택 | ⏳ 미구현 | [TODO-29](../known-issues.md#todo-29) |

### 2.5 DDAY — 목표와 연속 독서

| ID | 요구사항 | 우선순위 | 상태 | 근거 |
|---|---|---|---|---|
| FR-DDAY-01 | 회원은 D-day 목표(제목·목표 날짜·목표 권수·완료 권수)를 여러 개 저장하고 본다. 보낸 목록이 전체가 된다 | 필수 | ✅ 구현 | [dday/rules §1](../domains/dday/rules.md#1-목표) |
| FR-DDAY-02 | 서버만 D-day 달력에 읽은 날·방어한 날을 기록한다. 읽은 날은 독서 완료 보상 때 세션 종료 날짜로 기록한다 | 필수 | ✅ 구현 | [dday/rules §2](../domains/dday/rules.md#2-달력) |
| FR-DDAY-03 | 달력으로 현재 연속 일수와 최장 연속 일수를 계산해 보여준다 | 필수 | ✅ 구현 | [dday/rules §3](../domains/dday/rules.md#3-연속-일수와-방어권) |
| FR-DDAY-04 | 놓친 날은 방어권을 자동으로 써서 연속 기록을 지키고, 늦게 읽음으로 기록된 날의 방어권은 돌려준다 | 필수 | ✅ 구현 | [dday/rules §3](../domains/dday/rules.md#3-연속-일수와-방어권) |
| FR-DDAY-05 | 목표의 완료 권수를 완독과 자동으로 연결한다 (지금은 사용자가 입력) | 선택 | ⏳ 미구현 | [TODO-12](../known-issues.md#todo-12) |

### 2.6 REMIND — 독서 알림

| ID | 요구사항 | 우선순위 | 상태 | 근거 |
|---|---|---|---|---|
| FR-REMIND-01 | 서버는 알림 예약에 필요한 값(오늘·이번 주 독서, 연속 일수, 방어권, 닉네임, 설정)을 준다 | 선택 | ✅ 구현 | [스펙 014](../specs/014-reading-reminder/), [reminder/rules §4](../domains/reminder/rules.md#4-날짜-기준) |
| FR-REMIND-02 | 회원은 알림 켜기, 이른 아침·늦은 저녁 끄기, 주간 목표 시간을 설정한다 | 선택 | ✅ 구현 | [스펙 014](../specs/014-reading-reminder/), [reminder/overview](../domains/reminder/overview.md) |
| FR-REMIND-03 | 앱은 독서 독려 알림을 기기에 로컬로 예약·취소한다. 서버 푸시는 쓰지 않는다 | 선택 | ✅ 구현 (앱) | [reminder/rules §1](../domains/reminder/rules.md#1-알림-목록), [reminder/rules §3](../domains/reminder/rules.md#3-다시-예약과-취소) |
| FR-REMIND-04 | 앱을 오래 열지 않으면 단계별 문구의 미접속·복귀 알림을 보낸다 | 선택 | ✅ 구현 (앱) | [reminder/rules §1](../domains/reminder/rules.md#1-알림-목록) |

### 2.7 ADMIN — 관리자

| ID | 요구사항 | 우선순위 | 상태 | 근거 |
|---|---|---|---|---|
| FR-ADMIN-01 | 관리자는 신고된 한줄평·독후감·문장 목록을 블라인드 여부로 걸러 본다 | 필수 | ✅ 구현 (API만) | [review/rules §4](../domains/review/rules.md#4-한줄평-목록좋아요신고), [스펙 012](../specs/012-community-report/) |
| FR-ADMIN-02 | 관리자는 글을 블라인드하거나 해제한다. 해제하면 신고 수를 0으로 되돌린다 | 필수 | ✅ 구현 (API만) | [review/rules §4](../domains/review/rules.md#4-한줄평-목록좋아요신고) |
| FR-ADMIN-03 | 관리자는 회원 목록을 검색하고 상세를 본다 | 필수 | ✅ 구현 (API만) | [스펙 007](../specs/007-admin-users/), [user/rules §6](../domains/user/rules.md#6-관리자) |
| FR-ADMIN-04 | 관리자는 회원을 기한·사유와 함께 이용 정지하고 해제한다. 정지하면 세션을 끊는다 | 필수 | ✅ 구현 (API만) | [스펙 007](../specs/007-admin-users/), [user/rules §6](../domains/user/rules.md#6-관리자) |
| FR-ADMIN-05 | 관리자는 회원의 역할(`USER`·`ADMIN`)을 바꾼다. 자기 자신과 다른 관리자는 바꿀 수 없다 | 필수 | ✅ 구현 (API만) | [스펙 007](../specs/007-admin-users/), [user/rules §6](../domains/user/rules.md#6-관리자) |
| FR-ADMIN-06 | 관리자 기능을 앱 화면으로 제공한다 | 선택 | ⏳ 미구현 (만들지 미정) | [ASK-25](../known-issues.md#ask-25) |

## 3. 비기능 요구사항

코드에서 확인한 것은 코드 위치를 적는다. 코드에 목표치가 없는 것은 "미정"이다.

### 3.1 SEC — 보안

| ID | 요구사항 | 코드 위치 / 근거 | 상태 |
|---|---|---|---|
| NFR-SEC-01 | 인증은 JWT로 한다. 짧은 Access Token과 긴 Refresh Token을 쓰고, 유효 시간은 [user/rules §2](../domains/user/rules.md#2-토큰)를 따른다 | `JwtTokenProvider.ACCESS_TOKEN_VALIDITY_SECONDS`, `jwt.refresh-token-validity-in-seconds`, `JwtAuthenticationFilter` | ✅ |
| NFR-SEC-02 | Refresh Token은 원문을 응답으로만 주고 DB에는 SHA-256 해시로 둔다. 재발급마다 회전하고, 교체된 토큰이 다시 오면 그 사용자의 모든 토큰을 끊는다 (응답 끊김은 한 번 허용) | `RefreshToken`, `UserService.refresh`, `UserService.REFRESH_GRACE` | ✅ |
| NFR-SEC-03 | `token_version`이 바뀌면 이미 발급된 Access Token도 즉시 무효가 된다 (비밀번호 변경·재설정, 전체 로그아웃, 재사용 감지, 정지, 역할 변경, 일반 회원 로그인) | `TokenVersionChecker`, `JwtAuthenticationFilter` | ✅ |
| NFR-SEC-04 | 일반 회원은 단일 기기 로그인이다 ([스펙 018](../specs/018-single-device-login/)) | `UserService.issueLoginTokens` | ✅ |
| NFR-SEC-05 | 비밀번호는 BCrypt로 해시해 저장한다. 길이·문자 종류·금지 문자·아이디와 같음 규칙을 검사한다 | `SecurityConfig.passwordEncoder`, `PasswordPolicyValidator`, `PasswordNotIdentityValidator` | ✅ |
| NFR-SEC-06 | 로그인 실패가 쌓이면 이메일+IP 단위로 잠근다. 로그인·재설정 응답은 계정 존재 여부를 드러내지 않고, 없는 이메일도 더미 해시로 비교한다 | `LoginAttemptLimiter`, `UserService.DUMMY_PASSWORD_HASH` — [user/rules §3](../domains/user/rules.md#3-로그인비밀번호-재설정-제한) | ✅ |
| NFR-SEC-07 | 신고와 비밀번호 재설정 요청 횟수를 제한한다 ([스펙 011](../specs/011-request-limits/)). 넘으면 429 `TOO_MANY_ATTEMPTS` | `ReportQuota.MAX_REPORTS_PER_DAY`, `LoginAttemptLimiter.MAX_RESETS_PER_EMAIL` | ✅ |
| NFR-SEC-08 | `/api/admin/**`는 `ADMIN`만 부른다. 남의 리소스는 403이 아니라 404로 응답해 존재 여부를 숨긴다 | `SecurityConfig`, `OwnedResources`, `BookService.findMyBook` | ✅ |
| NFR-SEC-09 | 비밀값은 코드·문서·커밋에 쓰지 않고 환경변수로만 받는다 (`JWT_SECRET`, `MAIL_PASSWORD`, `YES24_API_KEY`, `GEMINI_API_KEY`). 문서의 비밀값은 하네스가 검사한다 | `application.properties`, `scripts/harness/docs-check.py` | ✅ (메일 발신 계정이 설정 파일에 직접 적힌 것은 [TODO-59](../known-issues.md#todo-59)) |
| NFR-SEC-10 | 외부 API(YES24·Gemini)는 서버만 호출해 키를 앱에 노출하지 않는다 | `Yes24Client`, `GeminiPageTextExtractor`, `GeminiBookRecommender` | ✅ |
| NFR-SEC-11 | 앱은 토큰을 기기 보안 저장소에 둔다. 로그아웃·세션 만료 때 토큰과 이전 계정의 화면 기록을 지운다 | `frontend/src/utils/tokenStorage.ts`(`expo-secure-store`), `rootNavigation.ts` `resetRootTo` | ✅ |
| NFR-SEC-12 | 허용한 Origin만 CORS를 통과한다 | `cors.allowed-origin-patterns` (`SecurityConfig`) — [conventions/api §6](../conventions/api.md#6-cors) | ✅ |
| NFR-SEC-13 | 비정상적인 경험치 획득을 막는다. 쪽수 경험치 상한은 있으나 쪽수 상한·세션 겹침 확인은 아직 없다 | `ExperiencePolicy.MAX_PAGES_PER_MINUTE` ([스펙 021](../specs/021-page-experience-cap/)) | ⚠️ [ISSUE-SEC-3](../known-issues.md#issue-sec-3), [ISSUE-LIMIT-1](../known-issues.md#issue-limit-1) |
| NFR-SEC-14 | 탈퇴하면 개인 데이터와 로그인·재설정 제한 기록을 같은 트랜잭션에서 지운다 | `UserWithdrawnEvent`, `*CleanupListener`, `LoginAttemptLimiter.deleteAllOf` | ✅ |
| NFR-SEC-15 | 전송 구간 암호화(HTTPS) 적용 방식 | 코드에서 확인하지 못함 | 미정 |

### 3.2 PERF — 성능

| ID | 요구사항 | 코드 위치 / 근거 | 상태 |
|---|---|---|---|
| NFR-PERF-01 | 목록 API는 페이지 단위로 주고 한 페이지 크기에 상한을 둔다 | `Paging.MAX_SIZE`(review), `BookSearchService.MAX_PAGE_SIZE`, `UserAdminService.MAX_PAGE_SIZE`, `global/dto/PageResponse` — [review/rules §6](../domains/review/rules.md#6-공통) | ✅ (페이지 번호 시작값 통일은 [ASK-3](../known-issues.md#ask-3)) |
| NFR-PERF-02 | DB 연결을 오래 쥐지 않는다. 비밀번호 비교·메일 발송·AI 호출은 트랜잭션 밖에서 하고, 지연 로딩은 application 계층에서 끝낸다 | `spring.jpa.open-in-view=false`, `UserService.login`, `CertificationService.certify`, `spring.datasource.hikari.maximum-pool-size` | ✅ |
| NFR-PERF-03 | 외부 AI 호출에 시간 제한과 다시 시도 규칙을 둔다 ([reading/rules §5](../domains/reading/rules.md#5-독서-인증), [§6](../domains/reading/rules.md#6-책-추천)) | `GeminiRetryPolicy`, `GeminiPageTextExtractor`, `GeminiBookRecommender` | ✅ |
| NFR-PERF-04 | YES24 호출에 연결·읽기 시간 제한을 둔다 | `Yes24Client` | ⏳ [TODO-17](../known-issues.md#todo-17) |
| NFR-PERF-05 | 앱 요청에 시간 제한을 둔다 ([conventions/api §1](../conventions/api.md#1-주소)) | `frontend/src/api/apiClient.ts` | ✅ |
| NFR-PERF-06 | 인증 사진의 크기를 제한하고 AI에 보내기 전에 줄인다 | `spring.servlet.multipart.max-file-size`, `GeminiPageTextExtractor.MAX_SIDE` | ✅ |
| NFR-PERF-07 | 책 추천 결과를 사용자별로 캐시해 AI 호출을 줄인다 | `BookRecommendationService` — [reading/rules §6](../domains/reading/rules.md#6-책-추천) | ✅ |
| NFR-PERF-08 | 받지 못한 보상 정산은 한 조회에서 정해진 개수까지만 처리한다 | `ReadingRewardSettlementService.MAX_SESSIONS_PER_REQUEST` | ✅ |
| NFR-PERF-09 | 주간 랭킹 집계용 인덱스를 둔다 | `reward_transactions (type, created_at)` 인덱스 | ⏳ 일부 ([TODO-43](../known-issues.md#todo-43)) |
| NFR-PERF-10 | API 응답 시간·동시 사용자 수 목표치 | 코드·문서에 없음 | 미정 |

### 3.3 AVAIL — 가용성·신뢰성

| ID | 요구사항 | 코드 위치 / 근거 | 상태 |
|---|---|---|---|
| NFR-AVAIL-01 | 재화·경험치·아이템을 바꾸는 요청은 보상 계정 행을 잠가 순서대로 처리한다. 대기가 길면 409 `CONCURRENCY_001` | `RewardLedger.lockAccount`, `RewardAccountRepository.LOCK_TIMEOUT_MILLIS` — [reward/rules §7](../domains/reward/rules.md#7-동시성) | ✅ |
| NFR-AVAIL-02 | 같은 요청이 다시 와도 한 번만 처리한다: 독서 완료 보상(세션당 1번), 상점 구매(`ownedQuantity`), 부스터 사용(`ownedBoosters`) | `RewardLedger.isExperienceGranted`, `ShopService.purchase`, `BoosterService.use` | ✅ (남은 한계 [ISSUE-BUG-3](../known-issues.md#issue-bug-3), [ISSUE-LIMIT-9](../known-issues.md#issue-limit-9)) |
| NFR-AVAIL-03 | 여러 데이터를 함께 바꾸는 처리는 한 트랜잭션으로 한다 (세션·인증 연결·문장 저장, 책 삭제와 독후 활동 삭제, 탈퇴와 도메인별 삭제) | `ReadingSessionService.create`, `BookActivityCleaner`, `UserWithdrawnEvent` | ✅ |
| NFR-AVAIL-04 | 외부 시스템 장애가 핵심 기능을 막지 않는다: 추천 실패는 빈 목록, AI 장애는 다시 찍기 안내, 사진 인증 조회 실패는 기본 보상만 지급 | `BookRecommendationService`, `GeminiPageTextExtractor.extract`, `ReadingSessionRewardService` | ✅ (AI 장애 구분 [TODO-24](../known-issues.md#todo-24), 429 임시 규칙 [TODO-23](../known-issues.md#todo-23), YES24 장애 코드 [TODO-17](../known-issues.md#todo-17)) |
| NFR-AVAIL-05 | 앱의 네트워크 오류에서 데이터를 잃지 않는다: 재발급 중 네트워크 오류면 토큰 유지, 독서 기록은 기기에 보관, 받지 못한 보상은 서버가 정산 | `apiClient.ts`, `utils/readingDraft.ts`, `ReadingRewardSettlementService` | ✅ |
| NFR-AVAIL-06 | 서비스 가동률·백업·복구 목표 | 코드·문서에 없음 | 미정 |

### 3.4 USAB — 사용성

| ID | 요구사항 | 코드 위치 / 근거 | 상태 |
|---|---|---|---|
| NFR-USAB-01 | 초보자도 부담 없이 기록한다: 타이머 하나로 세션 저장, 바코드 검색, 자동 완독 | [overview §2](../overview.md#2-왜-만드나-기획-의도), `ReadingStartScreen`, `BarcodeScannerModal` | ✅ |
| NFR-USAB-02 | 실패 응답은 같은 모양(`code`·`message`·`fields`)이고 메시지는 한국어다 | `GlobalExceptionHandler`, `ApiErrorResponse` — [conventions/api §4](../conventions/api.md#4-에러-응답) | ✅ (코드 이름 방식 통일 [TODO-15](../known-issues.md#todo-15)) |
| NFR-USAB-03 | 조회가 실패하면 예시 값 대신 실패 안내와 다시 시도를 보여준다 | 앱 각 화면 (조회 실패 표시 정리 해결 기록, [known-issues §4](../known-issues.md#4-해결됨)) | ✅ |
| NFR-USAB-04 | 알림은 금지 시간에 보내지 않고, 사용자가 끄거나 일부만 끌 수 있다 | `buildReminderPlan.isQuiet` — [reminder/rules §1](../domains/reminder/rules.md#1-알림-목록) | ✅ |
| NFR-USAB-05 | 날짜는 한국 시간 기준으로 맞춘다. 서버는 시작할 때 기본 시간대를 `Asia/Seoul`로 고정하고, 알림·주간 퀘스트·랭킹은 한국 시간 상수를 쓴다 | `ChaekdamiApplication.useServerTimeZone`, `ReminderWeek.ZONE`, `RankingWeek.ZONE`, `KoreanTime.ZONE` | ✅ |
| NFR-USAB-06 | 접근성(글자 크기·스크린 리더) 기준 | 코드·문서에 없음 | 미정 |

### 3.5 MAINT — 유지보수성

| ID | 요구사항 | 코드 위치 / 근거 | 상태 |
|---|---|---|---|
| NFR-MAINT-01 | 백엔드는 도메인 패키지마다 presentation · application · domain · infrastructure 4계층으로 나눈다 | `backend/src/main/java/com/chaekdami/*` — [architecture §1](../architecture.md#1-전체-구성) | ✅ (계층 위반 정리 [TODO-60](../known-issues.md#todo-60)) |
| NFR-MAINT-02 | 도메인끼리는 port 인터페이스나 이벤트로 연결한다 | `*/application/port`, `UserWithdrawnEvent` — [architecture §3](../architecture.md#3-도메인끼리-연결) | ✅ (남은 직접 참조: `TodayReadingService` → `SentenceRepository`) |
| NFR-MAINT-03 | 프론트는 라우트(`src/app`)와 화면(`features/*/screens`)을 나누고, FE1·FE2 파트는 서로 가져다 쓰지 않는다. 경로는 `ROUTES`·`to*()`로 쓴다 | `frontend/src/constants/routes.ts` — [스펙 027](../specs/027-fe-part-decoupling/), [architecture §5](../architecture.md#5-프론트엔드) | ✅ |
| NFR-MAINT-04 | 하네스로 문서·API 계약을 자동 검사한다: 문서 상태 줄·링크·문제 ID·비밀값, 프론트↔백엔드 API 경로, 문제 목록 관리 | `scripts/harness/docs-check.py`, `contract-check.py`, `known-issues.py`, `.claude/hooks/` — [conventions/harness](../conventions/harness.md) | ✅ |
| NFR-MAINT-05 | 백엔드 테스트는 DB·환경변수 없이 돈다 (H2) | `cd backend && ./gradlew test`, `ChaekdamiApplicationTests` | ✅ (보강 [TODO-38](../known-issues.md#todo-38)) |
| NFR-MAINT-06 | 프론트는 타입 검사와 린트를 통과한다 | `npx tsc --noEmit`, `npm run lint` (`eslint.config.js`) | ✅ |
| NFR-MAINT-07 | API·DB·규칙 변경은 스펙(requirements → design → tasks)으로 진행하고, 문제는 known-issues 한 곳에 ID로 기록한다 | [specs/README](../specs/README.md), [known-issues](../known-issues.md) | ✅ |
| NFR-MAINT-08 | DB 스키마 변경을 마이그레이션으로 관리한다 (지금은 `ddl-auto=update`) | `application.properties` | ⏳ [TODO-18](../known-issues.md#todo-18) |
| NFR-MAINT-09 | main 보호와 자동 검사(CI)를 둔다 | GitHub 설정 | ⏳ [TODO-37](../known-issues.md#todo-37) |

### 3.6 COMPAT — 호환성

| ID | 요구사항 | 코드 위치 / 근거 | 상태 |
|---|---|---|---|
| NFR-COMPAT-01 | 앱은 Expo SDK 57(React Native 0.86) 기준으로 만든다. 패키지는 SDK 호환 버전으로 추가한다 | `frontend/package.json`의 `expo`·`react-native` | ✅ |
| NFR-COMPAT-02 | 앱은 iOS와 Android에서 돈다 | `frontend/app.json`의 `ios`·`android` | ✅ (기기별 확인 기록은 known-issues 해결 항목마다 다름. 최소 OS 버전은 미정) |
| NFR-COMPAT-03 | 네이티브 기능(카메라·알림·보안 저장소)을 쓰므로 Expo Go가 아니라 개발 빌드로 확인한다 | `expo-camera`, `expo-notifications`, `expo-secure-store` (`app.json` plugins) | ✅ |
| NFR-COMPAT-04 | 서버는 Java 21 · Spring Boot 4.1, DB는 PostgreSQL이다. 테스트는 H2(PostgreSQL 모드)로 돈다 | `backend/build.gradle` | ✅ |
| NFR-COMPAT-05 | 웹 빌드는 화면 확인용이다 (알림 권한 안내 등 일부 기능은 웹에서 제외) | `app.json` `web`, `NotificationSettingsScreen` | ✅ (용도는 추정) |

## 4. 요약

| 구분 | 개수 | ✅ 구현 | ⏳ 미구현 |
|---|---|---|---|
| 기능 요구사항 (FR) | 65 | 55 | 10 |
| 비기능 요구사항 (NFR) | 51 | — | — |

비기능 요구사항의 상태는 항목마다 ✅ · ⚠️ · ⏳ · 미정을 섞어 쓴다. 목표치가 없는 항목(응답 시간, 가동률, HTTPS, 접근성)은 "미정"으로 두었다.
