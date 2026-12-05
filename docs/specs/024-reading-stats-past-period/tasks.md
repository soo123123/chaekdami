> 상태: done · 작성: 2026-12-04 · 기준: main@a62f6f4 · 담당: FE2 (+BE1)
> 요구사항: [requirements.md](./requirements.md) · 설계: [design.md](./design.md)

# 024 · 독서 통계 지난 기간 보기 — Tasks

**진행 규칙**
- 위에서부터 순서대로 한다. 끝난 작업은 체크한다.
- 작업 하나는 한 번에 끝나고 바로 검증할 수 있는 크기로 쪼갠다.
- 설계와 다르게 해야 하면 멈추고 보고한다. (S10)

## 1. 서버 (BE1 리뷰)

- [x] 1.1 `ReadingStatsService.stats(userId, date)` — 날짜 없으면 오늘, 있으면 파싱해 주·월·하루 기준일로 사용. 합계는 그대로 — R1.1, R1.2, R1.3
      검증: `ReadingStatsServiceTest` (날짜 없음 = 오늘 기준, 지난주·지난달·지난 날 값, 합계 전체)
- [x] 1.2 형식 오류·미래 날짜는 `IllegalArgumentException` (400 `VALIDATION_ERROR`) — R1.4, R1.5
      검증: `ReadingStatsServiceTest` (형식 오류, 내일 날짜)
- [x] 1.3 `TodayReadingController`에 선택 쿼리 `date` — R1.1, R3.1
      검증: `cd backend && ./gradlew test`

## 2. 앱

- [x] 2.1 `getReadingStats(date?)` — 있을 때만 `params: { date }` — R1.2, R3.1
      검증: `cd frontend && npx tsc --noEmit`
- [x] 2.2 `ReadingStatsScreen` offset 상태, 기간 제목·첫날 계산, 이전·다음 버튼(오늘 기간이면 다음 비활성), 단위 바꾸면 offset 0 — R2.1~R2.4, R2.6
      검증: 웹 + 목 서버 — 이전 3번·다음 1번 이동 때 요청 `date`와 제목, 오늘 기간에서 다음 비활성, 단위 변경 시 오늘 기간
- [x] 2.3 지난 기간 불러오기 실패 시 차트 자리에 안내와 다시 시도, 화면 전체는 유지 — R2.5
      검증: 웹 + 목 서버 실패 모드
- [x] 2.4 린트 — 검증: `cd frontend && npm run lint` (새 오류 없음)

## 9. 마무리

- [x] 9.1 전체 테스트 — 검증: `cd backend && ./gradlew test`
- [x] 9.2 계약 검사 — 검증: `python3 scripts/harness/contract-check.py`
- [x] 9.3 **docs 반영**: design ④의 문서 전부 수정 (`reading/api.md`, `reading/rules.md`) — 검증: `python3 scripts/harness/docs-check.py`
- [x] 9.4 상태 줄을 done으로, `docs/specs/README.md` 목록 갱신
- [ ] 9.5 병합 뒤 known-issues ISSUE-BUG-17 해결, 진행 중 작업 행 삭제
