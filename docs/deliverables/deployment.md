> 기준: main@cac7097 · 최종 확인: 2026-12-15 · 담당: 전체

# 배포와 실행 환경

책다듬이가 어디서 어떻게 돌아가는지 정리한다. 앱은 사용자 기기에서, 백엔드는 공용 우분투 서버에서 돌고, DB와 외부 API는 클라우드 서비스를 쓴다.

- 저장소에 없는 운영 사실(서버 구성, 파일 옮기는 방법)은 팀이 알려준 대로 적었다. 서버 주소는 적지 않는다.
- 비밀값은 적지 않는다. 환경변수 **이름**만 적는다.
- 개발 PC에서 실행·테스트하는 방법은 [conventions/testing.md](../conventions/testing.md)에 있다. 여기서는 링크로 대신한다.

## 1. 배포 다이어그램

```mermaid
flowchart LR
    subgraph Device["사용자 기기"]
        IOS["iOS 앱<br/>Expo 개발 빌드 또는 Release"]
        AND["Android 앱<br/>Expo 개발 빌드 또는 Release"]
        SECURE[("SecureStore<br/>Access·Refresh Token")]
        LOCALNOTI["OS 로컬 알림 예약<br/>expo-notifications"]
    end

    subgraph DevPC["개발자 PC"]
        METRO["Metro 번들러<br/>npx expo start"]
        LOCALBOOT["로컬 Spring Boot<br/>./gradlew bootRun 8080"]
    end

    subgraph Server["공용 백엔드 서버 (Ubuntu)"]
        NGINX["nginx<br/>80 포트"]
        BOOT["Spring Boot 4.1 / Java 21<br/>8080 포트, dev 프로필"]
    end

    DB[("Supabase PostgreSQL<br/>Session pooler")]
    YES24["YES24 Open API<br/>도서 검색·상세"]
    GMAIL["Gmail SMTP<br/>587 STARTTLS"]
    GEMINI["Gemini API<br/>독서 인증·책 추천"]
    BROWSER["메일 링크를 연 브라우저"]

    IOS -- "HTTP JSON, Bearer 토큰 (HTTPS 없음)" --> NGINX
    AND -- "HTTP JSON, Bearer 토큰" --> NGINX
    IOS --- SECURE
    IOS --- LOCALNOTI
    AND --- SECURE
    AND --- LOCALNOTI
    IOS -. "개발 빌드일 때 JS 번들" .-> METRO
    AND -. "개발 빌드일 때 JS 번들" .-> METRO
    IOS -. "개발 중 로컬 서버 사용 시" .-> LOCALBOOT
    NGINX -- "리버스 프록시" --> BOOT
    BOOT -- "JDBC, 연결 3개 이하" --> DB
    LOCALBOOT -- "JDBC" --> DB
    BOOT -- "HTTPS REST" --> YES24
    BOOT -- "SMTP" --> GMAIL
    BOOT -- "HTTPS REST" --> GEMINI
    GMAIL -. "비밀번호 재설정 메일" .-> BROWSER
    BROWSER -- "/email/reset" --> NGINX
```

| 노드 | 무엇 | 근거 |
|---|---|---|
| iOS·Android 앱 | Expo SDK 57, React Native 0.86. 서버 주소는 빌드 때 `EXPO_PUBLIC_API_BASE_URL`로 들어간다 | `frontend/package.json`, `frontend/src/api/baseUrl.ts` |
| SecureStore | 로그인 토큰 저장 (웹은 `sessionStorage`) | `frontend/src/utils/tokenStorage.ts` |
| OS 로컬 알림 | 독서 알림은 서버 푸시 없이 기기에 예약한다 | [reminder/overview.md](../domains/reminder/overview.md) |
| nginx | 80 포트로 받아 Spring Boot 8080으로 넘긴다 | 운영 사실 (저장소에 nginx 설정 없음) |
| Spring Boot | Java 21, Spring Boot 4.1.1. 기본 프로필 `dev` | `backend/build.gradle`, `application.properties` |
| Supabase PostgreSQL | 팀 공용 원격 DB. Session pooler 연결 수 제한 때문에 서버 하나당 연결 3개 | `application.properties`, [decisions/0001](../decisions/0001-postgresql-supabase.md) |
| YES24 Open API | 도서 검색·상세. 서버만 부른다 | `reading/infrastructure/yes24/Yes24Client` |
| Gmail SMTP | 비밀번호 재설정 메일만 보낸다 (가입 메일 없음) | `user/infrastructure/SmtpOutboundMail` |
| Gemini API | 독서 인증 사진 글자 추출, 서재 기반 책 추천 | `reading/infrastructure/ai/Gemini*` |
| 브라우저 | 재설정 메일 링크를 열면 서버가 그린 HTML 폼(`/email/reset`)이 나온다 | `user/presentation/EmailPageController` |

## 2. 운영 중인 서버 (공용 백엔드)

저장소에 없는 내용이다. 팀이 알려준 그대로 적는다.

| 항목 | 내용 |
|---|---|
| 서버 | 우분투 서버 한 대. nginx(80) → Spring Boot(8080) |
| DB | Supabase PostgreSQL (서버 안에 DB 없음) |
| 파일 옮기기 | 학교망에서 SSH가 막혀 있어 빌드한 파일을 USB로 옮긴다 |
| 실행 | 서버에 둔 실행 스크립트로 띄운다. systemd 서비스 등록 여부는 확인하지 않았다 |
| HTTPS | 아직 없다. 앱은 `http://`로 서버를 부른다 |
| iOS Release 빌드 | HTTPS가 없어 ATS 예외(`NSAllowsArbitraryLoads`)가 필요하다 |

- 기준 커밋의 `frontend/app.json`에는 `ios.infoPlist` ATS 설정이 없고, `ios/` 폴더는 git에서 제외된 자동 생성물이다. 그래서 Release 빌드를 만드는 사람이 빌드 때마다 예외를 넣어야 한다 (추정. 지금 어떻게 넣는지는 저장소에 기록 없음).
- 같은 이유로 앱 이름·번들 ID(`ios.bundleIdentifier`, `android.package`)도 기준 커밋의 `app.json`에 없다 ([TODO-36](../known-issues.md#todo-36)).

## 3. 백엔드 프로필과 환경변수

### 프로필

| 파일 | 언제 | 내용 |
|---|---|---|
| `application.properties` | 항상 | 공통 설정. `spring.profiles.active=dev`, JPA(`ddl-auto=update`, `open-in-view=false`), JWT, 메일(Gmail SMTP), 업로드 크기, AI 선택, DB 연결 수 |
| `application-dev.properties` | 기본 (`dev`) | Supabase DB 주소·사용자·비밀번호를 환경변수로 받음 |
| `application-local.properties` | `local` 프로필로 실행할 때 | 로컬 DB를 환경변수로 받음 |

- 테스트는 H2로 돌아 환경변수와 DB가 없어도 된다 ([conventions/testing.md](../conventions/testing.md) 4절).
- 테이블은 JPA가 만든다. 마이그레이션 도구가 없어 컬럼 삭제·이름 변경은 반영되지 않는다 ([TODO-18](../known-issues.md#todo-18)).

### 환경변수 (이름만)

| 이름 | 쓰는 곳 | 없으면 |
|---|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | `dev` 프로필 DB | 서버가 시작되지 않음 |
| `LOCAL_DB_URL`, `LOCAL_DB_USERNAME`, `LOCAL_DB_PASSWORD` | `local` 프로필 DB | `local`로 실행할 때 시작되지 않음 |
| `JWT_SECRET` | JWT 서명 | 서버가 시작되지 않음 |
| `YES24_API_KEY` | YES24 도서 검색 | 기본값이 비어 있음. 검색이 실패한다 (추정) |
| `MAIL_PASSWORD` | Gmail SMTP 앱 비밀번호 | 서버가 시작되지 않음 (자리표시자에 기본값 없음) |
| `GEMINI_API_KEY` | 독서 인증·책 추천 | 기본 구현이 `gemini`라 서버가 시작되지 않음 |
| `GEMINI_MODEL` | Gemini 모델 이름 | 기본값 사용 |
| `OCR_PROVIDER`, `RECOMMEND_PROVIDER` | AI 구현 선택. 기본 `gemini` (`mock`은 테스트 코드에만 있음) | 기본값 사용 |

`application.properties`에 환경변수 자리표시자가 없는 값도 스프링 규칙상 같은 이름의 환경변수로 덮어쓸 수 있다. 운영에서 신경 쓸 값은 아래와 같다. 서버가 실제로 덮어쓰는지는 확인하지 않았다.

| 설정 키 | 환경변수로 쓸 때 이름 | 뜻 |
|---|---|---|
| `spring.profiles.active` | `SPRING_PROFILES_ACTIVE` | 프로필 (기본 `dev`) |
| `app.public-base-url` | `APP_PUBLIC_BASE_URL` | 재설정 메일 링크의 서버 주소. 기본값이 `localhost`라 운영에서는 바꿔야 링크가 열린다 ([TODO-36](../known-issues.md#todo-36)) |
| `app.security.require-https` | `APP_SECURITY_REQUIRE_HTTPS` | `true`면 HTTPS로 넘김. 코드 기본 `false`. HTTPS가 없으니 지금은 `false`여야 한다 |
| `cors.allowed-origin-patterns` | `CORS_ALLOWED_ORIGIN_PATTERNS` | 웹 실행 때 허용 출처. 코드 기본은 localhost만 |

## 4. 프론트 환경 값

| 이름 | 쓰는 곳 | 비고 |
|---|---|---|
| `EXPO_PUBLIC_API_BASE_URL` | 앱이 부를 서버 주소 (`src/api/baseUrl.ts`) | 없으면 `http://localhost:8080`. 끝의 `/`와 `/api`는 떼어 낸다. 빌드 때 번들에 들어가므로 바꾸면 다시 빌드해야 한다 |
| `EXPO_PUBLIC_REMINDER_DAY_SECONDS` | 독서 알림 개발용 시간 줄이기 (`features/reminder/reminderScheduler.ts`) | 개발 모드(`__DEV__`)에서만 쓰고 Release에서는 무시 |

- 값은 `frontend/.env.local` 같은 로컬 파일에 둔다. `.env*.local`은 git에서 제외된다.
- 개발용 스위치 `FE1_USE_DEV_MOCK`, `PHOTO_VERIFY_USE_MOCK`은 환경변수가 아니라 코드 상수다. 배포 전에 둘 다 `false`인지 본다 ([conventions/testing.md](../conventions/testing.md) 3절).
- `app.json` 플러그인: `expo-router`, `expo-splash-screen`, `expo-image-picker`(사진), `expo-camera`(바코드), `expo-notifications`(로컬 알림). 카메라·알림처럼 네이티브 코드가 있는 라이브러리가 있어 Expo Go가 아니라 개발 빌드가 필요하다.

## 5. 빌드와 실행 명령

개발 PC 실행(`./gradlew bootRun`, `npx expo start`)과 테스트 명령은 [conventions/testing.md](../conventions/testing.md)를 본다. 아래는 배포용 빌드다. 저장소에 배포 스크립트가 없어 일반적인 Gradle·Expo CLI 명령으로 적었다 (추정).

| 대상 | 명령 | 결과 |
|---|---|---|
| 백엔드 jar | `cd backend && ./gradlew bootJar` | `backend/build/libs/*.jar` |
| 백엔드 실행 | `java -jar <jar 파일>` (필요한 환경변수를 먼저 설정) | 8080 포트 |
| iOS 개발 빌드 | `cd frontend && npx expo run:ios` | 시뮬레이터·기기에 설치, Metro에서 JS를 받음 |
| iOS Release | `cd frontend && npx expo run:ios --configuration Release` | JS가 앱에 들어감. ATS 예외 필요 (2절) |
| Android 개발 빌드 | `cd frontend && npx expo run:android` | |
| Android Release | `cd frontend && npx expo run:android --variant release` | |

- `ios/`·`android/`는 위 명령이 만드는 자동 생성물이다. 직접 고치지 않고 설정은 `app.json`에 둔다 (AGENTS.md 6절).
- EAS 설정 파일(`eas.json`)은 없다. 스토어 배포 절차도 없다.

## 6. 배포 절차 (현재 수동)

```mermaid
flowchart TB
    A["개발 PC: main 받기"] --> B["./gradlew test 통과 확인"]
    B --> C["./gradlew bootJar로 jar 만들기"]
    C --> D["USB로 서버에 jar 옮기기<br/>(학교망 SSH 막힘)"]
    D --> E["서버: 실행 중인 서버 멈추기 (추정)"]
    E --> F["서버: 실행 스크립트로 jar 실행<br/>환경변수는 서버에 설정"]
    F --> G["nginx 80 → 8080 연결 확인"]
    G --> H["앱 EXPO_PUBLIC_API_BASE_URL을<br/>서버 주소로 두고 빌드"]
    H --> I["iOS Release는 ATS 예외 넣고 빌드<br/>기기에 설치"]
```

1. main을 받아 백엔드 테스트를 통과시킨다.
2. `./gradlew bootJar`로 jar를 만든다.
3. jar를 USB로 서버에 옮긴다.
4. 서버에서 이전 프로세스를 멈추고(추정) 실행 스크립트로 새 jar를 띄운다. 환경변수(3절)는 서버에 미리 설정돼 있어야 한다.
5. 테이블 변경은 시작할 때 `ddl-auto=update`가 반영한다. 컬럼 삭제·이름 변경·CHECK 제약 변경은 반영되지 않으니 DB에서 직접 손봐야 한다 ([TODO-18](../known-issues.md#todo-18)).
6. 앱은 서버 주소를 `EXPO_PUBLIC_API_BASE_URL`로 넣어 빌드하고 기기에 설치한다.

## 7. 한계

저장소에서 확인되는 것과 운영 사실만 적는다.

| 한계 | 영향 | 관련 |
|---|---|---|
| HTTPS 없음 | 토큰·비밀번호가 평문 HTTP로 오간다. iOS Release는 ATS 예외가 필요하다. 코드에는 `app.security.require-https` 스위치만 있다 | 2절 |
| CI 없음 | 저장소에 `.github/` 같은 자동 검사 설정이 없다. 테스트·린트는 사람이 돌린다 | [TODO-37](../known-issues.md#todo-37) |
| 배포 자동화 없음 | jar 빌드·USB 이동·실행이 모두 수동이다. 배포 스크립트·nginx 설정·서비스 파일이 저장소에 없다 | 6절 |
| DB 마이그레이션 없음 | `ddl-auto=update`만 쓴다 | [TODO-18](../known-issues.md#todo-18) |
| DB 연결 수 | Supabase Session pooler 전체 연결이 적어 서버 하나당 3개로 제한한다. 팀원이 각자 서버를 띄우면 같은 한도를 나눠 쓴다 | [conventions/testing.md](../conventions/testing.md) 3절 |
| 재설정 링크 주소 | 기본값이 `localhost`. 운영 서버에서 바꾸지 않으면 메일 링크가 열리지 않는다 | [TODO-36](../known-issues.md#todo-36) |
| 클라이언트 IP | 로그인·재설정 제한은 "이메일 + IP"로 세고 IP는 `request.getRemoteAddr()`로 본다. 서버에 전달 헤더를 믿는 설정이 없어, nginx 뒤에서는 모든 요청이 nginx의 주소로 보인다. 제한이 사실상 이메일 단위가 되어 다른 곳의 실패 시도로 본인 로그인도 막힐 수 있다 | `user/presentation/ClientAddress`, [ISSUE-BUG-42](../known-issues.md#issue-bug-42) |
| 업로드 크기 | 서버는 사진 10MB까지 받지만, nginx는 따로 정하지 않으면 요청 본문을 1MB로 막는다. 앱이 사진을 줄여 보내긴 하지만 1MB를 넘으면 413이 날 수 있다 (추정. nginx 설정 미확인) | `application.properties` multipart, `photoVerifyApi.shrinkPhoto`, [TODO-72](../known-issues.md#todo-72) |
| 서버 한 대 | 서버·프로세스가 하나라 재시작 동안 서비스가 멈춘다. 서버 재부팅 뒤 자동 시작 여부는 확인하지 않았다 (systemd 미확인) | 2절 |
| Supabase 무료 플랜 | 오래 안 쓰면 일시정지된다. 연결 오류가 나면 대시보드에서 복구한다 | [conventions/testing.md](../conventions/testing.md) 3절 |
