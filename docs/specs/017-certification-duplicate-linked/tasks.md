> 상태: done · 작성: 2026-11-26 · 기준: feature/017-certification-duplicate-linked@50d5920 · 담당: BE1
> 요구사항: [requirements.md](./requirements.md) · 설계: [design.md](./design.md)

# 017 · 사진 재사용 확인을 세션에 쓴 인증으로 한정 — Tasks

**진행 규칙**
- 위에서부터 순서대로 한다. 끝난 작업은 체크한다.
- 작업 하나는 한 번에 끝나고 바로 검증할 수 있는 크기로 쪼갠다.
- 설계와 다르게 해야 하면 멈추고 보고한다. (S10)

## 1. 비교 대상 조회

- [x] 1.1 `CertificationRepository`의 재사용 검사 조회를 세션에 연결된 `PASSED` 인증 최근 50건으로 교체 — R1.1, R1.2, R1.4, R1.5
      검증: `CertificationRepositoryTest` (H2) — 연결 안 된 `PASSED`·`FAILED`·`UNVERIFIED`·남의 인증 제외, 최근 50건만
- [x] 1.2 `CertificationService.verifyAndSave`가 새 조회를 쓰게 수정 — R1.1~R1.3
      검증: `CertificationServiceTest` — 연결 안 된 통과 사진은 다시 붙여도 `PASSED`, 연결된 사진과 같으면 `FAILED`

## 9. 마무리

- [x] 9.1 전체 테스트 — 검증: `cd backend && ./gradlew test`
- [x] 9.2 계약 검사 — 검증: `python3 scripts/harness/contract-check.py`
- [x] 9.3 **docs 반영**: design ④의 문서 전부 수정 (`reading/rules.md` 5장) — 검증: `python3 scripts/harness/docs-check.py`
- [x] 9.4 상태 줄을 done으로, `docs/specs/README.md` 목록 갱신. ISSUE-BUG-24 해결 처리는 병합 뒤 main에서
