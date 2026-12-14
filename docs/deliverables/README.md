> 기준: main@cac7097 · 최종 확인: 2026-12-15 · 담당: 전체

# deliverables — 소프트웨어공학 설계 산출물

요구 분석부터 테스트·배포까지, 소프트웨어공학 생명주기에서 요구하는 산출물을 모은 폴더다.
**지금 코드의 모습**을 기준으로 정리했다. 문서와 코드가 다르면 코드가 맞다.

- 도메인별 API·DB·규칙의 원본은 [domains/](../domains/)에 있다. 이 폴더는 그 내용을 다시 쓰지 않고 **모델·흐름·연결** 관점으로 묶는다.
- 바뀔 모습은 여기가 아니라 스펙의 design.md에 먼저 쓴다 ([specs/README.md](../specs/README.md)).
- 코드로 확인하지 못하고 추론한 내용에는 "(추정)"을 단다.

## 산출물 목록

| 단계 | 산출물 | 문서 | 같이 볼 곳 |
|---|---|---|---|
| 요구 분석 | 요구사항 정의서 (기능·비기능) | [requirements.md](./requirements.md) | [overview.md](../overview.md), 스펙의 requirements.md |
| 요구 분석 | 유스케이스 다이어그램·명세 | [use-cases.md](./use-cases.md) | |
| 아키텍처 설계 | 시스템 구성도·계층·도메인 의존 | [architecture.md](../architecture.md) | |
| 아키텍처 설계 | 배포 다이어그램·실행 환경 | [deployment.md](./deployment.md) | [conventions/testing.md](../conventions/testing.md) |
| 아키텍처 설계 | 설계 결정 기록 (ADR) | [decisions/](../decisions/) | |
| 상세 설계 | 도메인 모델 (클래스 다이어그램) | [domain-model.md](./domain-model.md) | |
| 상세 설계 | 상태 다이어그램 | [state-diagrams.md](./state-diagrams.md) | 도메인 rules.md |
| 상세 설계 | 시퀀스 다이어그램 | [sequences.md](./sequences.md) | |
| 데이터 설계 | ERD·테이블 정의서 | 도메인별 data.md | [reading](../domains/reading/data.md) · [review](../domains/review/data.md) · [reward](../domains/reward/data.md) · [dday](../domains/dday/data.md) · [user](../domains/user/data.md) · [reminder](../domains/reminder/data.md) |
| 인터페이스 설계 | API 명세·에러 코드 | 도메인별 api.md | [conventions/api.md](../conventions/api.md) |
| UI 설계 | 화면 정의서·화면 흐름도 | [screens.md](./screens.md) | |
| 테스트 | 테스트 계획·케이스 명세 | [test-cases.md](./test-cases.md) | [conventions/testing.md](../conventions/testing.md) |
| 추적 | 요구사항 추적표 (RTM) | [traceability.md](./traceability.md) | |
| 프로세스·품질 보증 | 하네스 (구성도·품질 게이트·검사 흐름·스펙/문제 상태) | [harness.md](./harness.md) | [conventions/harness.md](../conventions/harness.md) |
| 관리 | 용어집 · 코딩 규칙 · 이슈 | [glossary.md](../glossary.md) · [conventions/](../conventions/) · [known-issues.md](../known-issues.md) | |

## ID 규칙

| 대상 | ID | 정의한 곳 |
|---|---|---|
| 기능 요구사항 | `FR-<도메인>-NN` | requirements.md |
| 비기능 요구사항 | `NFR-<분류>-NN` | requirements.md |
| 유스케이스 | `UC-NN` | use-cases.md |
| 화면 | `SCR-NN` | screens.md |
| 테스트 케이스 | `TC-<도메인>-NN` | test-cases.md |

추적표는 이 ID로 요구사항 → 유스케이스 → API → 화면 → 테스트를 잇는다.
