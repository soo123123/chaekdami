> 기준: main@cac7097 · 최종 확인: 2026-12-15 · 담당: 전체

# 하네스 — 개발 프로세스와 품질 보증

AI(Claude Code)와 팀원이 같은 규칙으로 일하도록 만든 **문서·자동 검사·작업 절차**를 소프트웨어공학 관점(프로세스·품질 보증·형상 관리)에서 정리한다.

- 사용법과 명령, 옵션은 [conventions/harness.md](../conventions/harness.md)에 있다. 여기서는 다시 쓰지 않고 구조와 흐름만 그린다.
- 규칙의 원본은 루트 `AGENTS.md`, [specs/README.md](../specs/README.md), [known-issues.md](../known-issues.md) 맨 위 분류 기준이다.
- 지원하는 AI 도구는 Claude Code 하나다 ([decisions/0013](../decisions/0013-remove-cursor-rules.md)).

## 1. 구성

| 층 | 무엇 | 위치 | 역할 |
|---|---|---|---|
| 규칙 | 작업 지도 | `AGENTS.md`, `CLAUDE.md` | 믿는 순서, 작업별로 읽을 문서, 작업 원칙, 검증 명령, 하지 않는 것 |
| 규칙 | 스펙 절차 | [specs/README.md](../specs/README.md) (S1~S11) | requirements → design → tasks, 승인과 변경 루프 |
| 규칙 | 문제 기록 | [known-issues.md](../known-issues.md) | 문제·할 일·질문을 ID로 모은 한 곳, 진행 중 작업의 건드리는 곳 |
| 규칙 | 결정 기록 | [decisions/](../decisions/) | 설계·작업 방식을 바꾼 이유 (ADR) |
| 자동 검사 | hooks H1~H4 | `.claude/settings.json`, `.claude/hooks/` | 파일 수정 후 검사, 위험한 명령·파일 차단, 세션 시작 알림 |
| 작업 절차 | skills 4개 | `.claude/skills/` | new-spec, spec-next, docs-sync, issue-log |
| 검사 도구 | 스크립트 4개 | `scripts/harness/` | docs-check, contract-check, known-issues, main-news (공통 함수 `_common.py`) |
| 보기용 | 노션 보드 | 노션 "책다듬이" 페이지 | 할 일(총괄)·문제·질문 보드. 기준은 known-issues ([0009](../decisions/0009-notion-issue-board.md), [0012](../decisions/0012-notion-question-board.md)) |

```mermaid
flowchart TB
  subgraph Rules["규칙 문서"]
    AG["AGENTS.md / CLAUDE.md"]
    SP["specs/README.md<br/>S1~S11"]
    KI["known-issues.md<br/>(main에서만)"]
    DC["decisions/"]
  end
  subgraph Claude["Claude Code"]
    HK["hooks H1~H4"]
    SK["skills<br/>new-spec · spec-next<br/>docs-sync · issue-log"]
  end
  subgraph Scripts["scripts/harness"]
    DCK["docs-check.py"]
    CCK["contract-check.py"]
    KIP["known-issues.py"]
    MN["main-news.py"]
  end
  NT["노션 보드<br/>(보기용)"]
  GH["GitHub main"]

  AG --> SK
  SP --> SK
  HK -- "H1" --> DCK
  HK -- "H1" --> CCK
  HK -- "H4" --> KIP
  HK -- "H4" --> MN
  SK --> KIP
  SK --> DCK
  SK -- "issue-log" --> NT
  KIP -- "open · push" --> KI
  KIP -- "known-issues만 push" --> GH
  MN -- "fetch" --> GH
  DCK -- "문제 ID 확인" --> KI
```

## 2. 품질 게이트

무엇을, 언제, 어떤 도구로 확인하는지 정리한다. "막음"은 작업 자체를 멈추고, "알림"은 Claude에게 결과만 전한다.

| 게이트 | 확인하는 것 | 언제 | 도구 | 방식 |
|---|---|---|---|---|
| 문서 상태 | 상태 줄, 깨진 링크, 문서에 없는 백엔드 API, 비밀값, 없는 문제 ID, 브랜치의 known-issues 수정 | 문서·API 파일 수정 직후 / 작업 완료 전 | H1 → `docs-check.py` | 알림 |
| API 계약 | 앱이 부르는 `/api` 경로가 백엔드에 있는지 | API 파일 수정 직후 / 작업 완료 전 | H1 → `contract-check.py` | 알림 |
| 커밋·병합 | `git commit·push·merge`, `gh pr merge` | 셸 명령 실행 전 | H2 → `guard-git.py` | 막음 (known-issues 스크립트는 예외) |
| 금지 파일 | `frontend/ios·android/`, `.env` 류, 브랜치의 `docs/known-issues.md` | 파일 쓰기 전 | H3 → `guard-files.py` | 막음 |
| 승인된 스펙 | `approved` 이후 requirements·design 수정 | 파일 쓰기 전 | H3 → `guard-files.py` | 사람에게 확인 |
| 작업 겹침 | 내가 건드릴 파일이 다른 진행 중 작업과 겹치는지 | design 작성·구현 시작 전 | `known-issues.py overlap` | 사람이 순서 조정 |
| 범위 이탈 | 스펙 브랜치가 등록한 범위 밖을 고쳤는지, main에서 내 파일이 먼저 바뀌었는지 | 세션 시작(H4) / 작업마다 | `known-issues.py drift` | 알림 |
| main 변경 | 지난 확인 이후 main에 올라온 커밋과 내 작업 영향(겹침·충돌·공용 파일) | 세션 시작(H4) | `main-news.py` | 알림 (합치지 않음) |
| 코드 검증 | 백엔드 테스트, 프론트 타입·린트 | 작업 완료 전 | `./gradlew test`, `tsc --noEmit`, `npm run lint` | 사람·AI가 실행 |
| 사람 승인 | requirements·design | 스펙마다 2번 | S6 | 사람 |

> ⏳ main 보호와 CI가 아직 없어, 위 검사는 모두 로컬에서만 돈다 — [TODO-37](../known-issues.md#todo-37)

## 3. 자동 검사 흐름 (hooks)

### 3.1 파일 수정 후 검사 — H1

```mermaid
sequenceDiagram
  participant C as Claude
  participant H as check-after-edit.py
  participant D as docs-check.py
  participant K as contract-check.py
  C->>H: 파일 수정 끝 (PostToolUse)
  alt 문서 파일 (docs/, AGENTS.md, CLAUDE.md, README.md)
    H->>D: 실행
  else API 파일 (Controller.java, api/*.ts, constants/*.ts)
    H->>D: 실행 (API 누락 검사 포함)
    H->>K: 실행
  else 그 밖의 파일
    H-->>C: 아무것도 하지 않음
  end
  opt 문제가 있음
    H-->>C: 검사 결과를 전달 (막지 않음)
  end
```

main 작업 공간의 known-issues(`.worktrees/known-issues/`)를 고쳤으면 그 작업 공간 기준으로 `docs-check`를 돌린다. 코드 위치: `.claude/hooks/check-after-edit.py`

### 3.2 명령·파일 차단 — H2, H3

```mermaid
sequenceDiagram
  participant C as Claude
  participant G as guard-git.py
  participant F as guard-files.py
  participant U as 사람
  C->>G: 셸 명령 실행 전 (PreToolUse Bash)
  alt git commit · push · merge 또는 gh pr merge
    G-->>C: 막음, 사람이 실행할 명령을 안내하게 함
  else known-issues.py push 또는 조회 명령
    G-->>C: 통과
  end
  C->>F: 파일 쓰기 전 (PreToolUse Edit · Write)
  alt frontend/ios·android, .env 류, 브랜치의 known-issues.md
    F-->>C: 막음, 대신 할 일을 안내
  else approved 이후 스펙의 requirements·design
    F->>U: 확인 창
    U-->>F: 허용 또는 거절
  else 그 밖의 파일
    F-->>C: 통과
  end
```

코드 위치: `.claude/hooks/guard-git.py`, `.claude/hooks/guard-files.py`, 공통 `.claude/hooks/_hook.py`

### 3.3 세션 시작 알림 — H4

```mermaid
sequenceDiagram
  participant S as Claude Code 세션
  participant N as session-news.py
  participant KI as known-issues.py
  participant MN as main-news.py
  participant G as origin/main
  S->>N: 시작 · 재개 · clear (SessionStart)
  N->>KI: news --quiet
  KI->>G: fetch
  KI-->>N: 지난 확인 이후 바뀐 문제·할 일·질문 (내 파트 먼저)
  N->>KI: drift --quiet
  KI-->>N: 스펙 브랜치면 범위 밖 수정, main에서 먼저 바뀐 내 파일
  N->>MN: --quiet --no-fetch
  MN-->>N: main에 새로 올라온 커밋과 내 작업 영향
  alt 알릴 것이 있음
    N-->>S: 요약을 Claude에게 전달
  else 없거나 네트워크 실패
    N-->>S: 조용히 넘어감
  end
```

"지난 확인 시점"과 내 파트는 각자 컴퓨터의 `.git/` 안에만 저장한다 (`known-issues-seen`, `main-news-seen`, `git config chaekdami.part`). 코드 위치: `.claude/hooks/session-news.py`

## 4. 작업 절차 (skills)

| skill | 시작 말 | 단계 | 사람 확인 |
|---|---|---|---|
| `new-spec` | "새 스펙: ○○" | 스펙 필요 판단 → 시작 전 고지 → 번호 → requirements → design + 겹침 확인 → 진행 중 작업 등록 | 3번 (고지, requirements, design) |
| `spec-next` | "스펙 004 다음 작업" | 승인 확인 → 겹침 확인 → 첫 미완료 작업 구현·검증·체크 → drift → 설계와 다르면 멈춤 → 마지막에 docs 반영 | 설계와 다를 때 |
| `docs-sync` | "PR 확인해줘", "문서 맞춰줘" | 병합 전 PR 확인 / 병합 후 코드 변경을 `docs/domains`에 반영 | 보고 후 |
| `issue-log` | "todo 보여줘", "문제로 기록해줘", "TODO-N 시작할게" | 최신 main에서 조회 / 분류 → ID → main에 push → 도메인 문서 표시 / 시작 전 고지 / 노션 반영 | 시작 전 고지 ([0011](../decisions/0011-start-briefing.md)) |

코드 위치: `.claude/skills/<이름>/SKILL.md`

## 5. 상태 모델

### 5.1 스펙

[specs/README.md](../specs/README.md) S5·S6·S10·S11을 그림으로 옮겼다.

```mermaid
stateDiagram-v2
  [*] --> draft: new-spec 시작
  draft --> draft: requirements 확인 후 design 작성
  draft --> approved: 사람 승인 (S6)
  approved --> in_progress: spec-next 첫 작업
  in_progress --> in_progress: 설계와 다름, 멈춤 후 사람 방향, design 변경 기록과 tasks 먼저 수정 (S10)
  in_progress --> done: 마지막 작업 docs 반영 끝
  draft --> superseded: 다른 스펙으로 대체
  approved --> superseded: 다른 스펙으로 대체
  done --> [*]
  superseded --> [*]
```

| 전이 | 조건 | 지켜 주는 것 |
|---|---|---|
| draft → approved | 스펙 시작한 사람 + 영향받는 파트 담당 1명 확인 | 사람 (S6) |
| approved 이후 requirements·design 수정 | 사람이 방향을 줬을 때만 | H3 확인 창 (S11) |
| approved → in-progress | known-issues "🚧 진행 중 작업"에 건드리는 파일 등록 | `known-issues.py paths·overlap` |
| in-progress 중 | 등록 범위 밖 수정 감지 | `known-issues.py drift` |
| in-progress → done | 마지막 작업 "docs 반영" 체크 | tasks.md (S4) |

### 5.2 문제·할 일 항목

[known-issues.md](../known-issues.md) 분류 기준의 상태 규칙을 그림으로 옮겼다.

```mermaid
stateDiagram-v2
  [*] --> 열림: issue-log 기록 (ID 부여, main에 push)
  열림 --> 시작전고지: TODO-N 시작할게
  시작전고지 --> 열림: 담당자가 보류
  시작전고지 --> 진행중: 담당자 답을 받음 (스펙 번호 기록)
  진행중 --> 해결: 고친 코드가 main에 병합됨
  해결 --> [*]: 4장 해결됨으로 이동, 도메인 문서 표시 줄 삭제
```

- ID는 한 번 붙이면 바꾸거나 다시 쓰지 않는다.
- 질문(ASK)은 정해지면 결과를 적고 해결로 옮긴다. 노션 질문 보드도 함께 맞춘다 ([0012](../decisions/0012-notion-question-board.md)).

## 6. 형상 관리 — known-issues를 main에 올리는 흐름

기능 브랜치에서 known-issues를 고치면 병합 때 충돌하고 오래된 목록을 보게 된다. 그래서 이 파일만 main 작업 공간에서 고쳐 바로 올린다 ([0008](../decisions/0008-known-issues-on-main.md)).

```mermaid
sequenceDiagram
  participant W as 작업자 또는 Claude
  participant K as known-issues.py
  participant T as .worktrees/known-issues
  participant G as origin/main
  W->>K: open
  K->>G: fetch
  K->>T: main 작업 공간을 최신 main으로
  K-->>W: 고칠 파일 경로
  W->>T: docs/known-issues.md 수정
  W->>K: push -m "docs: 요약"
  K->>K: known-issues.md 한 파일만 바뀌었는지 확인
  K->>G: 커밋 후 push
  alt 다른 사람이 먼저 올림
    K->>G: 받아서 다시 쌓기
    alt 같은 ID가 생김
      K-->>W: 멈춤, 다시 open 후 번호 맞추기
    end
  end
  K-->>W: 올림 완료
```

그 밖의 형상 관리 규칙(브랜치 이름, 커밋 메시지, PR 체크리스트)은 [conventions/git.md](../conventions/git.md)에 있다. push와 병합은 사람이 한다.

## 7. 하네스를 바꾸는 법

- hooks·skills·검사 스크립트는 API·DB·비즈니스 규칙을 바꾸지 않는 작업 도구라 스펙 없이 고친다 ([0007](../decisions/0007-hooks-skills.md)).
- 고칠 때는 [conventions/harness.md](../conventions/harness.md)를 함께 고치고, 팀 작업 방식이 바뀌면 [decisions/](../decisions/)에 이유를 남긴다. 구조나 흐름이 바뀌면 이 문서의 그림도 고친다.

## 8. 남은 일

| 항목 | 내용 |
|---|---|
| [TODO-37](../known-issues.md#todo-37) | main 보호와 CI가 없다. 검사는 로컬에서만 돈다 |
| H1을 막는 방식으로 | contract-check 불일치가 0건이 됐으니 알림에서 막음으로 올릴지 정한다 ([conventions/harness.md](../conventions/harness.md) 1장) |
| 프론트 자동 테스트 | 없음. 품질 게이트에 들어갈 테스트가 백엔드뿐이다 |
