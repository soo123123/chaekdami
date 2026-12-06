> 기준: main@373ef03 + 스펙 023 · 최종 확인: 2026-12-04 · 담당: BE2

# dday API

공통 규칙: [conventions/api.md](../../conventions/api.md). 로그인 필요. 사용자는 토큰으로 정한다 (`CurrentUser`).

## 목록

| 메서드 | 경로 | 설명 | 성공 | 상태 |
|---|---|---|---|---|
| GET | `/api/dday` | 목표와 달력, 연속 일수 | 200 | ✅ |
| PUT | `/api/dday` | 목표 저장 (전체 교체) | 200 | ✅ |

---

## GET /api/dday

조회지만 데이터가 바뀔 수 있다. 응답 전에 **받지 못한 독서 보상 정산**(그 세션 날짜가 "읽음"으로 기록됨, [reward rules §1](../reward/rules.md#받지-못한-보상-정산), 스펙 023)을 먼저 하고, 이어서 **놓친 날 방어권 자동 정산**을 한다. 정산이 실패해도 조회는 정상 응답한다.

코드: `DdayController.get` → port `ReadingRewardSettler` → `DdayService.get`

```json
{
  "goals": [
    { "id": 3, "title": "11월 5권 읽기", "targetDate": "2026-11-30", "targetBooks": 5, "completedBooks": 2 }
  ],
  "records": {
    "2026-11-18": "read",
    "2026-11-19": "protected",
    "2026-11-20": "read"
  },
  "currentStreak": 2,
  "longestStreak": 9
}
```

| 필드 | 설명 |
|---|---|
| `goals` | 목표 날짜, id 순 |
| `records` | 날짜 → `read` · `protected`. 기록 없는 날은 키가 없다 |
| `currentStreak` | 오늘(오늘 기록이 없으면 어제)까지 이어진 연속 일수 |
| `longestStreak` | 지금까지 가장 긴 연속 일수 |

## PUT /api/dday

**목표만** 저장한다. 보낸 목록이 전체가 된다: `id`가 있으면 수정, 없으면 추가, 목록에 없는 기존 목표는 삭제.

서버는 그사이 목록이 바뀌었는지 확인하지 않는다. 그래서 앱(`DdayScreen`)은 저장이 실패하거나 응답이 끊기면 GET으로 목록을 다시 불러와 화면을 맞추고, 다시 불러온 목록이 저장하려던 목록과 같으면 저장된 것으로 처리한다. 다르면 실패를 안내하고 입력 창을 열어 둔다 (BE2·FE2 결정, 2026-11-30).

`records`를 보내도 **무시한다** (달력은 서버만 기록). 응답은 GET과 같다.

```json
{
  "goals": [
    { "id": 3, "title": "11월 5권 읽기", "targetDate": "2026-11-30", "targetBooks": 5, "completedBooks": 3 },
    { "title": "12월 3권", "targetDate": "2026-12-31", "targetBooks": 3, "completedBooks": 0 }
  ]
}
```

---

## 에러 코드

dday는 도메인 에러 코드가 없다. 검증 실패는 400 `VALIDATION_ERROR` (`message`로 구분).

| message | 언제 |
|---|---|
| 목표는 30개까지 저장할 수 있습니다. | 목표 30개 초과 |
| 목표 제목은 1자 이상 100자 이하여야 합니다. | 제목 |
| 목표 날짜를 입력해야 합니다. | `targetDate` 없음 |
| 목표 권수와 완료 권수를 확인해 주세요. | 권수 범위 |
| 같은 목표를 두 번 보냈습니다. | 같은 `id` 중복 |
