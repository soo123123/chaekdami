> 상태: in-progress · 작성: 2026-12-07 · 기준: main@1889b88 · 담당: FE1 (+FE2)
> 요구사항: [requirements.md](./requirements.md) · 설계: [design.md](./design.md)

# 027 · FE1↔FE2 직접 의존 정리 — Tasks

## 1. 옮기기

- [x] 1.1 독후감 API와 작성 버튼을 공용으로 이동 — R1.1
      검증: `cd frontend && npx tsc --noEmit`
- [x] 1.2 타이머 상태를 공용으로 분리 — R1.2
      검증: `cd frontend && npx tsc --noEmit`
- [x] 1.3 서재 목록 조회를 공용으로 분리 — R1.2, R2.2, R2.3
      검증: `cd frontend && npx tsc --noEmit`

## 9. 마무리

- [x] 9.1 파트 간 import 검색, 타입·린트 검사 — R1, R2.4
- [x] 9.2 계약 검사 — 검증: `python3 scripts/harness/contract-check.py`
- [x] 9.3 **docs 반영**: design ④의 문서 전부 수정 — 검증: `python3 scripts/harness/docs-check.py`
- [ ] 9.4 앱 화면 확인 (홈, 책 상세, 독서 완료, 부스터 위젯) — R2.1
- [ ] 9.5 상태 줄을 done으로, `docs/specs/README.md` 목록 갱신
