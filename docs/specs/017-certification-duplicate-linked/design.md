> 상태: done · 작성: 2026-11-26 · 기준: feature/017-certification-duplicate-linked@50d5920 · 담당: BE1 · 승인: BE1
> 요구사항: [requirements.md](./requirements.md)

# 017 · 사진 재사용 확인을 세션에 쓴 인증으로 한정 — Design

## ① 흐름

```
POST /api/reading-records/{recordId}/certifications ─▶ CertificationService.certify
  1. 회차 확인, 사진 형식 확인, AI 추출 (트랜잭션 밖)                        변경 없음
  2. verifyAndSave (트랜잭션)
     비교 대상 = 내 인증 중 status = PASSED 이고 reading_session_id 가 있는 것,  R1.1~R1.5
                 id 내림차순 최근 50건
     ─▶ CertificationVerifier.verify(..., 비교 대상의 normalizedText)         변경 없음
```

- 세션 연결(`Certification.linkSession`)은 `PASSED`일 때만 되므로 "연결됨"만으로도 `PASSED`가 보장된다. 그래도 요구사항(R1.2)을 조건으로 드러내려고 `status = PASSED`도 함께 건다.
- `ai_skipped` 인증도 `PASSED`라 연결되면 비교 대상이다. 다만 글자가 20자 미만이면 지금처럼 `CertificationVerifier`가 비교하지 않는다.

## ② 바뀌는 것

| 구분 | 변경 | 관련 R |
|---|---|---|
| API | 없음 (요청·응답·오류 그대로) | |
| DB | 없음 (기존 컬럼 `status`·`reading_session_id`로 조회) | |
| 비즈니스 규칙 | "같은 사진 재사용" 비교 대상을 "내 최근 인증 50건"에서 "세션에 연결된 내 `PASSED` 인증 최근 50건"으로 바꿈 | R1.1~R1.4 |

## ③ 수정할 파일

| 파일 | 변경 내용 |
|---|---|
| `backend/src/main/java/com/chaekdami/reading/infrastructure/CertificationRepository.java` | `findTop50ByUserIdOrderByIdDesc`를 `findTop50ByUserIdAndStatusAndReadingSessionIdIsNotNullOrderByIdDesc`로 교체 (다른 사용처 없음) |
| `backend/src/main/java/com/chaekdami/reading/application/CertificationService.java` | `verifyAndSave`가 새 조회를 `PASSED`로 부름 |
| `backend/src/test/java/com/chaekdami/reading/infrastructure/CertificationRepositoryTest.java` | 새 파일. H2로 조회 조건 확인: 연결 안 된 `PASSED`·`FAILED`·`UNVERIFIED`·남의 인증 제외, 최근 50건 |
| `backend/src/test/java/com/chaekdami/reading/application/CertificationServiceTest.java` | 새 파일. 연결 안 된 통과 사진을 다시 붙이면 통과, 연결된 사진이면 `FAILED` (리포지토리·AI mock) |

`CertificationVerifier`와 앱은 바꾸지 않는다.

## ④ 고칠 docs 문서

- [x] `docs/domains/reading/rules.md` — 5장 "실패: 같은 사진 재사용" 값을 "세션에 연결된 내 `PASSED` 인증 최근 50건"으로
- [ ] `docs/known-issues.md` — ISSUE-BUG-24는 병합 뒤 4장 "해결됨"으로 (main에서 `known-issues.py`로)
- [x] `docs/specs/README.md` — 017 상태

## ⑤ 남은 질문 (❓)

- 없음

---

## 변경 기록

| 날짜 | 바뀐 내용 | 이유 | 결정 |
|---|---|---|---|
| | | | |
