> 상태: approved · 작성: 2026-12-06 · 기준: main@227b6b2 · 담당: BE2 (+FE2) · 승인: BE2(2026-12-06), FE2(필드 이름 확인 대기)
> 요구사항: [requirements.md](./requirements.md)

# 025 · 레벨 이름 — Design

## ① 흐름

```
[레벨·홈·마이페이지] ── GET /api/rewards ─▶ RewardController ─▶ RewardService.getRewardStatus
  └ 지금과 같이 정산·계정·연속 일수·부스터를 읽고
  └ levelName        = LevelPolicy.levelName(level)                 R1.1, R1.2, R1.3
  └ nextLevelName    = LevelPolicy.nextLevelName(level)   (없으면 null)   R2.1, R2.2
  └ nextLevelNameAt  = LevelPolicy.nextLevelNameAt(level) (없으면 null)   R2.1, R2.2
```

구간과 이름은 `LevelPolicy` 안의 표 하나에만 둔다 (R3.1). 표는 "이 레벨부터 이 이름"으로 적는다.

| 시작 레벨 | 이름 |
|---|---|
| 1 | 견습 책다듬이 |
| 10 | 초보 책다듬이 |
| 20 | 중견 책다듬이 |
| 30 | 숙련 책다듬이 |
| 40 | 고수 책다듬이 |
| 50 | 명인 책다듬이 |

- 지금 이름: 시작 레벨이 내 레벨 이하인 행 가운데 가장 큰 행
- 다음 이름·시작 레벨: 내 레벨보다 시작 레벨이 큰 첫 행. 없으면(Lv.50 이상) 둘 다 `null`
- 나중에 구간을 늘리면(예: 60 "전설의 책다듬이") 이 표에 한 줄만 더하면 된다

| 지금 레벨 | `levelName` | `nextLevelName` | `nextLevelNameAt` |
|---|---|---|---|
| 1 | 견습 책다듬이 | 초보 책다듬이 | 10 |
| 9 | 견습 책다듬이 | 초보 책다듬이 | 10 |
| 10 | 초보 책다듬이 | 중견 책다듬이 | 20 |
| 29 | 중견 책다듬이 | 숙련 책다듬이 | 30 |
| 49 | 고수 책다듬이 | 명인 책다듬이 | 50 |
| 50 | 명인 책다듬이 | `null` | `null` |
| 73 | 명인 책다듬이 | `null` | `null` |

## ② 바뀌는 것

| 구분 | 변경 | 관련 R |
|---|---|---|
| API 응답 | `GET /api/rewards`에 `levelName`(문자열), `nextLevelName`(문자열 또는 `null`), `nextLevelNameAt`(정수 또는 `null`) 추가. 기존 필드는 그대로 | R1.1, R2.1, R2.2, R3.2 |
| DB | 없음 (이름은 레벨에서 계산) | |
| 비즈니스 규칙 | 레벨 구간 이름 추가 (경험치·승급 보상 규칙은 그대로) | R1.2, R1.3 |

예:

```json
{ "level": 12, "levelName": "초보 책다듬이", "nextLevelName": "중견 책다듬이", "nextLevelNameAt": 20, "...": "..." }
{ "level": 50, "levelName": "명인 책다듬이", "nextLevelName": null, "nextLevelNameAt": null, "...": "..." }
```

`null`도 응답에 그대로 나온다 (보상 응답에는 null을 빼는 설정이 없다). 앱이 이 필드를 아직 읽지 않아도 문제없다 (필드 추가만).

## ③ 수정할 파일

| 파일 | 변경 내용 |
|---|---|
| `backend/src/main/java/com/chaekdami/reward/domain/LevelPolicy.java` | 구간 이름 표와 `levelName`·`nextLevelName`·`nextLevelNameAt` |
| `backend/src/main/java/com/chaekdami/reward/application/RewardStatusResult.java` | 필드 3개 추가 |
| `backend/src/main/java/com/chaekdami/reward/application/RewardService.java` | `getRewardStatus`에서 값 채우기 |
| `backend/src/test/java/com/chaekdami/reward/domain/LevelPolicyTest.java` | 구간 경계(1·9·10·19·20·49·50·51)와 마지막 구간 `null` (R1.2, R1.3, R2.1, R2.2) |
| `backend/src/test/java/com/chaekdami/reward/application/RewardServiceTest.java` | 조회 결과에 이름이 들어가는지 (R1.1, R3.2) |
| `frontend/src/features/fe2/api/rewardApi.ts` | (FE2) 응답 타입과 변환 |
| `frontend/src/features/fe2/screens/RewardScreen.tsx` | (FE2) 레벨 이름과 "Lv.N에 ○○가 돼요" 표시 (ISSUE-BUG-16) |

## ④ 고칠 docs 문서

- [x] `docs/domains/reward/api.md` — `GET /api/rewards` 응답 예시와 필드 표
- [x] `docs/domains/reward/rules.md` — 레벨 표의 "레벨 해금" 줄을 레벨 이름 표로
- [x] `docs/domains/reward/overview.md` — 현재 상태의 TODO-6 레벨 해금 줄
- [ ] `docs/known-issues.md` — (main에서) TODO-6 레벨 해금 부분 완료 기록. BUG-16은 FE2 화면이 병합된 뒤 해결

## ⑤ 남은 질문 (❓)

- ❓ FE2: 필드 이름(`levelName`·`nextLevelName`·`nextLevelNameAt`)이 괜찮은지, 앱 반영 일정

### 순서와 알려진 한계

- 서버 PR이 먼저 병합되어도 앱은 그대로 동작한다. 앱 표시는 FE2가 이어서 한다.
- 이름은 화면 문구라 서버에 한국어로 고정한다. 다국어는 하지 않는다.

---

## 변경 기록

| 날짜 | 바뀐 내용 | 이유 | 결정 |
|---|---|---|---|
| | | | |
