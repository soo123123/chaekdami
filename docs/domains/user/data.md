> 기준: feature/be3-request-limits (스펙 011) · 최종 확인: 2026-11-25 · 담당: BE3

# user 데이터

테이블은 JPA 엔티티로 생성된다 (`ddl-auto=update`).

## 관계

```mermaid
erDiagram
  users ||--o{ refresh_tokens : "기기별 토큰"
  users ||--o{ password_reset_tokens : "재설정 요청"
```

`auth_attempts`는 `users`와 연결하지 않는다. 없는 이메일의 로그인 실패도 기록해야 하기 때문에 이메일+IP 문자열을 키로 쓴다.

## users

엔티티: `User` (`@DynamicUpdate`: 동시에 다른 컬럼을 고친 값을 덮어쓰지 않도록 바뀐 컬럼만 UPDATE)

| 컬럼 | 설명 |
|---|---|
| id | PK. 다른 도메인의 `user_id` |
| email | 로그인 이메일. 공백 제거·소문자로 저장, UNIQUE |
| password_hash | BCrypt |
| nickname | 표시 닉네임 |
| nickname_lower | 대소문자 무시 중복 검사용, UNIQUE |
| role | `USER` · `ADMIN` (가입 시 `USER`) |
| created_at | 가입 시각 |
| token_version | Access Token 즉시 무효화용 버전 |
| status | `ACTIVE` · `SUSPENDED`. NULL은 ACTIVE로 봄 (기존 행에 추가할 수 있게 NULL 허용) |
| suspended_until | 정지 끝 시각. NULL이면 무기한 (정지 중일 때) |
| suspension_reason | 정지 사유 (최대 200자, 관리자만 봄) |
| suspended_at | 정지한 시각 |
| suspended_by | 정지한 관리자 회원 번호 |

## refresh_tokens

엔티티: `RefreshToken`

| 컬럼 | 설명 |
|---|---|
| id | PK |
| user_id | FK → users |
| token_hash | SHA-256 해시 (원문 저장 안 함), UNIQUE |
| expires_at | 발급 + 90일 |
| created_at | |
| revoked_at | 재발급으로 교체된 시각. 로그아웃·일괄 무효화된 토큰은 행을 삭제 (이 변경 전에 폐기된 토큰은 이유와 관계없이 값이 남아 있음) |
| replaced_by_id | 이 토큰을 교체할 때 내준 토큰의 id. 외래 키 없음 (그 토큰이 먼저 지워질 수 있음). 응답 끊김 허용 판단용 (스펙 018) |
| grace_used_at | 응답 끊김 허용을 쓴 시각. 값이 있으면 다시 와도 허용하지 않음 (스펙 018) |

## password_reset_tokens

엔티티: `PasswordResetToken`

| 컬럼 | 설명 |
|---|---|
| id | PK |
| user_id | FK → users |
| token_hash | SHA-256 해시, UNIQUE |
| expires_at | 발급 + 15분 |
| created_at | |
| used_at | 사용 시각 (1회만) |

## auth_attempts

엔티티: `AuthAttempt`

| 컬럼 | 설명 |
|---|---|
| id | PK |
| attempt_key | `login|{email}|{ip}` · `reset|{email}|{ip}` · `reset|{email}|*`(이메일별), UNIQUE |
| attempt_count | 현재 집계 창 안의 시도 수 |
| window_started_at | 집계 창 시작 |
| locked_until | 잠금 해제 시각 |

## 삭제

회원 탈퇴는 `UserWithdrawnEvent`를 발행하고, 같은 트랜잭션에서 review·reward·dday·reading 리스너가 그 사용자의 데이터를 먼저 지운다. reading은 인증 → 세션 → 독서 기록 → 책 순서로 지운다.

`refresh_tokens`·`password_reset_tokens`와 그 이메일의 `auth_attempts`(로그인·재설정, 모든 IP)도 같은 트랜잭션에서 지운다. 가입하지 않은 이메일로 시도한 기록과 오래된 기록을 지우는 작업은 없다.
