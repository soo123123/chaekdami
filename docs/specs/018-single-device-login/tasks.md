> 상태: in-progress (구현·docs 완료, PR 전) · 작성: 2026-11-29 · 기준: feature/018-single-device-login@354c673 · 담당: BE3
> 요구사항: [requirements.md](./requirements.md) · 설계: [design.md](./design.md)

# 018 · 단일 기기 로그인과 재발급 응답 끊김 허용 — Tasks

**진행 규칙**
- 위에서부터 순서대로 한다. 끝난 작업은 체크한다.
- 작업 하나는 한 번에 끝나고 바로 검증할 수 있는 크기로 쪼갠다.
- 설계와 다르게 해야 하면 멈추고 보고한다. (S10)

## 1. 재발급 허용 (TODO-51)

- [x] 1.1 `RefreshToken`에 `replacedById`·`graceUsedAt`과 허용 판단 메서드 — R1.1, R1.3, R1.4
      검증: `cd backend && ./gradlew compileJava`
- [x] 1.2 `UserService.refresh`: 회전 때 `replacedById` 기록, 허용 조건이면 먼저 내준 토큰 삭제 후 새로 발급 — R1.1, R1.2, R1.5, R1.7
      검증: 1.3 테스트
- [x] 1.3 `RefreshTokenGraceTest` (3분 안 첫 재사용, 두 번째 재사용, 3분 밖, 먼저 내준 토큰이 쓰였거나 지워짐, 로그아웃된 토큰, 동시 재발급) — R1.1~R1.7
      검증: `cd backend && ./gradlew test --tests "*RefreshToken*"`

## 2. 단일 기기 로그인 (TODO-47)

- [x] 2.1 `issueLoginTokens`에서 `USER`면 `invalidateSessions` — R2.1, R2.3, R2.4, R2.5
      검증: 2.2 테스트
- [x] 2.2 `SingleDeviceLoginTest` (USER 기존 Access·Refresh 401, 새 토큰 정상, ADMIN 유지, 실패한 로그인 유지, 교체된 토큰 3분 안 401) — R2.1~R2.6
      검증: `cd backend && ./gradlew test --tests "*SingleDeviceLogin*"`
- [x] 2.3 여러 번 로그인하는 기존 테스트 맞춤 — R2.1
      검증: `cd backend && ./gradlew test --tests "com.chaekdami.user.*"`
- [x] 2.4 `backend/http/auth.http` 확인 예시 — R1.1, R2.1
      검증: 눈으로 확인

## 9. 마무리

- [x] 9.1 전체 테스트 — 검증: `cd backend && ./gradlew test`
- [x] 9.2 계약 검사 — 검증: `python3 scripts/harness/contract-check.py`
- [x] 9.3 **docs 반영**: design ④의 문서 전부 수정 — 검증: `python3 scripts/harness/docs-check.py`
- [ ] 9.4 상태 줄을 done으로, `docs/specs/README.md` 목록 갱신
