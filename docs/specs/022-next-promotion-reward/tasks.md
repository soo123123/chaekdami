> 상태: done · 작성: 2026-11-30 · 기준: feature/009-booster-reading-time@260f8a2 · 담당: BE2 (+FE2)
> 요구사항: [requirements.md](./requirements.md) · 설계: [design.md](./design.md)

# 022 · 보상 조회에 다음 레벨 승급 보상 — Tasks

**진행 규칙**
- 위에서부터 순서대로 한다. 끝난 작업은 체크한다.
- 설계와 다르게 해야 하면 멈추고 보고한다. (S10)

## 0. 시작 전

- [x] 0.1 design 승인(BE2) 뒤 known-issues 진행 중 표 등록 (main)
- [x] 0.2 FE2에게 필드 이름과 앱 일정 확인 (2026-12-04 FE2: `nextPromotionReward` 그대로 사용)

## 1. 서버 (BE2)

- [x] 1.1 `RewardStatusResult.nextPromotionReward`, `RewardService.getRewardStatus`에서 계산 — R1.1, R1.3
      검증: `RewardServiceTest`
- [x] 1.2 레벨별 값과 레벨업 지급 값이 같은지 테스트 — R1.2
      검증: `RewardServiceTest`

## 2. 앱 (FE2)

- [x] 2.1 레벨 화면에 서버 값으로 금액 표시 — R2.1 (2026-12-04 `feat/fe2-next-promotion-reward`, 값이 없으면 금액 없이 안내)
      검증: `cd frontend && npx tsc --noEmit`

## 9. 마무리

- [x] 9.1 PR 59가 main에 병합된 뒤 main을 받고 PR 병합 (2026-11-30 main 반영)
- [x] 9.2 전체 테스트 — 검증: `cd backend && ./gradlew test` (2026-11-30 009 위에서 Java 21·H2로 직접 실행 510/510. 다음 레벨 대신 지금 레벨로 계산하면 7개 실패)
- [x] 9.3 계약 검사 — 검증: `python3 scripts/harness/contract-check.py`
- [x] 9.4 **docs 반영**: design ④의 문서 전부 수정 (reward api. 해결 처리는 서버·앱 병합 뒤) — 검증: `python3 scripts/harness/docs-check.py`
- [x] 9.5 상태 줄을 done으로, `docs/specs/README.md` 목록 갱신 (2026-12-04, 앱 PR 90 병합 뒤)
