> 상태: done (2026-12-05) · 작성: 2026-12-04 · 기준: docs/023-reward-settlement-design@2acf384 · 담당: BE2 (+FE2)
> 요구사항: [requirements.md](./requirements.md) · 설계: [design.md](./design.md)

# 023 · 독서 보상 서버 정산 — Tasks

**진행 규칙**
- 위에서부터 순서대로 한다. 끝난 작업은 체크한다.
- 설계와 다르게 해야 하면 멈추고 보고한다. (S10)
- 앱(`frontend/`)은 바꾸지 않는다 (design ②).

## 0. 시작 전

- [x] 0.1 requirements·design 승인 (FE2·BE2, 2026-12-04)
- [x] 0.2 known-issues 진행 중 표 등록 (FE2, 2026-12-04, main `fa42dee`). 구현도 이 브랜치에서 하므로 브랜치 칸은 그대로

## 1. 정산 대상 조회

- [x] 1.1 `ReadingSessionRewardRepository`에 받지 않은 세션 id 조회 추가: 보상 기록 없음, 3분 이상, 끝난 시각 `[지금−7일, 지금−10분]`, 끝난 순서, 최대 개수 — R1.3, R1.4, R1.6, R1.7, R3.1
      검증: `ReadingRewardSettlementDbTest` (H2)

## 2. 정산 서비스

- [x] 2.1 `ReadingRewardSettlementService.settle(userId)`: 트랜잭션 없이 대상 조회 → 세션마다 `ReadingSessionRewardService.grant`, 실패하면 경고 로그 후 멈춤. 7일·10분·10개 상수 — R1.1, R1.2, R4.1
      검증: `ReadingRewardSettlementServiceTest`

## 3. 조회 API에 연결

- [x] 3.1 `RewardController` `GET /api/rewards`: 정산 뒤 `getRewardStatus` — R1.1, R1.5, R2.1
      검증: `ReadingRewardSettlementDbTest` (컨트롤러로 조회, 방어권을 쓰지 않고 환불도 없음. 정산을 조회 뒤로 옮기면 실패하는 것 확인)
- [x] 3.2 dday port `ReadingRewardSettler`와 구현 `DdayReadingRewardSettler`, `DdayController` `GET /api/dday`: 정산 뒤 `DdayService.get` — R2.2
      검증: `ReadingRewardSettlementDbTest` (D-day 조회)

## 4. 테스트

- [x] 4.1 design "테스트" 표의 항목 전부 — R1~R4
      검증: `ReadingRewardSettlementServiceTest` 5개(대상 조건·순서·실패 처리), `ReadingRewardSettlementDbTest` 8개(H2 실제 지급·제외 조건·12개 나눠 정산·재방문·동시 요청·두 조회의 방어권 순서)

## 9. 마무리

- [x] 9.1 전체 테스트 — 검증: `cd backend && ./gradlew test` (2026-12-04 Java 21·H2로 직접 실행 578/578)
- [x] 9.2 계약 검사 — 검증: `python3 scripts/harness/contract-check.py`
- [x] 9.3 **docs 반영**: design ④의 문서 전부 수정 (해결 처리는 병합 뒤 main에서). `architecture.md` 4.1 독서 → 보상 흐름에도 한 줄 추가 — 검증: `python3 scripts/harness/docs-check.py`
- [x] 9.4 PR 만들기 (사람). 병합 뒤 상태 줄을 done으로, `docs/specs/README.md` 목록 갱신, ISSUE-LIMIT-4 해결 처리, 진행 중 표 행 삭제 — PR 94 병합 (2026-12-05), known-issues b4f9f8e. 실기기 정산 확인 (2026-12-06): 보상 요청을 실패시킨 세션이 10분 뒤 레벨 화면 조회 때 일일·주간 퀘스트·승급 보상까지 정산됨
