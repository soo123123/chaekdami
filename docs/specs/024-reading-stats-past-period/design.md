> 상태: done · 작성: 2026-12-04 · 기준: main@a62f6f4 · 담당: FE2 (+BE1) · 승인: FE2, BE1
> 요구사항: [requirements.md](./requirements.md)

# 024 · 독서 통계 지난 기간 보기 — Design

## ① 흐름

```
[ReadingStatsScreen]
  단위(day·week·month) + 기간 이동 offset (0 = 오늘이 속한 기간, 음수 = 지난 기간)
     │ offset 0  → GET /api/me/reading-stats             (date 없음, 지금과 같음)
     │ offset <0 → GET /api/me/reading-stats?date=YYYY-MM-DD (그 기간의 첫날)
     ▼
TodayReadingController.stats(userId, date?)
     ▼
ReadingStatsService.stats(userId, date?)
  기준일 = date 없으면 LocalDate.now(), 있으면 파싱
  형식 오류·미래 → IllegalArgumentException → ReadingExceptionHandler → 400 VALIDATION_ERROR
  week(기준일) · month(기준일) · day(기준일), 합계는 그대로 전체
```

- 앱은 지금 기간(offset 0)에서는 `date`를 보내지 않는다. 기기 날짜와 서버 날짜가 자정 근처에 달라도 미래 날짜 400이 나지 않게 하기 위해서다 (R1.5, R3.1).
- 지난 기간은 그 기간의 첫날(그날 / 그 주 월요일 / 그달 1일)을 보낸다. 서버는 그 날짜가 속한 주·달·하루를 계산하므로, 어느 날짜를 보내도 결과는 같다.
- 첫 진입은 지금처럼 `date` 없이 한 번 부른다. 합계·연속 독서 일수는 첫 응답 값을 계속 쓰고, 이동할 때는 차트용으로 다시 부른다.

## ② 바뀌는 것

| 구분 | 변경 | 관련 R |
|---|---|---|
| API | `GET /api/me/reading-stats`에 선택 쿼리 `date`(`YYYY-MM-DD`) 추가. 응답 모양은 같다. 형식 오류 400 "날짜 형식이 올바르지 않습니다.", 미래 400 "미래 날짜의 통계는 볼 수 없습니다." | R1.1~R1.5, R3.1 |
| DB | 없음 | |
| 비즈니스 규칙 | 주간·월간·하루 구간의 기준일이 "오늘" → "기준일(없으면 오늘)". 구간 나누는 규칙은 같다 | R1.2 |

## ③ 수정할 파일

| 파일 | 변경 내용 |
|---|---|
| `backend/src/main/java/com/chaekdami/reading/presentation/TodayReadingController.java` | `@RequestParam(required = false) String date`를 받아 서비스에 넘김 |
| `backend/src/main/java/com/chaekdami/reading/application/ReadingStatsService.java` | `stats(userId, date)` 오버로드: 날짜 파싱·검증, `today` 대신 기준일 사용. 기존 `stats(userId)`는 `date` 없음으로 위임 |
| `backend/src/test/java/com/chaekdami/reading/application/ReadingStatsServiceTest.java` | 새 파일: R1.1~R1.5 테스트 |
| `frontend/src/features/fe2/api/readingStatsApi.ts` | `getReadingStats(date?: string)` — 있으면 `params: { date }` |
| `frontend/src/features/fe2/screens/ReadingStatsScreen.tsx` | offset 상태, 이전·다음 버튼, 기간 제목·첫날 계산, 지난 기간 차트 로딩·실패 안내(다시 시도), 단위 바꾸면 offset 0 |

FE1 `readingApi.ts`와 FE2 홈은 고치지 않는다 (`date` 없이 부르면 그대로, R3.1).

## ④ 고칠 docs 문서

- [x] `docs/domains/reading/api.md` — `GET /api/me/reading-stats`에 `date` 쿼리, 400 두 가지, 필드 설명 "이번 주" → "기준일이 속한 주"
- [x] `docs/domains/reading/rules.md` — §4 주간·월간·하루 기준일, 미래 날짜 거절
- [x] `docs/known-issues.md` — ISSUE-BUG-17 해결 (병합 뒤)

## ⑤ 남은 질문 (❓)

- 없음

---

## 변경 기록

| 날짜 | 바뀐 내용 | 이유 | 결정 |
|---|---|---|---|
| | | | |
