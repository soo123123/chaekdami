> 상태: in-progress · 작성: 2026-11-29 · 기준: main@fd5f9f3 · 담당: BE2
> 요구사항: [requirements.md](./requirements.md) · 설계: [design.md](./design.md)

# 021 · 쪽수 경험치 상한 — Tasks

**진행 규칙**
- 위에서부터 순서대로 한다. 끝난 작업은 체크한다.
- 설계와 다르게 해야 하면 멈추고 보고한다. (S10)

## 0. 시작 전

- [x] 0.1 design 승인 뒤 known-issues 진행 중 표 등록 (main)
      검증: `python3 scripts/harness/known-issues.py overlap --design docs/specs/021-page-experience-cap/design.md`

## 1. 경험치 계산

- [x] 1.1 고치기 전에 쪽수를 부풀린 세션이 큰 경험치를 받는 것을 테스트로 확인 — R1.2
      검증: 새 `ExperiencePolicyTest` 예시가 고치기 전 코드에서 실패
- [x] 1.2 `ExperiencePolicy.MAX_PAGES_PER_MINUTE`, 인정 쪽수 계산 — R1.1~R1.3
      검증: `ExperiencePolicyTest` (design ① 예시 표)
- [x] 1.3 줄어든 경험치에 부스터 비율 적용 예시 — R1.5
      검증: `ExperiencePolicyTest`

## 9. 마무리

- [x] 9.1 전체 테스트 — 검증: `cd backend && ./gradlew test` (2026-11-29 Java 21·H2로 직접 실행 478/478, 앱 실행 테스트 포함. 고치기 전에는 새 예시 6개 실패)
- [x] 9.2 계약 검사 — 검증: `python3 scripts/harness/contract-check.py`
- [x] 9.3 **docs 반영**: design ④의 문서 전부 수정 (reward rules·api. known-issues SEC-3 비고는 main에 반영, 해결은 019와 함께) — 검증: `python3 scripts/harness/docs-check.py`
- [ ] 9.4 상태 줄을 done으로, `docs/specs/README.md` 목록 갱신
