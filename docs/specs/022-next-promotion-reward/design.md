> 상태: done · 작성: 2026-11-30 · 기준: feature/009-booster-reading-time@260f8a2 · 담당: BE2 · 승인: BE2(2026-11-30), FE2(2026-12-04)
> 요구사항: [requirements.md](./requirements.md)

# 022 · 보상 조회에 다음 레벨 승급 보상 — Design

## ① 흐름

```
[레벨·홈·마이페이지] ── GET /api/rewards ─▶ RewardController ─▶ RewardService.getRewardStatus
  └ 지금과 같이 계정·연속 일수·부스터를 읽고
  └ nextPromotionReward = LevelPolicy.promotionReward(level + 1)      R1.1, R1.2
```

레벨업 때 지급하는 코드(`RewardLedger.addExperienceFor`)도 같은 `LevelPolicy.promotionReward`를 부르므로 두 값은 항상 같다 (R1.2). 레벨 상한이 없어 `level + 1`은 늘 계산된다.

| 지금 레벨 | `nextPromotionReward` |
|---|---|
| 1 → 2 | 100 |
| 4 → 5 | 500 |
| 9 → 10 | 1,000 |
| 13 → 14 | 150 |
| 24 → 25 | 500 |
| 26 → 27 | 200 |

## ② 바뀌는 것

| 구분 | 변경 | 관련 R |
|---|---|---|
| API 응답 | `GET /api/rewards`에 `nextPromotionReward`(정수, 재화) 추가. 기존 필드는 그대로 | R1.1, R1.3 |
| DB | 없음 | |
| 비즈니스 규칙 | 없음 (승급 보상 규칙 그대로) | |

예:

```json
{ "level": 4, "currency": 1250, "nextPromotionReward": 500, "...": "..." }
```

앱이 이 필드를 아직 읽지 않아도 문제없다 (필드 추가만).

## ③ 수정할 파일

| 파일 | 변경 내용 |
|---|---|
| `backend/src/main/java/com/chaekdami/reward/application/RewardStatusResult.java` | `nextPromotionReward` 추가 |
| `backend/src/main/java/com/chaekdami/reward/application/RewardService.java` | `getRewardStatus`에서 값 계산 |
| `backend/src/test/java/com/chaekdami/reward/application/RewardServiceTest.java` | 레벨별 값, 지급 값과 같은지 (R1.1, R1.2) |
| `frontend/src/features/fe2/api/rewardApi.ts` | (FE2) 응답 타입과 변환 |
| `frontend/src/features/fe2/screens/RewardScreen.tsx` | (FE2) "레벨이 오르면 재화 N개를 받아요" |

## ④ 고칠 docs 문서

- [x] `docs/domains/reward/api.md` — `GET /api/rewards` 응답 예시와 필드 표
- [x] `docs/known-issues.md` — (main에서) 서버와 앱이 병합된 뒤 TODO-49 해결 처리 (2026-12-04, PR 90 병합 뒤)

## ⑤ 남은 질문 (❓)

- ~~FE2: 필드 이름과 앱 수정 일정~~ → 2026-12-04 FE2: `nextPromotionReward` 그대로 사용, 레벨 화면 반영 (tasks 2.1)

### 순서와 알려진 한계

- 스펙 009 브랜치 위에서 구현한다 (`RewardStatusResult`, `RewardService`, `RewardServiceTest` 겹침). PR은 PR 59가 main에 병합된 뒤 병합한다.

---

## 변경 기록

| 날짜 | 바뀐 내용 | 이유 | 결정 |
|---|---|---|---|
| | | | |
