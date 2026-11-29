> 상태: approved (BE3, 2026-11-29) · 작성: 2026-11-29 · 기준: feature/018-single-device-login@354c673 · 담당: BE3 · 승인: BE3, FE2
> 요구사항: [requirements.md](./requirements.md)

# 018 · 단일 기기 로그인과 재발급 응답 끊김 허용 — Design

## ① 흐름

### 재발급 (R1)

```
[앱] ── POST /api/auth/refresh ──▶ UserController ─▶ UserService.refresh
          lockOwner(회원 행 잠금)  ── 같은 회원의 재발급·로그인·로그아웃은 한 줄로 처리 (R1.6)
          토큰 없음                 ─▶ 401                                      (R1.5, R2.6)
          폐기 안 됨                ─▶ 지금처럼 회전: 폐기 표시 + replacedById = 새 토큰 id
          폐기됨 ─┬ 허용 조건 충족  ─▶ 새로 내준 토큰 삭제 → 새 토큰 발급
                  │                    graceUsedAt 기록, replacedById = 이번 새 토큰 id   (R1.1, R1.2)
                  └ 아니면          ─▶ invalidateSessions + 401 (지금의 재사용 감지)    (R1.3, R1.4, R1.7)
```

허용 조건 (모두 만족):
1. `graceUsedAt`이 비어 있다 (교체된 토큰마다 한 번, R1.3)
2. `revokedAt` + 3분 > 지금 (R1.4)
3. `replacedById`가 가리키는 토큰이 아직 있고 폐기되지 않았다. 이미 재발급에 쓰였거나(폐기 표시) 로그아웃으로 지워졌으면 앱이 새 토큰을 받았다는 뜻이다 (R1.7)
4. 교체된 토큰 자체가 만료되지 않았다

### 로그인 (R2)

```
[새 기기] ── POST /api/auth/login ──▶ UserService.login
          비밀번호 비교(트랜잭션 밖) → issueLoginTokens(회원 잠금, 비밀번호·정지 재확인)
          role == USER ─▶ invalidateSessions(user)   token_version +1, Refresh Token 전부 삭제 (R2.1)
          role == ADMIN ─▶ 건너뜀                                                   (R2.4)
          ─▶ 새 버전으로 토큰 발급                                                   (R2.3)

[기존 기기] 다음 요청 ─▶ JwtAuthenticationFilter 버전 불일치 401 ─▶ 앱이 재발급
            ─▶ 토큰 없음 401 ─▶ 앱이 토큰을 지우고 로그인 화면 (PR 28, 지금 동작)  (R2.2)
```

- 로그인이 실패하는 길(비밀번호 틀림·잠금·정지)은 `invalidateSessions`까지 가지 않는다 (R2.5).
- `invalidateSessions`가 폐기된 토큰 기록까지 지우므로, 기존 기기의 교체된 토큰은 허용 시간 안이라도 "토큰 없음 401"이 된다 (R2.6).

## ② 바뀌는 것

| 구분 | 변경 | 관련 R |
|---|---|---|
| API | 없음. 주소·필드·응답 코드가 그대로다 | R2.2 |
| DB | `refresh_tokens`에 칸 두 개 추가 (둘 다 null 허용): `replaced_by_id` BIGINT (이 토큰을 교체할 때 내준 토큰 id, 외래 키 없음), `grace_used_at` TIMESTAMP (허용을 쓴 시각). `ddl-auto=update`로 추가되고 기존 행은 null이라 허용 대상이 아니다 (배포 전에 교체된 토큰은 지금처럼 처리) | R1.1~R1.7 |
| 비즈니스 규칙 | 재사용 감지에 3분 1회 허용 추가 / 일반 회원 로그인 때 기존 세션 무효화 | R1, R2 |

- `replaced_by_id`에 외래 키를 걸지 않는 이유: 새 토큰을 지울 때(R1.2·로그아웃) 옛 행이 가리키고 있어도 지워져야 하고, 조회는 id로만 한다.
- 허용 시간 3분은 `UserService` 상수(`Duration`)로 둔다. 설정값으로 빼지 않는다.

## ③ 수정할 파일

| 파일 | 변경 내용 |
|---|---|
| `backend/src/main/java/com/chaekdami/user/domain/RefreshToken.java` | `replacedById`·`graceUsedAt` 칸, `replaceWith(id, now)`·`canUseGrace(now, window)`·`useGrace(newId, now)` |
| `backend/src/main/java/com/chaekdami/user/application/UserService.java` | `refresh`에 허용 분기, 회전 때 `replacedById` 기록, `issueLoginTokens`에서 `USER`면 `invalidateSessions`, 새 토큰 엔티티를 돌려받도록 `newRefreshToken` 정리 |
| `backend/src/main/java/com/chaekdami/user/infrastructure/RefreshTokenRepository.java` | 필요하면 id로 지우는 쿼리 (기본 `deleteById`로 되면 그대로) |
| `backend/src/test/java/com/chaekdami/user/application/RefreshTokenReuseTest.java` | 기존 재사용 감지 테스트를 3분 밖·두 번째 재사용으로 맞춤 |
| `backend/src/test/java/com/chaekdami/user/application/RefreshTokenGraceTest.java` | 새 테스트: R1.1~R1.7 (허용 시간은 JDBC로 `revoked_at`을 옮겨 확인), 동시 재발급 |
| `backend/src/test/java/com/chaekdami/user/application/SingleDeviceLoginTest.java` | 새 테스트: R2.1~R2.6 (USER·ADMIN, 실패한 로그인, 교체된 토큰) |
| `backend/src/test/java/com/chaekdami/user/application/UserServiceLoginAttemptTest.java` | 여러 번 로그인하는 테스트가 기존 세션 유지를 가정하면 맞춤 |
| `backend/src/test/java/com/chaekdami/user/application/PasswordResetLimitTest.java` | 위와 같음 (가정이 없으면 그대로) |
| `backend/http/auth.http` | 재발급 허용·단일 기기 로그인 확인 예시 |

앱(`frontend/`)은 고치지 않는다.

## ④ 고칠 docs 문서

- [ ] `docs/domains/user/rules.md` — 2장 토큰 표: "재사용 감지"에 3분 1회 허용과 R1.7, "단일 기기 로그인" 행 추가 (관리자 제외), 동시 처리 문구
- [ ] `docs/domains/user/data.md` — `refresh_tokens`에 `replaced_by_id`·`grace_used_at`
- [ ] `docs/domains/user/api.md` — 로그인 설명에 "일반 회원은 다른 기기 세션이 끊김", 재발급 설명에 허용 한 줄
- [ ] `docs/domains/user/overview.md` — 기능 요약에 단일 기기 로그인 (해당 줄이 있으면)
- [ ] `docs/known-issues.md` — TODO-47·51은 병합 뒤 해결 처리. ISSUE-LIMIT-8·9 비고에 TODO-47 반영 사실 (main에서)

## ⑤ 남은 질문 (❓)

- 없음

---

## 변경 기록

| 날짜 | 바뀐 내용 | 이유 | 결정 |
|---|---|---|---|
| | | | |
