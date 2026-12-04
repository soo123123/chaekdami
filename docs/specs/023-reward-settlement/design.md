> 상태: draft · 작성: 2026-12-04 · 기준: main@37be9da · 담당: BE2 · 승인: FE2, BE2
> 요구사항: [requirements.md](./requirements.md)

# 023 · 독서 보상 서버 정산 — Design

> 전제: requirements ❓에 대한 BE2 답(2026-12-04, FE2에 전달)을 따른다. FE2가 requirements에 반영하면 이 줄을 지운다.
> Q1 최근 7일 안에 끝난 세션만 · Q2 `GET /api/dday`도 정산 · Q3 알리지 않음 · Q4 한 번에 최대 10개 · Q5 응답은 바꾸지 않고 끝난 지 10분이 안 된 세션은 정산하지 않음

## ① 흐름

```
[홈·레벨·마이페이지·부스터 위젯] ── GET /api/rewards ─▶ RewardController
  ├ 1. ReadingRewardSettlementService.settle(userId)          (트랜잭션 밖)       R1, R2.1, R4
  │     ├ 받지 않은 세션 id 조회 (아래 조건, 끝난 순서, 최대 10개)                R1.3, R1.4
  │     └ 세션마다 ReadingSessionRewardService.grant(userId, sessionId)          R1.1, R1.2
  │          (지금 완료 화면 보상과 같은 메서드: 세션마다 자기 트랜잭션, 계정 잠금)
  └ 2. RewardService.getRewardStatus(userId)                  (지금 그대로)
        └ 놓친 날 방어권 정산 → 정산 뒤 상태 응답                                  R1.5, R2.1

[D-day 화면] ── GET /api/dday ─▶ DdayController
  ├ 1. ReadingRewardSettler.settle(userId)   (dday port → reward 정산 서비스)     R2.2
  └ 2. DdayService.get(userId)               (지금 그대로: 방어권 정산 → 응답)
```

### 정산 대상 세션

다음을 모두 만족하는 내 독서 세션. 세션 종료 시각(`ended_at`)은 서버가 저장 요청을 받은 시각이다.

| 조건 | 값 | 이유 | 관련 |
|---|---|---|---|
| 보상 기록(`reading_session_rewards`)이 없다 | — | 이미 받은 세션은 건너뜀 | R1.2 |
| 독서 시간 | 3분 이상 (`ReadingSession.MIN_SECONDS`) | 3분 미만은 조회에서 빼서 매번 시도하지 않음 | R1.3 |
| 끝난 시각 | 지금 − 7일 이후 | 옛 세션(스펙 001 이전 저장분)이 한꺼번에 지급되지 않게 | Q1 |
| 끝난 시각 | 지금 − 10분 이전 | 저장 직후에는 완료 화면이 직접 받게 둔다 | R3.1, Q5 |
| 개수·순서 | 끝난 순서대로 최대 10개 | 남은 것은 다음 조회 때 | R1.4, Q4 |

"지금"은 서버 시각(`LocalDateTime.now()`)이다. 한국 시간 통일(TODO-52)은 이 스펙 범위가 아니다.

### 왜 이렇게 하나

- **지급은 기존 `grant`를 그대로 쓴다.** 경험치·부스터·퀘스트·D-day 읽은 날·사진 인증 보상·방어권 환불까지 완료 화면과 같은 코드로 처리되어 결과가 같다 (R1.2). `grant`는 사진 인증 조회를 트랜잭션 밖에서 하고 세션마다 트랜잭션을 연다.
- **정산은 조회 트랜잭션 밖에서 먼저 한다.** `getRewardStatus`·`DdayService.get`은 `@Transactional`이라 그 안에서 `grant`를 부르면 한 세션의 실패가 조회 전체를 롤백 전용으로 만든다. 그래서 컨트롤러에서 정산을 먼저 부르고, 끝난 뒤 지금 조회를 그대로 부른다. 정산이 먼저 커밋되므로 그 세션 날짜에 방어권이 쓰이지 않는다 (R2.1).
- **완료 화면과 동시에 와도 한 번만 지급된다 (R3.3).** 정산과 완료 화면 모두 `grant` 안에서 계정을 먼저 잠그고 보상 기록을 확인한다. 뒤에 온 쪽은 기록을 보고 다시 지급하지 않으며, `reading_session_rewards (user_id, reading_session_id)` UNIQUE와 `reward_transactions` UNIQUE가 한 번 더 막는다.
- **10분 대기로 R3.1을 해결한다 (Q5).** 완료 화면은 저장 직후 보상을 요청하므로, 위젯 조회가 먼저 와도 10분 안의 세션은 정산하지 않아 완료 화면이 `baseGranted=true`(획득 강조)를 받는다. 응답 모양과 앱은 바뀌지 않는다. 완료 화면 요청과 정산이 같은 계정 잠금을 두고 기다리는 일(최대 3초)도 줄어든다.

### 실패 처리 (R4.1)

- 세션 하나의 `grant`가 실패하면(잠금 대기 초과 `CONCURRENCY_001`, 그 사이 세션이 지워져 `READING_SESSION_NOT_FOUND` 등) 경고 로그를 남기고 **그 조회의 정산을 멈춘다.** 남은 세션은 받지 않은 채로 다음 조회 때 다시 정산한다. 잠금 대기 초과는 다음 세션에서도 되풀이될 가능성이 높아 계속 시도하지 않는다.
- 정산 실패는 응답 오류로 바꾸지 않는다. 뒤의 조회는 지금처럼 동작한다.
- 이미 커밋된 세션의 보상은 그대로 둔다 (세션마다 트랜잭션).

### 비용

- 부스터 위젯이 30초마다 `GET /api/rewards`를 부른다. 정산할 세션이 없으면 **조회 쿼리 1번**으로 끝난다.
- 대상 조회는 `reading_sessions`의 `user_id`로 거른다 (기존 인덱스 `idx_reading_sessions_user_id_started_at`의 앞 열). 한 사용자의 7일 세션 수는 적어 새 인덱스는 만들지 않는다.

## ② 바뀌는 것

| 구분 | 변경 | 관련 R |
|---|---|---|
| API | 주소·요청·응답 모양 변경 없음. `GET /api/rewards`, `GET /api/dday`가 응답 전에 받지 않은 독서 보상을 정산한다 (응답 값이 정산 뒤 상태로 바뀔 수 있음) | R1.1, R2.2 |
| DB | 없음 (기존 `reading_session_rewards`·`reward_transactions` 사용) | |
| 비즈니스 규칙 | 독서 보상은 완료 화면 요청 외에, 끝난 지 10분 ~ 7일 사이의 받지 않은 세션을 보상·D-day 조회 때 서버가 지급한다. 한 번에 최대 10개 | R1, Q1, Q4, Q5 |

## ③ 수정할 파일

| 파일 | 변경 내용 |
|---|---|
| `backend/src/main/java/com/chaekdami/reward/application/ReadingRewardSettlementService.java` | 새 파일. `settle(userId)`: 대상 조회 → 세션마다 `grant`, 실패하면 멈춤. 7일·10분·10개 상수 |
| `backend/src/main/java/com/chaekdami/reward/infrastructure/ReadingSessionRewardRepository.java` | 받지 않은 세션 id 조회 쿼리 추가 (`ReadingSession` 중 보상 기록이 없는 것, 조건은 ①) |
| `backend/src/main/java/com/chaekdami/reward/presentation/RewardController.java` | `GET /api/rewards`에서 정산 뒤 `getRewardStatus` |
| `backend/src/main/java/com/chaekdami/dday/application/port/ReadingRewardSettler.java` | 새 파일. dday가 reward 정산을 부르는 port |
| `backend/src/main/java/com/chaekdami/dday/infrastructure/DdayReadingRewardSettler.java` | 새 파일. port 구현, `ReadingRewardSettlementService` 호출 (`DdayStreakReader`와 같은 방식) |
| `backend/src/main/java/com/chaekdami/dday/presentation/DdayController.java` | `GET /api/dday`에서 정산 뒤 `DdayService.get` |
| `backend/src/test/java/com/chaekdami/reward/application/ReadingRewardSettlementServiceTest.java` | 새 파일. 아래 테스트 |
| `backend/src/test/java/com/chaekdami/reward/presentation/` | `GET /api/rewards` 정산 뒤 응답 (필요하면) |
| `backend/src/test/java/com/chaekdami/dday/` | `GET /api/dday` 정산이 방어권 정산보다 먼저 (R2.2) |

앱(`frontend/`)은 바꾸지 않는다.

### 테스트

| 확인할 것 | 관련 |
|---|---|
| 받지 않은 세션이 정산되고 결과가 완료 화면 지급과 같다 (경험치·퀘스트·D-day 읽은 날·사진 인증) | R1.1, R1.2 |
| 3분 미만, 7일 넘은 세션, 끝난 지 10분이 안 된 세션은 정산하지 않는다 | R1.3, Q1, Q5 |
| 이미 받은 세션은 다시 지급하지 않는다 | R1.2 |
| 12개면 끝난 순서대로 10개만, 다음 호출에 나머지 2개 | R1.4, Q4 |
| 받지 않은 세션이 없으면 지금 조회와 같은 결과 | R1.5 |
| 어제 읽고 받지 못한 세션이 있으면 조회 때 어제에 방어권을 쓰지 않는다 (`GET /api/rewards`, `GET /api/dday` 모두) | R2.1, R2.2 |
| 정산 뒤 완료 화면 요청은 `baseGranted=false`로 같은 내역을 받는다. 동시에 와도 한 번만 지급 | R3.2, R3.3 |
| 한 세션이 실패해도 조회는 성공하고, 다음 호출에서 그 세션을 정산한다 | R4.1 |

## ④ 고칠 docs 문서

- [ ] `docs/domains/reward/api.md` — `GET /api/rewards` 설명에 조회 전 정산 추가
- [ ] `docs/domains/reward/rules.md` — §1 독서 완료 보상에 서버 정산(대상 조건·개수·실패 처리)
- [ ] `docs/domains/reward/overview.md` — 현재 상태의 "완료 화면에서만 보상" 제한 문구
- [ ] `docs/domains/dday/api.md` — `GET /api/dday` 설명에 조회 전 정산
- [ ] `docs/domains/dday/rules.md` — §3 방어권 정산 전에 받지 않은 보상을 먼저 정산
- [ ] `docs/known-issues.md` — (main에서) 병합 뒤 ISSUE-LIMIT-4 해결 처리, "🚧 진행 중 작업" 행 삭제

## ⑤ 남은 질문 (❓)

- FE2: requirements R3.1을 Q5 답("끝난 지 10분 안의 세션은 정산하지 않아 완료 화면이 직접 받는다")에 맞게 고쳐 주세요.
- 알려진 한계 (requirements 범위 안에서 받아들임):
  - 오프라인으로 완료 화면에서 10분 넘게 있다가 "다시 시도"하면, 그 사이 다른 조회가 정산해 "이미 받은 보상"으로 보일 수 있다. 지급은 한 번만 된다.
  - 7일 넘게 앱을 열지 않으면 그 사이 받지 않은 세션은 정산되지 않는다.
  - 완료 화면을 보지 못한 세션의 퀘스트는 그 날·그 주 퀘스트가 이미 만들어져 있을 때만 반영된다 (지금 규칙 그대로, requirements 범위 밖).

---

## 변경 기록

| 날짜 | 바뀐 내용 | 이유 | 결정 |
|---|---|---|---|
| | | | |
