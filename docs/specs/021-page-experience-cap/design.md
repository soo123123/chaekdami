> 상태: in-progress · 작성: 2026-11-29 · 기준: main@fd5f9f3 · 담당: BE2 · 승인: BE2(2026-11-29)
> 요구사항: [requirements.md](./requirements.md)

# 021 · 쪽수 경험치 상한 — Design

## ① 흐름

```
[독서 완료] ── POST /api/rewards/reading-sessions/{id} ─▶ ReadingSessionRewardService
  └ RewardService.grantReadingExperience (지금과 같음)
      └ ExperiencePolicy.readingExperience(독서 시간, 시작 페이지, 끝 페이지)
          1. 읽은 쪽수 = 끝 − 시작                                   (지금과 같음)
          2. 인정 쪽수 = min(읽은 쪽수, 독서 시간(초) × 5 ÷ 60, 내림)   R1.1, R1.2
          3. 독서 경험치 = 시간 경험치(1분당 1, 반올림) + 인정 쪽수 ÷ 5(반올림)   R1.3
      └ 부스터 비율 적용 (지금과 같음)                                  R1.5
  └ 사진 인증 추가 경험치 (지금과 같음)                                 R1.5
```

인정 쪽수는 **초 단위로 비례**한다. 독서 12초마다 1쪽이다. 시간 경험치처럼 분으로 반올림하지 않는 이유는, 반올림하면 30초 독서로 5쪽을 인정해 경계에서 조금 더 주기 때문이다. 차이는 세션당 최대 4쪽(경험치 1 이하)이다.

### 예시

| 독서 시간 | 읽은 쪽수 | 인정 쪽수 | 독서 경험치 (지금 → 바뀐 뒤) | R |
|---|---|---|---|---|
| 25분 40초 | 12 | 12 (상한 128) | 28 → 28 | R1.1 |
| 30분 | 150 | 150 (상한 150) | 60 → 60 | R1.1 |
| 30분 | 151 | 150 | 60 → 60 | R1.2 (반올림 차이 없음) |
| 30분 | 300 | 150 | 90 → 60 | R1.2 |
| 3분 | 5,000 | 15 | 1,003 → 6 | R1.2 |
| 3분 30초 | 100 | 17 | 24 → 7 | R1.2 |
| 2시간 | 5,000 | 600 | 1,120 → 240 | R1.2 |
| 0초 (경로상 가능, 서버는 3분 미만 세션의 보상을 거절) | 3 | 0 | 1 → 0 | R1.2 |

## ② 바뀌는 것

| 구분 | 변경 | 관련 R |
|---|---|---|
| API | 없음. 응답 필드는 그대로이고 `reading.experience` 값만 작아질 수 있다 | |
| DB | 없음 | R1.4 |
| 비즈니스 규칙 | 쪽수 경험치에 쓰는 쪽수는 독서 시간 1분당 5쪽(12초당 1쪽, 내림)까지 | R1.2 |
| 비즈니스 규칙 | 이미 보상을 받은 세션은 그대로 (보상 내역을 다시 계산하지 않는 지금 구조 유지) | R2.1 |

## ③ 수정할 파일

| 파일 | 변경 내용 |
|---|---|
| `backend/src/main/java/com/chaekdami/reward/domain/ExperiencePolicy.java` | `MAX_PAGES_PER_MINUTE = 5`, `readingExperience`에서 인정 쪽수 계산 |
| `backend/src/test/java/com/chaekdami/reward/domain/ExperiencePolicyTest.java` | ① 예시 표, 0초 경우를 바꾼 기존 예시, 줄어든 경험치에 부스터 비율을 적용하는 예시 (R1.5) |

## ④ 고칠 docs 문서

- [x] `docs/domains/reward/rules.md` — 2장 쪽수 경험치 상한, 예시
- [x] `docs/domains/reward/api.md` — 독서 완료 보상의 `reading.experience` 설명에 상한 한 줄
- [ ] `docs/known-issues.md` — (main에서) ISSUE-SEC-3 비고에 스펙 021. SEC-3 해결은 스펙 019와 함께 판단

## ⑤ 남은 질문 (❓)

- 없음

### 순서와 알려진 한계

- 스펙 019와 파일이 겹치지 않아 어느 쪽을 먼저 병합해도 된다.
- PR 59(009)·015는 `RewardService`를 고치지만 `readingExperience`를 부르는 줄은 바꾸지 않는다. 부스터는 `readingExperience`의 결과에 비율을 곱하므로(R1.5) `RewardService`와 그 테스트는 고치지 않는다.
- 앱이 보내는 독서 시간을 믿는 문제(ISSUE-LIMIT-1)는 남는다. 다만 스펙 019의 겹침 금지로 독서 시간을 실제보다 길게 쌓기 어렵다.

---

## 변경 기록

| 날짜 | 바뀐 내용 | 이유 | 결정 |
|---|---|---|---|
| | | | |
