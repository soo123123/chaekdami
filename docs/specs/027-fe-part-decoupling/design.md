> 상태: in-progress · 작성: 2026-12-07 · 기준: main@1889b88 · 담당: FE1 (+FE2) · 승인: FE1, FE2
> 요구사항: [requirements.md](./requirements.md)

# 027 · FE1↔FE2 직접 의존 정리 — Design

## ① 흐름

```
features/fe1 ──▶ src/{api,components,constants,types,utils} ◀── features/fe2
```

두 파트가 함께 쓰는 것만 파트 폴더 밖으로 옮긴다.

- 서재 목록은 서버 호출·변환·Mock 목록까지 공용으로 옮긴다. 그래야 Mock을 켰을 때 홈도 지금처럼 같은 Mock 목록을 본다 (R2.3).
- FE1 내부에서 쓰던 이름(타입, 상수)은 FE1 파일이 다시 내보내 FE1의 다른 파일은 고치지 않는다.

## ② 바뀌는 것

| 구분 | 변경 | 관련 R |
|---|---|---|
| API | 없음 | R2.2 |
| DB | 없음 | |
| 비즈니스 규칙 | 없음 | R2.1 |

## ③ 수정할 파일

| 파일 | 변경 내용 |
|---|---|
| `frontend/src/api/reviewApi.ts` | `features/fe2/api/reviewApi.ts`를 옮김 |
| `frontend/src/components/WriteReviewButton.tsx` | FE2 `readingComplete/`에서 옮김, 상태 타입 포함 |
| `frontend/src/constants/completeColors.ts` | 버튼과 독서 완료 화면이 함께 쓰는 색 |
| `frontend/src/api/libraryApi.ts` | 서재 목록 조회와 서버 응답 변환, 개발용 Mock 목록 |
| `frontend/src/types/book.ts` | `RegisteredBook`과 그 안의 타입 |
| `frontend/src/utils/readingTimerStore.ts` | 화면 밖에서 읽는 타이머 상태 |
| `frontend/src/constants/reading.ts` | `MAX_READING_SECONDS`, `FE1_USE_DEV_MOCK` |
| `frontend/src/features/fe1/` | 옮긴 코드를 공용에서 가져오도록 수정 |
| `frontend/src/features/fe2/` | import 경로 수정, 옮긴 파일 삭제 |

## ④ 고칠 docs 문서

- [x] `docs/architecture.md` — 공용 코드 위치와 파트 간 import 금지 규칙, API 모듈 표
- [x] `docs/domains/review/overview.md` — `reviewApi` 위치
- [x] `docs/conventions/testing.md` — Mock 스위치 위치

## ⑤ 남은 질문 (❓)

- 없음

---

## 변경 기록

| 날짜 | 바뀐 내용 | 이유 | 결정 |
|---|---|---|---|
| 2026-12-07 | 스펙 번호 026 → 027 (내용 변경 없음) | TODO-12 스펙(`026-dday-goal-progress`)과 번호가 겹침 | FE1 |
