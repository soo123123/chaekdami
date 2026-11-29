> 상태: draft · 작성: 2026-11-29 · 기준: main@6ae1319 · 담당: BE1 · 승인: BE1, BE2
> 요구사항: [requirements.md](./requirements.md)

# 019 · 독서 기록 부정 획득 막기 (ISSUE-SEC-3) — Design

## ① 흐름

```
[책 등록] ── POST /api/books ─▶ BookController ─▶ BookService.createBook
  1. 제목 없음 → 400 (지금과 같음)
  2. totalPages 없음·0 이하 → 400 (지금과 같음)
  3. totalPages > 5000 → 400 "전체 쪽수는 5000쪽 이하여야 합니다."        R1.2
  4. 이하 지금과 같음                                                    R1.1

[독서 종료] ── POST /api/reading-sessions ─▶ ReadingSessionController ─▶ ReadingSessionService.create
  1. 필수값, 내 책, 지금 읽는 회차 찾기 (지금과 같음)
  2. 사용자 잠금: ReadingUserLock.lock(userId)  (트랜잭션 끝까지)            R2.4, R3.4
  3. now = 지금, start = now − readingTime
  4. ReadingSession.of(...)로 시간·페이지 검사 (지금과 같음)
  5. 내 세션 중 endedAt > start 인 것이 있으면 → 409                         R2.2, R2.3, R2.5
       "이미 기록된 독서 시간과 겹칩니다. 독서 기록을 확인해 주세요."
  6. start 날짜(서버 날짜)의 내 세션 durationSeconds 합 + readingTime > 12시간 → 409   R3.2, R3.3
       "하루 독서 시간은 최대 12시간까지 기록할 수 있습니다."
  7. 회차 갱신, 세션 저장, 인증 연결, 문장 저장 (지금과 같음)                  R2.1, R3.1
```

- **겹침 판정이 한 조건인 이유**: 서버는 모든 세션의 `endedAt`을 요청 받은 시각으로 정한다. 그래서 기존 세션은 모두 `startedAt < now`이고, 기존 세션 `[s, e)`와 새 구간 `[start, now)`가 겹치는 조건은 `e > start` 하나로 줄어든다. 맞닿은 경우(`e = start`)는 겹치지 않는다 (R2.3).
- **검사를 회차 갱신보다 먼저** 한다. 409를 던지면 트랜잭션이 취소돼서 아무것도 남지 않는다 (R2.2, R3.2).
- **그날의 기준**: `TodayReadingService`와 같이 서버 시간대의 `startedAt` 날짜를 쓴다 (`findByUserIdAndStartedAtBetween`). 자정에 걸친 세션은 시작한 날로 센다. 한국 시간 통일은 TODO-52에서 함께 바꾼다.
- **사용자 잠금**: 다른 책의 세션끼리도 겹치면 안 되므로, 회차나 책이 아니라 사용자 단위로 잠가야 한다. reading에는 사용자별 행이 없어서 `users` 행을 잠근다. reading은 user 패키지를 직접 부르지 않고 port를 둔다 (`SessionSentenceRecorder`와 같은 방식). 구현은 이미 있는 `UserRepository.findByIdForUpdate`를 부르기만 한다.

### 상황별 결과

| 상황 | 결과 |
|---|---|
| 10:00~10:30 세션이 있는데 10:40에 "10분" 저장 (start 10:30) | 201 (맞닿음) |
| 10:00~10:30 세션이 있는데 10:40에 "20분" 저장 (start 10:20) | 409 겹침 |
| A책을 읽은 직후 B책으로 같은 시간대를 보냄 | 409 겹침 (다른 책 포함) |
| 응답이 끊겨 앱이 같은 저장을 다시 보냄 | 409 겹침 (세션 1건만 남음. ISSUE-BUG-3) |
| "2시간" 저장을 동시에 5개 보냄 | 1개 201, 4개 409 |
| 오늘 11시간 50분을 기록했는데 "20분" 저장 | 409 하루 상한 |
| 6000쪽 책 등록 | 400 |

## ② 바뀌는 것

| 구분 | 변경 | 관련 R |
|---|---|---|
| API 요청 | 없음 | |
| API 응답 | 성공 응답은 바뀌지 않음 | |
| API 오류 | `POST /api/books`: `totalPages` > 5000이면 `400 VALIDATION_ERROR` (지금의 "1 이상" 오류와 같은 형식) | R1.2 |
| API 오류 | `POST /api/reading-sessions`: 시간이 겹치면 `409 CONFLICT`, 하루 12시간을 넘으면 `409 CONFLICT`. 서로 다른 `message`로 구분한다 (reading은 code enum이 없음) | R2.2, R3.2, R4.1 |
| DB | 없음. 겹침 조회는 기존 `idx_reading_sessions_user_id_started_at` 인덱스를 쓴다 (❓ ⑤) | |
| 비즈니스 규칙 | 책 쪽수 최대 5000 · 같은 사용자의 세션 시간은 겹치지 않음 · 하루 합계 최대 12시간 · 세션 저장은 사용자 단위로 하나씩 | R1, R2, R3 |

## ③ 수정할 파일

| 파일 | 변경 내용 |
|---|---|
| `backend/src/main/java/com/chaekdami/reading/domain/Book.java` | `MAX_TOTAL_PAGES = 5000` 상수 |
| `backend/src/main/java/com/chaekdami/reading/application/BookService.java` | `createBook`에 5000쪽 상한 검사 |
| `backend/src/main/java/com/chaekdami/reading/domain/ReadingSession.java` | `MAX_DAILY_SECONDS = 12 * 60 * 60` 상수 |
| `backend/src/main/java/com/chaekdami/reading/application/ReadingSessionService.java` | `create`에 사용자 잠금, 겹침 검사, 하루 합계 검사 |
| `backend/src/main/java/com/chaekdami/reading/application/port/ReadingUserLock.java` | (새 파일) 사용자 단위 잠금 port |
| `backend/src/main/java/com/chaekdami/user/infrastructure/UserRowReadingUserLock.java` | (새 파일) `UserRepository.findByIdForUpdate`로 구현. `UserRepository`는 고치지 않음 |
| `backend/src/main/java/com/chaekdami/reading/infrastructure/ReadingSessionRepository.java` | `existsByUserIdAndEndedAtAfter`, 하루 합계 조회 (`sum(durationSeconds)`) 추가 |
| `backend/src/test/java/com/chaekdami/reading/application/BookServiceTest.java` | R1.1~R1.2 |
| `backend/src/test/java/com/chaekdami/reading/application/ReadingSessionServiceTest.java` | R2.1~R2.3, R2.5, R3.1~R3.3, 409 때 회차·인증·문장이 바뀌지 않음 |
| `backend/src/test/java/com/chaekdami/reading/application/ReadingSessionConcurrencyTest.java` | (새 파일) H2로 동시 요청 (R2.4, R3.4) |

## ④ 고칠 docs 문서

- [ ] `docs/domains/reading/api.md` — `POST /api/books` 400 조건, `POST /api/reading-sessions` 409 두 가지
- [ ] `docs/domains/reading/rules.md` — 2장 책 쪽수 상한, 3장 겹침·하루 상한·사용자 잠금
- [ ] `docs/architecture.md` — reading → user port(`ReadingUserLock`)가 도메인 사이 의존 목록에 있으면 추가
- [ ] `docs/known-issues.md` — (main에서) 진행 중 표 등록, ISSUE-SEC-3 비고에 "쪽수 경험치 상한은 BE2 스펙 021", 병합 뒤 해결 처리. ISSUE-LIMIT-1·ISSUE-BUG-3 비고 갱신

## ⑤ 남은 질문 (❓)

- ~~**BE2**: 쪽수 경험치 분당 상한을 맡아 줄 수 있는가?~~ → BE2가 [스펙 021](../021-page-experience-cap/)(PR 72)로 처리: 독서 시간 1분당 5쪽까지만 쪽수 경험치에 센다 (2026-11-29). 이 스펙과 겹치는 파일 없음.
- **BE3**: 세션 저장마다 `users` 행을 잠깐 잠근다 (토큰 발급·정지와 같은 행). 새 adapter 파일을 user 패키지에 두는 것에 동의하는가? 싫다면 대안은 reading 쪽에 사용자별 잠금 테이블을 새로 만드는 것이다 (DB 변경).
- **FE1**: 앱 수정은 없다. 다만 응답이 끊긴 뒤 다시 저장하면 이제 409 "겹칩니다"가 보인다 (실제로는 이미 저장됨). ISSUE-BUG-3을 앱에서 처리할 때 참고.
- **인덱스**: 겹침 조회(`user_id`, `ended_at`)는 기존 `(user_id, started_at)` 인덱스로 사용자 범위까지만 좁혀진다. 사용자당 세션 수가 적어 지금은 충분하다고 본다. TODO-43 ③(랭킹용 `ended_at` 인덱스) 논의 때 함께 정한다.

### 알려진 한계

- 이미 저장된 겹치는 세션, 5000쪽 넘는 책, 이미 지급된 경험치는 그대로다 (requirements 3).
- 앱이 보낸 독서 시간을 그대로 믿는 문제(ISSUE-LIMIT-1)는 남는다. 다만 겹침 금지 덕분에 실제 경과 시간보다 길게 쌓을 수는 없다. 예를 들어 1시간 동안 저장할 수 있는 독서 시간은 합쳐서 최대 1시간 + 처음 한 번의 2시간이다.

---

## 변경 기록

| 날짜 | 바뀐 내용 | 이유 | 결정 |
|---|---|---|---|
| | | | |
