> 상태: in-progress · 작성: 2026-12-07 · 기준: main@1889b88 · 담당: FE1 (+FE2) · 승인: FE1, FE2

# 027 · FE1↔FE2 직접 의존 정리 — Requirements

## 1. 배경

- 프론트 코드는 담당 파트별로 `features/fe1`, `features/fe2`에 나뉘어 있다 ([architecture의 파트 나눔](../../architecture.md#파트-나눔)).
- 지금 두 파트가 상대 폴더를 직접 가져다 쓰는 곳이 있다 (`frontend/src/features/` 기준).

| 방향 | 쓰는 곳 | 가져오는 것 |
|---|---|---|
| FE1 → FE2 | `fe1/components/book/BookReportCard.tsx` | `WriteReviewButton` |
| FE1 → FE2 | `fe1/hooks/book/useBookReport.ts`, `useRoundReports.ts` | `reviewApi`의 `getReadingReview` |
| FE2 → FE1 | `fe2/screens/HomeScreen.tsx` | `readingApi`(서재 목록), `RegisteredBook` 타입 |
| FE2 → FE1 | `fe2/components/BoosterFloatingWidget.tsx` | `useReadingTimer`의 타이머 상태 읽기 |

- 사람 결정 (2026-12-07): 중복 함수 통합(PR 114)에 이어 파트 간에 의존하는 코드도 고친다. FE2 동의를 받았고, 설계 확인 없이 바로 구현한다.

## 2. 요구사항

### R1. 파트 간 직접 의존 없음

개발자로서, 한 파트의 코드를 고칠 때 다른 파트 화면이 깨지는지 쉽게 알기 위해, 두 파트가 서로의 폴더를 가져다 쓰지 않기를 원한다.

- **R1.1** `features/fe1`의 코드를 검색하면, `features/fe2`를 가져오는 곳이 없다.
- **R1.2** `features/fe2`의 코드를 검색하면, `features/fe1`을 가져오는 곳이 없다.
- **R1.3** 두 파트가 함께 쓰는 코드를 검색하면, `features/fe1`·`features/fe2`를 가져오는 곳이 없다 (라우트 폴더 `app/`은 제외).

### R2. 동작은 그대로

- **R2.1** 홈·책 상세·독서 완료 화면과 부스터 위젯을 열면, 정리 전과 같은 내용과 모양을 보여준다.
- **R2.2** 서버를 호출하면, 정리 전과 같은 주소와 값을 쓴다.
- **R2.3** 개발용 Mock(`FE1_USE_DEV_MOCK`)을 켜면, 정리 전처럼 Mock을 쓴다.
- **R2.4** 타입 검사·린트·API 경로 검사를 돌리면, 새 오류가 없다.

### R3. 문서

- **R3.1** 구현이 끝나면, `docs/architecture.md`에 공용 코드의 위치와 "파트끼리 직접 가져다 쓰지 않는다"는 규칙이 적혀 있다.

## 3. 범위 밖

- `features/` 전체를 기능별 폴더로 다시 나누는 작업
- 색상표, 화면 헤더, 로딩·실패 화면 통합
- 화면 경로(`/fe1/*`, `/fe2/*`) 변경
- 백엔드, API, DB 변경
- 위 표의 의존을 끊는 데 필요 없는 코드 정리

## 4. 남은 질문 (❓)

- 파트 간 import를 린트 규칙으로 막을 것인가? (이번 작업에는 넣지 않는다)
