> 기준: main@cac7097 · 최종 확인: 2026-12-15 · 담당: 전체

# 유스케이스 명세

책다듬이의 액터, 유스케이스 다이어그램, 유스케이스 목록과 핵심 유스케이스 상세를 적는다. 기능 요구사항 ID(FR-…)는 [requirements.md](./requirements.md)를 따른다.

- 세부 값(시간 제한, 경험치, 횟수 제한 등)은 다시 쓰지 않고 도메인 문서로 링크한다.
- 에러 응답 형식과 공통 코드: [conventions/api §4·§5](../conventions/api.md#4-에러-응답). 도메인별 코드: [user](../domains/user/api.md#에러-코드) · [reading](../domains/reading/api.md#에러-코드) · [review](../domains/review/api.md#에러-코드) · [reward](../domains/reward/api.md#에러-코드) · [dday](../domains/dday/api.md#에러-코드) · [reminder](../domains/reminder/api.md#에러-코드)
- 로그인이 필요한 API는 모두 토큰이 없거나 무효면 401 `UNAUTHORIZED`를 낸다. 아래 예외 흐름에서는 따로 적지 않는다.

## 1. 액터

| 액터 | 종류 | 설명 |
|---|---|---|
| 비회원 | 주 액터 | 로그인하지 않은 사용자. 로그인·가입·비밀번호 찾기만 할 수 있다 |
| 회원 (`USER`) | 주 액터 | 서재·독서·독후 활동·보상·D-day·알림 기능을 쓴다 |
| 관리자 (`ADMIN`) | 주 액터 | 회원 기능 + 신고 글 블라인드, 회원 조회·정지·역할 변경. 앱 화면 없이 API로만 쓴다 |
| YES24 Open API | 외부 시스템 | 도서 검색·상세, 추천 후보 확인. 서버만 호출한다 |
| Gmail SMTP | 외부 시스템 | 비밀번호 재설정 메일 발송 |
| Gemini API | 외부 시스템 | 독서 인증 사진의 글자 추출, 책 추천 후보 생성 |
| 기기 OS (시간) | 보조 액터 | 앱이 예약한 로컬 알림을 정해진 시각에 띄운다. 서버에는 배치·스케줄러가 없다 |

## 2. 유스케이스 다이어그램

Mermaid에 유스케이스 문법이 없어 `flowchart`로 그린다. 사각형은 액터, 둥근 노드는 유스케이스다.

### 2.1 회원·인증 (USER)

```mermaid
flowchart LR
  guest[비회원]
  user[회원]
  smtp[Gmail SMTP]
  subgraph SYS["책다듬이 — 회원·인증"]
    UC01([UC-01 회원가입])
    UC02([UC-02 로그인])
    UC03([UC-03 토큰 재발급])
    UC04([UC-04 로그아웃])
    UC05([UC-05 비밀번호 재설정])
    UC06([UC-06 비밀번호·닉네임 변경])
    UC07([UC-07 회원 탈퇴])
  end
  guest --- UC01
  guest --- UC02
  guest --- UC05
  user --- UC03
  user --- UC04
  user --- UC06
  user --- UC07
  UC05 --- smtp
```

### 2.2 서재·독서 (READ)

```mermaid
flowchart LR
  user[회원]
  yes24[YES24 Open API]
  gemini[Gemini API]
  subgraph SYS["책다듬이 — 서재·독서"]
    UC08([UC-08 책 검색])
    UC09([UC-09 책 등록])
    UC10([UC-10 서재 관리])
    UC11([UC-11 독서 세션 기록])
    UC12([UC-12 독서 인증])
    UC14([UC-14 다회독 시작])
    UC15([UC-15 추천 도서 보기])
    UC16([UC-16 독서 통계 보기])
  end
  user --- UC08
  user --- UC09
  user --- UC10
  user --- UC11
  user --- UC14
  user --- UC15
  user --- UC16
  UC11 -. "include (선택)" .-> UC12
  UC09 -. extend .-> UC08
  UC08 --- yes24
  UC15 --- yes24
  UC15 --- gemini
  UC12 --- gemini
```

### 2.3 독후 활동·커뮤니티·관리 (REVIEW · ADMIN)

```mermaid
flowchart LR
  user[회원]
  admin[관리자]
  subgraph SYS["책다듬이 — 독후 활동·관리"]
    UC17([UC-17 문장·리뷰·독후감 작성])
    UC18([UC-18 문장 모음집 보기])
    UC19([UC-19 한줄평·별점 보기, 좋아요])
    UC20([UC-20 완독자 커뮤니티 보기])
    UC21([UC-21 글 신고])
    UC22([UC-22 신고 글 블라인드 처리])
    UC23([UC-23 회원 관리])
  end
  user --- UC17
  user --- UC18
  user --- UC19
  user --- UC20
  user --- UC21
  admin --- UC22
  admin --- UC23
  UC21 -. "신고 누적 시 자동 블라인드" .-> UC22
  admin -. "회원 기능도 사용" .-> user
```

### 2.4 보상·D-day·알림 (REWARD · DDAY · REMIND)

```mermaid
flowchart LR
  user[회원]
  os[기기 OS 시간]
  subgraph SYS["책다듬이 — 보상·연속 독서·알림"]
    UC13([UC-13 독서 완료 보상 받기])
    UC24([UC-24 보상 상태·퀘스트 보기])
    UC25([UC-25 상점 구매])
    UC26([UC-26 부스터 사용])
    UC27([UC-27 주간 랭킹 보기])
    UC28([UC-28 D-day 목표 설정·연속 독서 확인])
    UC29([UC-29 독서 알림 설정])
    UC30([UC-30 독서 알림 받기])
  end
  user --- UC13
  user --- UC24
  user --- UC25
  user --- UC26
  user --- UC27
  user --- UC28
  user --- UC29
  os --- UC30
  UC30 --- user
  UC24 -. "include: 받지 못한 보상 정산" .-> UC13
  UC28 -. "include: 받지 못한 보상 정산" .-> UC13
```

## 3. 유스케이스 목록

| UC | 이름 | 주 액터 | 관련 FR |
|---|---|---|---|
| UC-01 | 회원가입 | 비회원 | FR-USER-01 |
| UC-02 | 로그인 | 비회원 | FR-USER-02, FR-USER-05 |
| UC-03 | 토큰 재발급 | 회원 (앱이 자동 수행) | FR-USER-03 |
| UC-04 | 로그아웃 (이 기기·모든 기기) | 회원 | FR-USER-04 |
| UC-05 | 비밀번호 재설정 | 비회원 (Gmail SMTP) | FR-USER-07 |
| UC-06 | 비밀번호·닉네임 변경 | 회원 | FR-USER-06, FR-USER-08 |
| UC-07 | 회원 탈퇴 | 회원 | FR-USER-09 |
| UC-08 | 책 검색 (키워드·바코드) | 회원 (YES24) | FR-READ-01, FR-READ-02 |
| UC-09 | 책 등록 (검색·직접) | 회원 | FR-READ-03, FR-READ-04 |
| UC-10 | 서재 관리 (목록·상세·삭제·독서 설정) | 회원 | FR-READ-05, FR-READ-06 |
| UC-11 | 독서 세션 기록 | 회원 | FR-READ-07, FR-READ-08, FR-READ-09, FR-READ-13 |
| UC-12 | 독서 인증 | 회원 (Gemini) | FR-READ-10 |
| UC-13 | 독서 완료 보상 받기 | 회원 | FR-REWARD-02, FR-REWARD-03, FR-REWARD-04, FR-REWARD-05, FR-REWARD-06, FR-REWARD-09, FR-DDAY-02, FR-DDAY-04 |
| UC-14 | 다회독 시작 | 회원 | FR-READ-07 |
| UC-15 | 추천 도서 보기 | 회원 (Gemini, YES24) | FR-READ-12 |
| UC-16 | 독서 통계 보기 | 회원 | FR-READ-11 |
| UC-17 | 문장·리뷰·독후감 작성 | 회원 | FR-REVIEW-01, FR-REVIEW-03, FR-REVIEW-04, FR-REVIEW-05 |
| UC-18 | 문장 모음집 보기 | 회원 | FR-REVIEW-02 |
| UC-19 | 한줄평·별점 보기, 좋아요 | 회원 | FR-REVIEW-06, FR-REVIEW-07 |
| UC-20 | 완독자 커뮤니티 보기 | 회원 | FR-REVIEW-10 |
| UC-21 | 글 신고 | 회원 | FR-REVIEW-08, FR-REVIEW-09 |
| UC-22 | 신고 글 블라인드 처리 | 관리자 | FR-ADMIN-01, FR-ADMIN-02 |
| UC-23 | 회원 관리 (조회·정지·역할 변경) | 관리자 | FR-ADMIN-03, FR-ADMIN-04, FR-ADMIN-05 |
| UC-24 | 보상 상태·퀘스트 보기 | 회원 | FR-REWARD-01, FR-REWARD-05, FR-REWARD-06, FR-REWARD-09 |
| UC-25 | 상점 구매 | 회원 | FR-REWARD-07 |
| UC-26 | 부스터 사용 | 회원 | FR-REWARD-08 |
| UC-27 | 주간 랭킹 보기 | 회원 | FR-REWARD-10 |
| UC-28 | D-day 목표 설정·연속 독서 확인 | 회원 | FR-DDAY-01, FR-DDAY-02, FR-DDAY-03, FR-DDAY-04, FR-REWARD-09 |
| UC-29 | 독서 알림 설정 | 회원 | FR-REMIND-01, FR-REMIND-02, FR-REMIND-03 |
| UC-30 | 독서 알림 받기 | 기기 OS (시간) | FR-REMIND-03, FR-REMIND-04 |

## 4. 핵심 유스케이스 상세

12개를 상세로 적는다: UC-01, UC-02+03, UC-08+09, UC-11, UC-12, UC-13, UC-17, UC-21+22, UC-25+26, UC-28, UC-29, UC-07.

### UC-01 회원가입

| 항목 | 내용 |
|---|---|
| 개요 | 비회원이 이메일·비밀번호·닉네임으로 계정을 만든다 |
| 액터 | 비회원 |
| 사전 조건 | 로그인하지 않은 상태로 가입 화면(`/auth/signup`)에 있다 |
| 사후 조건 | `users`에 회원이 `USER` 역할로 생긴다. 앱은 가입 직후 같은 값으로 로그인(`POST /api/auth/login`)하고 알림을 다시 예약한다 (`SignupScreen`) |
| 관련 API | `POST /api/auth/signup`, `POST /api/auth/login` |
| 관련 FR | FR-USER-01 |
| 규칙 | [user/rules §1](../domains/user/rules.md#1-가입-정보) |

**기본 흐름**

1. 비회원이 이메일·비밀번호·닉네임을 입력하고 가입을 누른다.
2. 서버가 이메일 형식, 비밀번호 규칙(길이·문자 종류·금지 문자·이메일·닉네임과 같음), 닉네임 규칙을 검사한다.
3. 서버가 이메일(소문자로 정규화)과 닉네임(대소문자 무시)의 중복을 확인한다.
4. 서버가 비밀번호를 BCrypt로 해시해(트랜잭션 밖) 회원을 저장하고 201로 `UserResponse`를 돌려준다.
5. 앱이 바로 로그인 요청을 보내 토큰을 저장하고 알림을 다시 예약한다 (로그인 흐름은 UC-02).

**대안·예외 흐름**

| 시점 | 조건 | 결과 |
|---|---|---|
| 2 | 형식·규칙 위반 | 400 `VALIDATION_ERROR`, `fields`에 칸별 메시지. 앱은 입력칸 옆에 표시 |
| 3 | 이미 가입된 이메일 | 409 `EMAIL_ALREADY_EXISTS` |
| 3 | 이미 쓰는 닉네임 | 409 `NICKNAME_ALREADY_EXISTS` |
| 4 | 동시 가입으로 저장 실패 | 이메일 → 닉네임 순서로 다시 조회해 위 409 중 하나로 응답. 그 밖의 무결성 오류는 500 `INTERNAL_ERROR` |

---

### UC-02·03 로그인과 토큰 재발급

| 항목 | 내용 |
|---|---|
| 개요 | 회원이 로그인해 토큰을 받고, 앱은 Access Token이 만료되면 Refresh Token으로 재발급해 요청을 이어간다 |
| 액터 | 비회원(로그인 전), 회원 |
| 사전 조건 | 가입된 계정이 있다. 재발급은 앱에 Refresh Token이 저장돼 있다 |
| 사후 조건 | 로그인: Access·Refresh Token이 기기 보안 저장소에 저장되고 홈으로 이동한다. 일반 회원이면 다른 기기의 세션이 끊긴다. 재발급: 이전 Refresh Token은 폐기되고 새 토큰 쌍이 저장된다 |
| 관련 API | `POST /api/auth/login`, `POST /api/auth/refresh`, `GET /api/me` |
| 관련 FR | FR-USER-02, FR-USER-03, FR-USER-05 |
| 규칙 | [user/rules §2·§3](../domains/user/rules.md#2-토큰), [conventions/api §2](../conventions/api.md#2-인증), [스펙 018](../specs/018-single-device-login/) |

**기본 흐름 — 로그인**

1. 비회원이 이메일·비밀번호를 입력한다.
2. 서버가 이메일+IP의 로그인 잠금 여부를 확인한다.
3. 서버가 회원을 찾고 비밀번호를 비교한다(트랜잭션 밖, 없는 이메일도 더미 해시로 비교).
4. 서버가 회원 행을 잠그고 비밀번호·정지 여부를 다시 확인한다.
5. 일반 회원이면 `token_version`을 올리고 모든 Refresh Token을 지운다(단일 기기 로그인).
6. 서버가 Access·Refresh Token을 발급해 200 `LoginResponse`로 돌려준다.
7. 앱이 토큰을 저장하고 화면 기록을 홈 하나로 바꾼 뒤 알림을 다시 예약한다.

**기본 흐름 — 재발급 (앱 자동)**

1. 회원의 API 요청이 401을 받는다.
2. 앱이 `POST /api/auth/refresh`를 한 번만 보낸다(동시에 여러 요청이 401이어도 1번).
3. 서버가 Refresh Token을 확인하고 새 토큰 쌍을 발급한 뒤 이전 토큰을 폐기한다(회전).
4. 앱이 새 토큰을 저장하고 원래 요청을 한 번 다시 보낸다.

**대안·예외 흐름**

| 시점 | 조건 | 결과 |
|---|---|---|
| 로그인 2 | 실패 횟수 초과로 잠김 | 429 `TOO_MANY_ATTEMPTS` |
| 로그인 3 | 이메일이 없거나 비밀번호가 틀림 | 401 `INVALID_CREDENTIALS` (계정 존재 여부 구분 없음). 실패 횟수 증가 |
| 로그인 4 | 정지된 계정 + 비밀번호 맞음 | 403 `ACCOUNT_SUSPENDED` + `suspendedUntil`. 토큰 없음 |
| 로그인 5 | 관리자 계정 | 다른 기기 세션을 끊지 않는다 |
| 다른 기기 | 같은 계정으로 다른 기기에서 로그인함 | 이 기기의 다음 요청·재발급이 일반 401 → 로그인 화면 |
| 재발급 3 | 교체된 지 짧은 시간 안의 첫 재요청(응답 끊김) | 새 토큰 쌍으로 응답, 그때 내준 토큰은 지움 |
| 재발급 3 | 교체된 토큰 재사용(위 허용 밖) | 그 사용자의 Refresh Token 전부 삭제 + `token_version` 증가 → 401 `UNAUTHORIZED` |
| 재발급 3 | 로그아웃·일괄 무효화된 토큰 | 401 `UNAUTHORIZED`만 (다른 세션 유지) |
| 재발급 후 | 서버가 거절(401·403) | 세션 종료 알림 → 독서 기록 기기 보관 → 토큰 삭제·알림 취소 → 로그인 화면 |
| 재발급 후 | 네트워크 오류·5xx | 토큰 유지, 원래 요청만 실패 |
| 아무 요청 | 토큰 버전 확인 중 DB 장애 | 500 `INTERNAL_ERROR` (토큰 거절 아님) |

---

### UC-08·09 책 검색과 등록

| 항목 | 내용 |
|---|---|
| 개요 | 회원이 YES24에서 책을 찾아 서재에 담거나, 검색되지 않는 책을 직접 등록한다 |
| 액터 | 회원, YES24 Open API |
| 사전 조건 | 로그인 상태. 서버에 `YES24_API_KEY`가 설정돼 있다 |
| 사후 조건 | `books`에 내 책이 생기고, 1회차 독서 기록이 읽기 전·0쪽으로 생긴다 |
| 관련 API | `GET /api/books/search`, `GET /api/books/search/{itemId}`, `POST /api/books`, `PATCH /api/reading-records/{id}` (등록 뒤 독서 설정) |
| 관련 FR | FR-READ-01, FR-READ-02, FR-READ-03, FR-READ-04 |
| 규칙 | [reading/rules §1](../domains/reading/rules.md#1-도서-검색과-서재) |

**기본 흐름**

1. 회원이 검색 화면에서 검색어를 입력한다(또는 바코드 버튼으로 ISBN-13을 읽어 검색어로 넣는다).
2. 서버가 YES24 검색(가벼운 목록)을 호출하고, ISBN 없는 세트 상품을 빼고 돌려준다.
3. 앱이 결과를 보여준다. 이미 서재에 있는 책은 "내 서재에 있는 책"으로 표시한다.
4. 회원이 책을 고르면 서버가 YES24 상세(쪽수·소개)를 불러온다.
5. 회원이 등록 화면에서 현재 쪽·목표·공개 여부를 정하고 등록한다.
6. 서버가 책을 저장하고 1회차 기록을 만든 뒤 201로 돌려준다.
7. 앱이 회차 설정을 `PATCH`로 저장하고 서재로 이동한다.

**대안 흐름 — 직접 등록**

- 1a. 회원이 "직접 등록"을 골라 제목·저자·전체 쪽수 등을 입력한다(표지 사진은 "준비 중", [TODO-2](../known-issues.md#todo-2)).
- 1b. 6단계로 이어진다. 직접 등록한 책은 YES24 번호가 없어 중복 등록 제한이 없다.

**예외 흐름**

| 시점 | 조건 | 결과 |
|---|---|---|
| 2 | 검색어 없음, 카테고리·정렬 값 오류 | 400 `VALIDATION_ERROR` |
| 2 | YES24 장애 | 500 `INTERNAL_ERROR` (502 구분은 [TODO-17](../known-issues.md#todo-17)) |
| 4 | YES24에 없는 상품 | 404 `NOT_FOUND` |
| 6 | 제목 없음, 쪽수 1 미만, 글자 수 초과 | 400 `VALIDATION_ERROR` |
| 6 | 같은 YES24 책을 다시 등록 | 409 `CONFLICT` → 앱이 서재의 같은 책으로 안내 |
| 7 | 설정 저장 실패 | 앱이 한 번 더 보내고, 그래도 실패하면 "책은 담았어요"와 저장하지 못한 값을 안내 ([ISSUE-BUG-20](../known-issues.md#issue-bug-20)) |

---

### UC-11 독서 세션 기록

| 항목 | 내용 |
|---|---|
| 개요 | 회원이 타이머로 책을 읽고, 종료 화면에서 시간·끝 페이지·문장(·인증 사진)을 저장한다 |
| 액터 | 회원 |
| 사전 조건 | 서재에 책이 있다. 최근 회차가 완독이 아니다 |
| 사후 조건 | `reading_sessions`에 세션이 생기고 회차의 현재 페이지·상태가 갱신된다(마지막 쪽이면 완독). 문장이 있으면 `sentences`에 저장된다. 보상은 아직 주지 않는다(UC-13) |
| 관련 API | `POST /api/reading-sessions` |
| 관련 FR | FR-READ-07, FR-READ-08, FR-READ-09, FR-READ-13 |
| 규칙 | [reading/rules §2·§3](../domains/reading/rules.md#3-독서-세션), [architecture §4.1](../architecture.md#41-독서--보상) |

**기본 흐름**

1. 회원이 책 상세에서 독서 시작을 누른다. 앱이 오늘의 일부 알림을 취소한다.
2. 타이머가 흐른다. 앱은 재던 시간을 기기에 계정별로 보관한다.
3. 최소 시간이 지나면 종료 버튼이 열리고, 회원이 종료를 누른다.
4. 종료 화면에서 회원이 끝 페이지, 인상 깊은 문장(선택), 인증 사진(선택, UC-12)을 입력하고 저장한다.
5. 서버가 시간·페이지 범위를 검사하고, 붙을 회차를 고른다(진행 중 회차, 없으면 1회차 생성).
6. 서버가 한 트랜잭션에서 세션 저장, 인증 연결(`photoVerificationId`가 내 미사용 `PASSED` 인증이면), 문장 저장(쪽 번호 = 끝 페이지), 회차 현재 페이지·상태 갱신을 한다.
7. 서버가 201로 세션(`id` = `readingSessionId`)을 돌려준다.
8. 앱이 보관 기록을 지우고 알림을 다시 예약한 뒤 독서 완료 화면(UC-13)으로 이동한다.

**대안·예외 흐름**

| 시점 | 조건 | 결과 |
|---|---|---|
| 2 | 앱이 꺼지거나 로그인 세션이 끝남 | 기록을 기기에 보관. 다시 서재에 들어오면 이어서 하기·버리기를 묻는다 |
| 2 | 최대 시간 도달 | 타이머가 멈추고 안내 |
| 5 | 시간이 범위 밖 | 400 `VALIDATION_ERROR` |
| 5 | 끝 페이지가 전체 쪽수 초과·시작보다 작음 | 400 `VALIDATION_ERROR` |
| 5 | 최근 회차가 완독 | 409 `CONFLICT` (새 회차 안내, UC-14) |
| 5 | 남의 책 | 404 `NOT_FOUND` |
| 6 | 문장 규칙 위반 | 세션까지 전부 취소, 400 `VALIDATION_ERROR` |
| 6 | 인증 번호가 맞지 않음 | 연결만 건너뛰고 저장은 성공 |
| 7 | 응답만 끊긴 뒤 다시 시도 | 세션이 2건이 될 수 있다 ([ISSUE-BUG-3](../known-issues.md#issue-bug-3)) |

---

### UC-12 독서 인증

| 항목 | 내용 |
|---|---|
| 개요 | 회원이 읽은 책 페이지 사진을 올리면 AI가 글자를 읽어 통과·확인 불가·실패로 판정한다 |
| 액터 | 회원, Gemini API |
| 사전 조건 | 독서 종료 화면에 있다. 서버에 `GEMINI_API_KEY`가 설정돼 있다 |
| 사후 조건 | `certifications`에 판정 결과가 회차 기준으로 쌓인다(사진은 저장하지 않음). `PASSED`면 세션 저장 때 세션에 연결된다 |
| 관련 API | `POST /api/reading-records/{id}/certifications` (앱), `GET /api/reading-records/{id}/certifications` (앱 미사용, [ASK-26](../known-issues.md#ask-26)) |
| 관련 FR | FR-READ-10 |
| 규칙 | [reading/rules §5](../domains/reading/rules.md#5-독서-인증), [스펙 004](../specs/004-reading-certification-app/), [스펙 017](../specs/017-certification-duplicate-linked/) |

**기본 흐름**

1. 회원이 종료 화면에서 사진을 찍거나 고른다.
2. 앱이 가장 최근 회차로 사진(`image`)을 보내고 응답을 기다린다.
3. 서버가 회차 소유권을 확인하고, 트랜잭션 밖에서 사진을 줄여 Gemini에 글자 추출을 요청한다.
4. 서버가 판정한다: 책 페이지가 아니라고 확실하거나 세션에 쓴 내 `PASSED` 인증과 글자가 많이 겹치면 `FAILED`, 글자가 부족하면 `UNVERIFIED`, 아니면 `PASSED`.
5. 서버가 회차를 다시 확인하고 결과를 저장해 201로 돌려준다.
6. 앱은 `PASSED`면 인증 번호를 세션 저장(UC-11)에 담는다.

**대안·예외 흐름**

| 시점 | 조건 | 결과 |
|---|---|---|
| 2 | 사진 없음, 이미지가 아님, 읽지 못함, 크기 초과 | 400 `VALIDATION_ERROR` |
| 3 | 남의 회차, 또는 AI 대기 중 회차가 지워짐 | 404 `NOT_FOUND` |
| 3 | AI 연결 실패·5xx | 규칙에 맞으면 한 번 다시 시도 |
| 3 | AI 시간 초과·다시 시도 실패 | 빈 결과 → `UNVERIFIED` (장애 구분은 [TODO-24](../known-issues.md#todo-24)) |
| 3 | AI 사용 한도 초과(429) | `PASSED` + `ai_skipped`. 사진 인증 보상에서는 제외 (임시 규칙, [TODO-23](../known-issues.md#todo-23)) |
| 6 | `UNVERIFIED`·`FAILED` | 앱이 사진을 지우고 다시 찍게 안내. 인증 없이도 세션은 저장할 수 있다 |

---

### UC-13 독서 완료 보상 받기

| 항목 | 내용 |
|---|---|
| 개요 | 세션 저장 뒤 독서 완료 화면이 그 세션의 보상(경험치·퀘스트·D-day·레벨업)을 받는다. 세션당 한 번이다 |
| 액터 | 회원 |
| 사전 조건 | UC-11로 저장한 내 세션이 있다 |
| 사후 조건 | 경험치(부스터 반영)·퀘스트 진행·달성 보상이 지급되고, 세션 날짜가 D-day 달력에 "읽음"으로 기록되고, 필요하면 레벨업·승급 보상과 방어권 정산이 일어난다. `reading_session_rewards`·`reward_transactions`에 기록된다 |
| 관련 API | `POST /api/rewards/reading-sessions/{readingSessionId}`, `GET /api/quests` |
| 관련 FR | FR-REWARD-02, FR-REWARD-03, FR-REWARD-04, FR-REWARD-05, FR-REWARD-06, FR-REWARD-09, FR-DDAY-02, FR-DDAY-04 |
| 규칙 | [reward/rules §1](../domains/reward/rules.md#1-독서-완료-보상), [§2](../domains/reward/rules.md#2-경험치), [dday/rules §3](../domains/dday/rules.md#3-연속-일수와-방어권), [decisions/0003](../decisions/0003-reward-on-complete-screen.md) |

**기본 흐름**

1. 앱이 독서 완료 화면에 들어오며 보상 API를 부른다.
2. 서버가 사진 인증 여부를 조회한다(트랜잭션 시작 전).
3. 서버가 보상 계정을 잠그고, 내 세션인지와 최소 시간을 확인한다.
4. 기본 보상을 아직 안 받았으면: 독서 경험치 지급(부스터 반영) → 일일·주간 퀘스트 진행과 달성 보상 → 세션 날짜 전 빈 날 방어권 정산 → (그날이 "방어"였으면 방어권 환불) → 세션 날짜를 "읽음"으로 기록.
5. 사진 인증된 세션이면 추가 경험치를 지급한다.
6. 연속 일수를 다시 계산해 계정에 반영하고, 레벨업이면 승급 보상을 준다.
7. 서버가 지급 내역과 현재 상태를 200으로 돌려준다(`baseGranted=true`).
8. 앱이 획득 내역·퀘스트·연속 일수를 보여주고 알림을 다시 예약한다(처음이면 알림 권한 요청).

**대안·예외 흐름**

| 시점 | 조건 | 결과 |
|---|---|---|
| 1 | 같은 세션으로 다시 요청 | 처음 내역을 그대로, `baseGranted=false` |
| 1 | 완료 화면 요청이 실패한 채 나감 | 이후 `GET /api/rewards`·`GET /api/dday` 때 서버가 정산 범위 안의 세션을 대신 지급 ([스펙 023](../specs/023-reward-settlement/)) |
| 2 | 사진 인증 조회 실패 | 기본 보상만 지급 |
| 3 | 잠금 대기 초과 | 409 `CONCURRENCY_001` |
| 3 | 세션이 없거나 남의 세션 | 404 `REWARD_005` |
| 3 | 최소 시간 미만 세션 | 400 `REWARD_007` |
| 4 | 방어권 부족 | 거기서 정산을 멈추고 연속이 끊긴다 |

---

### UC-17 문장·리뷰·독후감 작성

| 항목 | 내용 |
|---|---|
| 개요 | 회원이 독서 중 문장을 남기고, 완독 뒤 책 리뷰(별점·한줄평)와 회차 독후감을 쓴다 |
| 액터 | 회원 |
| 사전 조건 | 문장: 내 회차가 있다. 리뷰: 그 책의 회차 중 완독이 있다. 독후감: 그 회차가 완독이다 |
| 사후 조건 | `sentences`·`reviews`(책당 1개)·`book_reports`(회차당 1개)가 생기거나 바뀐다. 공개한 글은 커뮤니티·한줄평 목록에 나온다. 독후활동 이벤트가 발행된다(받는 곳 없음, [TODO-14](../known-issues.md#todo-14)) |
| 관련 API | `POST /api/reading-records/{id}/sentences`, `GET`·`PUT /api/reading-records/{id}/review`, `POST /api/books/{bookId}/review`, `PATCH`·`DELETE /api/reviews/{reviewId}`, `PATCH`·`DELETE /api/book-reports/{bookReportId}` |
| 관련 FR | FR-REVIEW-01, FR-REVIEW-03, FR-REVIEW-04, FR-REVIEW-05 |
| 규칙 | [review/rules §1·§2·§3](../domains/review/rules.md#2-리뷰별점한줄평) |

**기본 흐름 (독후 활동 화면)**

1. 완독하면 앱이 독후감 쓰기를 안내하고, 회원이 독후 활동 화면을 연다.
2. 앱이 `GET /api/reading-records/{id}/review`로 기존 리뷰·독후감을 불러온다.
3. 회원이 별점(필수)·한줄평·스포일러·공개 여부와 독후감 본문·공개 여부를 입력하고 저장한다.
4. 서버가 회차 완독 여부를 확인하고, 리뷰는 책 기준으로 만들거나 고치고, 독후감은 회차 기준으로 만들거나 고친다(본문이 바뀌면 `revision` +1).
5. 서버가 리뷰·독후감을 함께 200으로 돌려준다.

**대안 흐름**

- 3a. 독서 중 문장: 세션 저장(UC-11)과 함께 저장하거나, 문장 API로 따로 추가한다(앱은 세션 저장으로만 보냄).
- 3b. 독후감 본문을 빈 문자열로 보내면 독후감을 지운다. 한줄평을 빈 문자열로 보내면 한줄평만 지운다.
- 3c. 독후감 상세 화면에서 공개 여부를 바꾸거나(`PATCH`) 지운다(`DELETE`). 리뷰는 작성자가 지울 수 있고 지운 뒤 다시 쓸 수 있다.

**예외 흐름**

| 시점 | 조건 | 결과 |
|---|---|---|
| 3 | 별점 범위 밖, 길이 초과, 한줄평 줄바꿈 | 400 `VALIDATION_ERROR` |
| 4 | 완독 전 | 409 `READING_NOT_COMPLETED` |
| 4 | 회차·책이 없거나 남의 것 | 404 `READING_RECORD_NOT_FOUND` · `BOOK_NOT_FOUND` |
| 4 | 같은 책에 리뷰를 다시 생성(`POST`) | 409 `REVIEW_ALREADY_EXISTS` → 수정 API 사용 |
| 4 | 같은 회차에 독후감이 동시에 생성됨 | 409 `BOOK_REPORT_ALREADY_EXISTS` → 다시 조회 뒤 수정 |

---

### UC-21·22 글 신고와 블라인드 처리

| 항목 | 내용 |
|---|---|
| 개요 | 회원이 남의 한줄평·공개 독후감·공개 문장을 신고하고, 신고가 쌓이면 자동 블라인드된다. 관리자는 신고된 글을 보고 블라인드하거나 해제한다 |
| 액터 | 회원(신고), 관리자(처리) |
| 사전 조건 | 신고: 신고할 글이 내 화면(한줄평 목록, 커뮤니티)에서 보인다. 처리: `ADMIN` 토큰이 있다 |
| 사후 조건 | 신고 기록이 생기고 신고 수가 오른다. 기준 이상이면 글이 블라인드된다. 관리자가 해제하면 신고 수가 0이 되고 신고 기록은 남는다 |
| 관련 API | `POST /api/reviews/{reviewId}/reports`, `POST /api/book-reports/{bookReportId}/reports`, `POST /api/sentences/{sentenceId}/reports`, `GET /api/admin/{reviews,book-reports,sentences}/reported`, `PATCH /api/admin/reviews/{reviewId}/blind`, `PATCH /api/admin/book-reports/{bookReportId}/blind`, `PATCH /api/admin/sentences/{sentenceId}/blind` |
| 관련 FR | FR-REVIEW-08, FR-REVIEW-09, FR-ADMIN-01, FR-ADMIN-02 |
| 규칙 | [review/rules §4·§5](../domains/review/rules.md#4-한줄평-목록좋아요신고), [스펙 012](../specs/012-community-report/), [스펙 011](../specs/011-request-limits/) |

**기본 흐름 — 신고 (회원)**

1. 회원이 글의 신고 버튼을 누르고 사유(`SPOILER`·`ABUSIVE`·`SPAM`·`INAPPROPRIATE`·`OTHER`)를 고른다. `OTHER`면 상세를 쓴다.
2. 서버가 회원 행을 잠그고 오늘 신고 횟수를 확인한다.
3. 서버가 글이 커뮤니티에서 보이는지, 내 글이 아닌지, 이미 신고했는지 확인한다.
4. 서버가 신고를 저장하고 신고 수를 원자적으로 올린다. 기준 이상이면 블라인드한다.
5. 201을 돌려주고, 앱은 신고한 글을 내 화면에서 바로 숨긴다.

**기본 흐름 — 처리 (관리자)**

1. 관리자가 신고된 글 목록을 블라인드 여부로 걸러 조회한다(신고 수 많은 순, 정지 회원 글 포함).
2. 관리자가 글을 골라 `blinded: true`(블라인드) 또는 `false`(해제)를 보낸다.
3. 서버가 상태를 바꾼다. 해제면 신고 수를 0으로 돌린다. 200으로 항목을 돌려준다.

**대안·예외 흐름**

| 시점 | 조건 | 결과 |
|---|---|---|
| 신고 1 | `OTHER`인데 상세 없음, 길이 초과 | 400 `VALIDATION_ERROR` |
| 신고 2 | 하루 신고 제한 초과 | 429 `TOO_MANY_ATTEMPTS` (거절된 신고는 세지 않음) |
| 신고 3 | 내 한줄평 / 내 독후감·문장 | 400 `CANNOT_REPORT_OWN_REVIEW` / `CANNOT_REPORT_OWN_CONTENT` |
| 신고 3 | 같은 글을 다시 신고 | 409 `ALREADY_REPORTED` |
| 신고 3 | 볼 수 없는 글(비공개·블라인드·정지 회원 글 등) | 404 `REVIEW_NOT_FOUND` · `BOOK_REPORT_NOT_FOUND` · `SENTENCE_NOT_FOUND` |
| 처리 | `ADMIN`이 아님 | 403 `FORBIDDEN` |
| 처리 | 없는 글 | 404 (`REVIEW_NOT_FOUND` 등) |
| 처리 | 관리자 앱 화면 | 없음. http 요청으로 처리 ([ASK-25](../known-issues.md#ask-25)) |

---

### UC-25·26 상점 구매와 부스터 사용

| 항목 | 내용 |
|---|---|
| 개요 | 회원이 재화로 방어권·경험치 부스터를 사고, 홈에서 부스터를 켜 책 읽는 동안 독서 경험치를 늘린다 |
| 액터 | 회원 |
| 사전 조건 | 구매: 재화가 충분하다. 사용: 부스터를 1개 이상 가지고 있다 |
| 사후 조건 | 구매: 재화가 차감되고 보유 아이템이 늘며 이력이 남는다. 사용: 부스터 1개가 줄고 적용 시간이 생긴다. 남은 시간은 책 읽는 동안에만 줄고 독서 완료 보상 때 차감된다 |
| 관련 API | `GET /api/shop/items`, `POST /api/shop/items/{itemId}/purchase`, `POST /api/rewards/boosters/use`, `GET /api/rewards` |
| 관련 FR | FR-REWARD-07, FR-REWARD-08 |
| 규칙 | [reward/rules §3](../domains/reward/rules.md#3-경험치-부스터), [§5](../domains/reward/rules.md#5-상점), [§7](../domains/reward/rules.md#7-동시성), [스펙 015](../specs/015-booster-use-once/), [스펙 016](../specs/016-shop-purchase-once/) |

**기본 흐름 — 구매**

1. 회원이 상점에서 상품 목록과 내 재화를 본다.
2. 회원이 상품·수량을 고르고 구매한다. 앱은 화면의 그 상품 보유 개수(`ownedQuantity`)를 함께 보낸다. 요청 중에는 버튼을 막는다.
3. 서버가 보상 계정을 잠그고 `ownedQuantity`를 서버 보유 개수와 비교한 뒤 잔액을 확인한다.
4. 서버가 가격 × 수량만큼 재화를 빼고 묶음 수량 × 수량만큼 아이템을 지급한다.
5. 200으로 결과를 돌려주고, 앱이 재화·보유 개수를 갱신한다.

**기본 흐름 — 부스터 사용**

1. 회원이 홈 "나의 보유 아이템"에서 부스터 사용을 누르고 확인한다. 앱은 화면의 부스터 보유 개수(`ownedBoosters`)를 보낸다.
2. 서버가 보상 계정을 잠그고 `ownedBoosters`를 비교한 뒤 부스터 1개를 쓴다.
3. 앱의 부스터 위젯이 남은 시간을 보여주고, 책을 읽는 동안에만 줄인다.
4. 다음 독서 완료 보상(UC-13)에서 적용 시간 비율만큼 경험치가 늘고 남은 시간이 차감된다.

**대안·예외 흐름**

| 시점 | 조건 | 결과 |
|---|---|---|
| 구매 2 | 수량 범위 밖, 보유 개수가 음수·정수가 아님 | 400 `VALIDATION_ERROR` |
| 구매 3 | 판매 중이 아닌 상품 | 404 `SHOP_001` |
| 구매 3 | `ownedQuantity`가 서버와 다름(이미 처리된 재시도 등) | 409 `SHOP_002`, 재화 차감 없음 → 앱이 다시 조회해 안내 ([ISSUE-LIMIT-9](../known-issues.md#issue-limit-9)) |
| 구매 3 | 재화 부족 | 400 `REWARD_001` |
| 구매·사용 3 | 잠금 대기 초과(연타 등) | 409 `CONCURRENCY_001` |
| 사용 2 | `ownedBoosters`가 서버와 다름 | 409 `REWARD_008`, 부스터 쓰지 않음 |
| 사용 2 | 부스터 없음 | 400 `REWARD_006` → 상점 안내 |
| 사용 2 | 이미 켜진 부스터가 있음 | 부스터가 하나 더 쌓이고 켠 순서대로 쓴다 |

---

### UC-28 D-day 목표 설정과 연속 독서 확인

| 항목 | 내용 |
|---|---|
| 개요 | 회원이 D-day 목표를 저장하고, 서버가 기록한 달력으로 연속 독서 일수를 확인한다. 조회 때 받지 못한 보상과 방어권이 정산된다 |
| 액터 | 회원 |
| 사전 조건 | 로그인 상태 |
| 사후 조건 | 목표 목록이 보낸 목록으로 바뀐다. 조회 때 받지 못한 독서 보상이 지급되고, 놓친 날이 방어권으로 "방어" 기록될 수 있다 |
| 관련 API | `GET /api/dday`, `PUT /api/dday` |
| 관련 FR | FR-DDAY-01, FR-DDAY-02, FR-DDAY-03, FR-DDAY-04, FR-REWARD-09 |
| 규칙 | [dday/rules](../domains/dday/rules.md#1-목표), [decisions/0004](../decisions/0004-dday-records.md) |

**기본 흐름**

1. 회원이 D-day 화면을 연다. 앱이 `GET /api/dday`를 부른다.
2. 서버가 조회 트랜잭션 밖에서 받지 못한 독서 보상을 먼저 정산한다(UC-13과 같은 처리).
3. 서버가 마지막 기록 다음 날부터 어제까지의 빈 날을 방어권으로 정산한다.
4. 서버가 목표 목록, 달력(`read`·`protected`), 현재·최장 연속 일수를 돌려준다.
5. 회원이 목표를 추가·수정·삭제하고 저장한다. 앱은 목표 전체 목록을 `PUT`으로 보낸다.
6. 서버가 목록을 검사하고 id 있는 것은 수정, 없는 것은 추가, 빠진 것은 삭제한 뒤 GET과 같은 응답을 준다.

**대안·예외 흐름**

| 시점 | 조건 | 결과 |
|---|---|---|
| 1 | 조회 실패 | 앱이 "다시 불러오기"를 보이고 추가·저장을 막는다 |
| 2 | 정산 실패 | 경고 로그 후 정산만 멈추고 조회는 정상 응답 |
| 3 | 방어권 부족 / 연속 0일 | 정산을 멈춤(연속 끊김) / 방어권을 쓰지 않음 |
| 5 | 클라이언트가 `records`를 보냄 | 무시 (달력은 서버만 기록) |
| 6 | 목표 개수 초과, 제목 길이, 날짜 없음, 권수 범위, 같은 id 중복 | 400 `VALIDATION_ERROR` (`message`로 구분) |
| 6 | 저장 응답이 끊김 | 앱이 목록을 다시 불러와 저장하려던 목록과 같으면 성공으로 처리 |
| — | 완료 권수 | 사용자가 직접 입력 (완독과 자동 연결은 [TODO-12](../known-issues.md#todo-12)) |

---

### UC-29 독서 알림 설정

| 항목 | 내용 |
|---|---|
| 개요 | 회원이 알림을 켜고 끄거나 이른 아침·늦은 저녁 알림만 끄고 주간 목표 시간을 정한다. 앱은 서버 값으로 기기 로컬 알림을 다시 예약한다 |
| 액터 | 회원 (알림 표시는 기기 OS, UC-30) |
| 사전 조건 | 로그인 상태. 기기 알림 권한이 있어야 예약된다 |
| 사후 조건 | `reminder_settings`가 저장되고, 앱이 우리 알림(`reminder:`)을 모두 지운 뒤 오늘·내일 알림과 미접속·복귀 알림을 다시 예약한다 |
| 관련 API | `GET /api/me/reminder-status`, `PUT /api/me/reminder-settings` |
| 관련 FR | FR-REMIND-01, FR-REMIND-02, FR-REMIND-03 |
| 규칙 | [reminder/rules](../domains/reminder/rules.md#1-알림-목록), [스펙 014](../specs/014-reading-reminder/) |

**기본 흐름**

1. 회원이 마이페이지 "알림 설정"(또는 종 버튼)을 연다.
2. 앱이 알림용 상태를 조회해 현재 설정과 권한 상태를 보여준다. 서버는 조회 때 방어권 정산을 먼저 한다.
3. 회원이 알림 받기, 이른 아침·늦은 저녁 끄기, 주간 목표 시간을 바꾸고 저장한다.
4. 서버가 값을 검사해 저장하고 저장된 설정을 200으로 돌려준다.
5. 앱이 알림용 상태로 예약할 알림 목록을 만들고(겹침·금지 시간 규칙 적용) 기기에 다시 예약한다.

**대안·예외 흐름**

| 시점 | 조건 | 결과 |
|---|---|---|
| 2 | 권한을 아직 묻지 않음 | 안내를 누르면 앱 권한 창을 띄우고, 허용하면 바로 예약 |
| 2 | 권한 거부 | 휴대폰 설정으로 가는 안내. 예약하지 않음 |
| 3 | 알림 받기를 끔 | 아무 알림도 예약하지 않음 |
| 4 | 값 누락, 주간 목표 범위 밖 | 400 `VALIDATION_ERROR` (`fields` 있음) |
| 5 | 조회 실패·오프라인 | 기존 예약 유지 |
| — | 로그아웃·탈퇴·세션 만료 | 우리 알림을 모두 취소 |
| — | 웹 | 권한 안내를 보이지 않음 |

---

### UC-07 회원 탈퇴

| 항목 | 내용 |
|---|---|
| 개요 | 회원이 비밀번호를 확인하고 탈퇴한다. 서버는 모든 도메인의 내 데이터를 같은 트랜잭션에서 지운다 |
| 액터 | 회원 |
| 사전 조건 | 로그인 상태 |
| 사후 조건 | 회원, Refresh Token, 재설정 토큰, 로그인·재설정 제한 기록, 서재·독서 기록·세션·인증, 독후 활동, 보상 계정·이력, D-day, 알림 설정이 지워진다. 앱은 토큰을 지우고 알림을 취소하고 로그인 화면으로 간다 |
| 관련 API | `DELETE /api/me` |
| 관련 FR | FR-USER-09 |
| 규칙 | [user/rules §5](../domains/user/rules.md#5-회원-탈퇴), [architecture §3](../architecture.md#3-도메인끼리-연결) |

**기본 흐름**

1. 회원이 마이페이지에서 탈퇴를 고르고 현재 비밀번호를 입력한다.
2. 서버가 비밀번호를 비교한다.
3. 서버가 회원 행을 잠그고 `UserWithdrawnEvent`를 발행한다. review·reward·dday·reading·reminder 리스너가 같은 트랜잭션에서 각자의 데이터를 지운다.
4. 서버가 Refresh Token·재설정 토큰·로그인 제한 기록과 회원을 지우고 204를 돌려준다.
5. 앱이 토큰을 지우고(알림 모두 취소) 화면 기록을 로그인 화면 하나로 바꾼다.

**대안·예외 흐름**

| 시점 | 조건 | 결과 |
|---|---|---|
| 2 | 비밀번호가 틀림 | 400 `VALIDATION_ERROR` (`fields`: `currentPassword`) |
| 3 | 리스너 중 하나라도 실패 | 트랜잭션 전체 취소, 회원은 남음 (500 `INTERNAL_ERROR`) (추정: 실패 응답 코드는 공통 처리 기준) |
| 4 이후 | 같은 이메일로 다시 가입 | 새 회원으로 가입된다. 이전 데이터는 남지 않는다 |
