> 상태: in-progress · 작성: 2026-11-29 · 기준: main@6ae1319 · 담당: BE1
> 요구사항: [requirements.md](./requirements.md) · 설계: [design.md](./design.md)

# 020 · book-recommendation — Tasks

**진행 규칙**
- 위에서부터 순서대로 한다. 끝난 작업은 체크한다.
- 작업 하나는 한 번에 끝나고 바로 검증할 수 있는 크기로 쪼갠다.
- 설계와 다르게 해야 하면 멈추고 보고한다. (S10)

## 1. 추천 후보 (AI)

- [x] 1.1 `BookRecommender` 인터페이스와 `MockBookRecommender`, `reading.recommend.provider` 설정 추가 — R1.1
      검증: `cd backend && ./gradlew test` (서버가 mock으로 뜨는지 기존 `@SpringBootTest` 통과)
- [x] 1.2 `GeminiBookRecommender` — 프롬프트, JSON 읽기, 이유 60자 자르기, 실패하면 빈 목록 — R1.2, R1.4, R3.1
      검증: `GeminiBookRecommenderTest`

## 2. 추천 서비스와 API

- [x] 2.1 `BookRecommendationService` — 서재 요약(30권, 상태 순서), 빈 서재면 빈 목록 — R1.1, R1.2, R1.5
      검증: `BookRecommendationServiceTest`
- [x] 2.2 YES24 맞춰 보기, 서재 책·중복 제외, 최대 3권 — R1.3, R2.1~R2.3
      검증: `BookRecommendationServiceTest`
- [x] 2.3 캐시 (성공 24시간, 빈 결과 10분, 서재 지문이 바뀌면 새로 추천) — R5.1, R5.2
      검증: `BookRecommendationServiceTest`
- [x] 2.4 `GET /api/books/recommendations`, 응답 DTO, `backend/http/` 예시 — R2.2, R3.1
      검증: `./gradlew test`, 서버를 켜고 http 예시로 200 응답 확인 (mock, gemini 각각)

## 3. 앱 (FE1 화면, BE1이 구현 — FE1 동의 2026-11-29)

- [x] 3.1 `readingApi.getBookRecommendations`, 타입, `useBookRecommendations` — R3.2
      검증: `cd frontend && npx tsc --noEmit`, `python3 scripts/harness/contract-check.py`
- [x] 3.2 `RecommendedBookList`와 `BookSearchScreen` 배치, 누르면 책 정보 화면 — R4.1~R4.3
      검증: `npx tsc --noEmit`, `npm run lint`(새 오류 없음), 웹·시뮬레이터에서 검색 화면 확인 (서재 있음·없음·서버 꺼짐)

## 4. docs 반영

- [x] 4.1 design ④의 docs 문서 반영, 스펙 상태 갱신 — 전체
      검증: `python3 scripts/harness/docs-check.py`
