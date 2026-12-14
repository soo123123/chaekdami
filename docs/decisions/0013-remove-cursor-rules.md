> 기준: main@cac7097 · 최종 확인: 2026-12-15 · 담당: FE1

# 0013 · Cursor 규칙을 없애고 Claude Code 하네스만 둔다

- 상태: 채택 · 2026-12-15 · 결정: FE1

## 예전 설계
AI 도구로 Claude Code와 Cursor를 함께 지원했다. Cursor는 hooks·skills가 없어 `.cursor/rules/`에 규칙 두 개를 두었다 ([스펙 000](../specs/000-harness-bootstrap/), [0007](./0007-hooks-skills.md)).

- `agents.mdc`: AGENTS.md 요약
- `commit-message.mdc`: 커밋 메시지 형식 (git.md 커밋 규칙의 원본)

## 바꾼 이유
- 팀이 Claude Code만 쓴다. Cursor 규칙은 읽는 도구가 없다.
- 같은 규칙이 AGENTS.md·git.md·`agents.mdc` 세 곳에 있어, 규칙이 바뀔 때마다 함께 고쳐야 했다 ([0011](./0011-start-briefing.md)도 `agents.mdc`를 함께 고쳤다).

## 지금 방식
- `.cursor/rules/`를 지웠다. 작업 규칙의 진입점은 `AGENTS.md`(Claude Code는 `CLAUDE.md`가 불러옴) 하나다.
- 커밋 메시지 규칙의 원본은 [conventions/git.md](../conventions/git.md#커밋-메시지)다.
- `.gitignore`의 `.cursor/` 줄은 남긴다. 개인이 Cursor를 써도 설정이 커밋되지 않게 한다.

## 영향
- 바뀐 문서: 루트 `AGENTS.md`(1·8장), [conventions/git.md](../conventions/git.md), [conventions/harness.md](../conventions/harness.md), [GUIDE.md](../GUIDE.md)
- 바뀐 도구: `main-news.py`의 공용 파일 목록에서 `.cursor/` 제외
- 0007·0010·0011과 스펙 000·001에 남은 Cursor 이야기는 당시 기록이라 그대로 둔다.
- known-issues [TODO-37](../known-issues.md#todo-37)의 "Cursor 규칙에 push 규칙" 부분은 이 변경이 main에 병합된 뒤 지운다.
