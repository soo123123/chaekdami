> 상태: done · 작성: 2026-11-25 · 기준: main@9e4a7c5 · 담당: BE2 (+FE2)
> 요구사항: [requirements.md](./requirements.md) · 설계: [design.md](./design.md)

# 015 · 부스터 사용 중복 방지 — Tasks

**진행 규칙**
- 위에서부터 순서대로 한다. 끝난 작업은 체크한다.
- 설계와 다르게 해야 하면 멈추고 보고한다. (S10)
- 3(앱)은 1·2(서버)와 순서에 관계없이 할 수 있다.

## 1. 시작 전

- [x] 1.1 설계 승인 (BE2, FE2)
      검증: design 상태 줄
- [x] 1.2 009 브랜치를 받아 그 위에서 구현 (design 변경 기록 2026-11-29). 009는 아직 main 병합 전
      검증: `git merge-base --is-ancestor origin/feature/009-booster-reading-time HEAD`
- [x] 1.3 PR 59가 main에 병합된 뒤 main을 받고 015 PR 병합 (2026-11-30 main 반영, PR 병합은 아래 9 뒤)
      검증: `git merge-base --is-ancestor origin/feature/009-booster-reading-time origin/main`

## 2. 서버 (BE2)

- [x] 2.1 고치기 전에 응답이 끊긴 뒤 재시도하는 상황을 H2로 재현 — R1.2
      검증: `BoosterUseConcurrencyTest`가 고치기 전 코드에서 실패
- [x] 2.2 `REWARD_008` 추가, `BoosterService.use(userId, ownedBoosters)`의 음수 검사와 개수 비교 — R1.1~R1.8
      검증: `BoosterServiceTest`
- [x] 2.3 `BoosterUseRequest`와 컨트롤러의 선택 본문 — R1.6~R1.8
      검증: `BoosterControllerTest` (본문 없음, `null`, 값 있음, 음수, JSON 정수 아님)
- [x] 2.4 동시 요청과 재시도 테스트 — R1.2~R1.4
      검증: `BoosterUseConcurrencyTest`, 개수 비교를 빼면 실패하는지 확인

## 3. 앱 (FE2)

PR 55 (`fix/fe2-booster-retry`)로 main에 병합됨 (2026-11-28). 실제 서버의 409 확인은 2가 병합된 뒤에 한다.

- [x] 3.1 부스터 사용 요청에 보유 개수 전송 — R2.1
      검증: `cd frontend && npx tsc --noEmit`
- [x] 3.2 실패 뒤 다시 조회한 개수로 안내, 위젯 갱신, 자동 재시도 없음 — R2.2~R2.4
      검증: 개발 환경에서 409와 응답 끊김 확인

## 9. 마무리

- [x] 9.1 전체 테스트 — 검증: `cd backend && ./gradlew test` (2026-11-29 009 위에서 Java 21·H2로 직접 실행 476/476, 앱 실행 테스트 포함)
- [x] 9.2 계약 검사 — 검증: `python3 scripts/harness/contract-check.py`
- [x] 9.3 실제 PostgreSQL에서 동시 요청 확인 — R1.3. 앱 연타 확인(2026-12-06): 사용 확인 팝업과 앱 잠금으로 요청이 한 번만 가서 보유 1개만 줄어듦. 서버 동시 요청(2026-12-06, 공유 DB에 연결한 로컬 서버에 같은 요청 2개를 동시에 보냄): 200 하나 + 409 `REWARD_008` 하나, 보유 1 → 0
- [x] 9.4 FE2에게 필드 이름과 에러 코드 확인
      검증: FE2 답변
- [x] 9.5 **docs 반영** (reward api·rules. known-issues 해결 처리는 병합 뒤): design ④의 문서 전부 수정 — 검증: `python3 scripts/harness/docs-check.py`
- [x] 9.6 상태 줄을 done으로, `docs/specs/README.md` 목록 갱신
