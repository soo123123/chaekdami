> 상태: draft · 작성: 2026-11-29 · 기준: main@6ae1319 · 담당: BE1
> 요구사항: [requirements.md](./requirements.md) · 설계: [design.md](./design.md)

# 019 · 독서 기록 부정 획득 막기 (ISSUE-SEC-3) — Tasks

**진행 규칙**
- 위에서부터 순서대로 한다. 끝난 작업은 체크한다.
- 작업 하나는 한 번에 끝나고 바로 검증할 수 있는 크기로 쪼갠다.
- 설계와 다르게 해야 하면 멈추고 보고한다. (S10)

## 0. 시작 전

- [ ] 0.1 design 승인 (BE1, BE2) 뒤 known-issues 진행 중 표 등록 (main) — 검증: `python3 scripts/harness/known-issues.py overlap --design docs/specs/019-reading-abuse-limits/design.md`

## 1. 책 쪽수 상한

- [ ] 1.1 `Book.MAX_TOTAL_PAGES`, `BookService.createBook` 5000쪽 검사 + 테스트 (5000 통과, 5001 400) — R1.1, R1.2
      검증: `cd backend && ./gradlew test --tests '*BookServiceTest'`

## 2. 세션 겹침 금지

- [ ] 2.1 `ReadingSessionRepository.existsByUserIdAndEndedAtAfter` — R2.2, R2.5
      검증: 2.2 테스트
- [ ] 2.2 `ReadingSessionService.create`에서 회차 갱신 전에 겹침 검사 → 409 + 테스트 (겹침, 맞닿음, 다른 책, 다른 사용자, 409 때 회차·인증·문장 그대로) — R2.1~R2.3, R2.5
      검증: `cd backend && ./gradlew test --tests '*ReadingSessionServiceTest'`

## 3. 하루 상한

- [ ] 3.1 `ReadingSession.MAX_DAILY_SECONDS`, 그날 합계 조회, 12시간 초과 409 + 테스트 (정확히 12시간 통과, 1초 초과 409, 전날 기록은 안 셈) — R3.1~R3.3
      검증: `cd backend && ./gradlew test --tests '*ReadingSessionServiceTest'`

## 4. 동시 요청

- [ ] 4.1 `ReadingUserLock` port + `UserRowReadingUserLock`, `create` 맨 앞에서 잠금 — R2.4, R3.4
      검증: 4.2 테스트
- [ ] 4.2 `ReadingSessionConcurrencyTest`: 같은 사용자의 겹치는 저장 5개를 동시에 → 1개만 저장 — R2.4, R3.4
      검증: `cd backend && ./gradlew test --tests '*ReadingSessionConcurrencyTest'`

## 9. 마무리

- [ ] 9.1 전체 테스트 — 검증: `cd backend && ./gradlew test`
- [ ] 9.2 계약 검사 — 검증: `python3 scripts/harness/contract-check.py`
- [ ] 9.3 **docs 반영**: design ④의 문서 전부 수정 — 검증: `python3 scripts/harness/docs-check.py`
- [ ] 9.4 상태 줄을 done으로, `docs/specs/README.md` 목록 갱신
