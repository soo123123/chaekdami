> 상태: done · 작성: 2026-12-06 · 기준: main@227b6b2 · 담당: BE2 (+FE2)
> 요구사항: [requirements.md](./requirements.md) · 설계: [design.md](./design.md)

# 025 · 레벨 이름 — Tasks

**진행 규칙**
- 위에서부터 순서대로 한다. 끝난 작업은 체크한다.
- 설계와 다르게 해야 하면 멈추고 보고한다. (S10)

## 0. 시작 전

- [x] 0.1 design 승인(BE2) 뒤 known-issues 진행 중 표 등록 (main 4a33bd4)
- [x] 0.2 FE2에게 필드 이름(`levelName`·`nextLevelName`·`nextLevelNameAt`)과 앱 일정 확인
      FE2 답 (2026-12-06): 필드 이름 그대로 좋음. 앱 표시는 같은 브랜치에 바로 이어서 함

## 1. 서버 (BE2)

- [x] 1.1 `LevelPolicy`에 구간 이름 표와 `levelName`·`nextLevelName`·`nextLevelNameAt` — R1.2, R1.3, R2.1, R2.2, R3.1
      검증: `LevelPolicyTest` (경계 1·9·10·19·20·49·50·51, 마지막 구간 `null`)
- [x] 1.2 `RewardStatusResult` 필드 3개, `RewardService.getRewardStatus`에서 채우기 — R1.1, R2.1, R3.2
      검증: `RewardServiceTest`

## 2. 앱 (FE2)

- [x] 2.1 레벨 화면에 레벨 이름과 다음 이름 표시 (ISSUE-BUG-16) — R1.1, R2.1
      검증: `cd frontend && npx tsc --noEmit`
      진행 기록 (2026-12-06, FE2): `tsc` 통과, 고친 두 파일 lint 새 오류 없음. 웹 + 목 서버 확인 — Lv.12 "초보 책다듬이"와 "Lv.20이 되면 '중견 책다듬이'가 돼요.", Lv.50 "명인 책다듬이"와 "가장 높은 단계 '명인 책다듬이'예요.", 서버가 이름을 주지 않으면(병합 전 서버) 이름 줄 없이 지금과 같음

## 9. 마무리

- [x] 9.1 전체 테스트 — 검증: `cd backend && ./gradlew test` (2026-12-06 Java 21·H2로 직접 실행 607/607, 새 테스트 15개)
- [x] 9.2 계약 검사 — 검증: `python3 scripts/harness/contract-check.py` (2026-12-06 통과)
- [x] 9.3 **docs 반영**: design ④의 문서 전부 수정 (reward api·rules·overview. known-issues는 병합 뒤) — 검증: `python3 scripts/harness/docs-check.py`
- [x] 9.4 PR 만들기 (사람). PR 107 병합 (2026-12-06, c55ca57). 병합 뒤 상태 줄을 done으로, `docs/specs/README.md` 목록 갱신, known-issues 진행 중 표 행 삭제와 TODO-6 레벨 해금 완료 기록
