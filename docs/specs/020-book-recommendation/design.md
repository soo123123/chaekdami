> 상태: in-progress · 작성: 2026-11-29 · 기준: main@6ae1319 · 담당: BE1 · 승인: BE1, FE1 (2026-11-29)
> 요구사항: [requirements.md](./requirements.md)

# 020 · book-recommendation — Design

## ① 흐름

```
[도서 검색 화면] ── GET /api/books/recommendations ──▶ BookController
                                                         │
                                                         ▼
                                        BookRecommendationService
   1. 서재 읽기 (짧은 읽기 트랜잭션) ─ 비어 있으면 [] 응답
   2. 캐시 확인 (사용자 번호 + 서재 지문) ─ 있으면 그대로 응답
   3. 트랜잭션 밖에서 BookRecommender.recommend(서재 요약) ─▶ Gemini: 후보 6권 {제목, 저자, 이유}
   4. 후보마다 Yes24Client.searchBooks(제목) ─▶ 실제 책과 맞춰 보기, 서재에 있는 책·중복 제외
   5. 앞에서부터 3권까지 응답, 캐시에 저장
```

- **서재 요약**: 최근 등록 순으로 최대 30권. 다 읽은 책 → 읽는 중인 책 → 읽기 전 책 순서로 보내고 상태를 함께 적는다 (R1.2). 제목·저자·상태만 보낸다. 사용자 번호·닉네임은 보내지 않는다.
- **서재 지문**: 서재 책 `bookId` 목록을 정렬해 만든 해시. 책을 등록하거나 삭제하면 지문이 바뀌어 다음 요청에서 새로 추천한다 (R5.2). 그래서 `BookService`를 고치지 않는다.
- **YES24 맞춰 보기**: 후보 제목으로 검색(정렬 `RELATION`, 5건)한다. 공백과 특수문자를 뺀 제목이 **완전히 같으면** 저자와 상관없이 그 책으로 본다 (LLM이 저자를 틀리는 경우가 많음). 제목이 **서로 포함되기만 하면**(부제·판형 차이) 저자 이름이 일부라도 겹쳐야 한다. 어느 한쪽에 저자가 없으면 제목만 본다. 맞는 책이 없으면 그 후보는 버린다 (R2.1).
- 연결 수가 적어서(Supabase 연결 3개) Gemini와 YES24 호출은 트랜잭션 밖에서 한다 ([testing.md](../../conventions/testing.md#3-실행)).

## ② 바뀌는 것

| 구분 | 변경 | 관련 R |
|---|---|---|
| API | **추가** `GET /api/books/recommendations` (로그인 필요). 응답 `200 {"items": [{itemId, isbn, title, author, publisher, publishedDate, coverUrl, reason}]}`. 앞의 7개 필드는 검색 결과 `BookSearchResponse.Item`과 같고, `reason`은 추천 이유 한 문장(최대 60자)이다. 추천이 없거나 실패하면 `200 {"items": []}`이다 | R1, R2, R3.1 |
| DB | 없음 (추천 결과는 서버 메모리 캐시에만 둔다) | R5 |
| 비즈니스 규칙 | **추가**: 서재 기반 추천 최대 3권, 서재에 있는 책 제외, YES24에 있는 책만, 실패하면 빈 목록 | R1~R3 |
| 비즈니스 규칙 | **추가**: 캐시. 성공 결과는 24시간 보관하고, 빈 결과(실패 포함)는 10분 보관한다 (실패가 이어질 때 AI를 계속 부르지 않게). 서버를 다시 켜면 비워진다 | R5.1 |
| 설정 | **추가** `reading.recommend.provider=${RECOMMEND_PROVIDER:mock}`. `gemini`면 Gemini를 쓰고, 키·모델은 독서 인증과 같은 `GEMINI_API_KEY`·`GEMINI_MODEL`을 쓴다. `mock`이면 고정 후보 6권을 내놓는다 (YES24 확인은 똑같이 거친다) | R1 |

**Gemini 호출 규칙**

| 항목 | 값 | 이유 |
|---|---|---|
| 응답 형식 | JSON 배열만: `[{"title","author","reason"}]` 6개 | 3권을 채우려면 YES24에서 못 찾는 후보를 감안해 여유분이 필요하다 |
| 프롬프트 조건 | 한국에서 구할 수 있는 책, 서재 목록에 있는 책 제외, **같은 시리즈는 최대 1권**, 이유는 한국어 60자 이내 | R1.3, R1.4 |
| temperature | 0.7 | 같은 서재여도 너무 뻔한 추천만 나오지 않게 |
| 시간 제한 | 연결 5초, 응답 15초 | 화면은 기다리지 않지만 서버 스레드를 오래 잡지 않게 |
| 다시 시도 | 없음 | 실패하면 빈 목록으로 끝낸다 (R3.1). 사용 한도 초과(429)도 같다 |
| 결과 정리 | 이유가 60자를 넘으면 자르고, JSON을 읽지 못하면 빈 목록 | R1.4, R3.1 |

**화면 (FE1 화면, BE1이 구현 — FE1 동의)**

- `BookSearchScreen`에서 검색어가 비어 있을 때, `RecentSearchList` 바로 아래에 `RecommendedBookList`를 둔다 (R4.1).
- 화면에 들어오면 한 번 요청한다. 불러오는 동안에는 작은 로딩 표시만 하고, 실패하거나 빈 목록이면 영역 전체를 숨긴다 (R3.2, R4.3).
- 항목은 표지·제목·저자·추천 이유로 보여 준다. 누르면 검색 결과와 같은 `FE1_ROUTES` 책 정보 화면(`itemId`)으로 간다 (R4.2).

## ③ 수정할 파일

| 파일 | 변경 내용 |
|---|---|
| `backend/src/main/java/com/chaekdami/reading/application/BookRecommendationService.java` | 새 파일. 서재 읽기 → 캐시 → 추천기 → YES24 맞춰 보기 |
| `backend/src/main/java/com/chaekdami/reading/infrastructure/ai/BookRecommender.java` | 새 파일. 추천 후보를 받는 인터페이스 (서재 요약 → 후보 목록) |
| `backend/src/main/java/com/chaekdami/reading/infrastructure/ai/GeminiBookRecommender.java` | 새 파일. `reading.recommend.provider=gemini`일 때 사용 |
| `backend/src/main/java/com/chaekdami/reading/infrastructure/ai/MockBookRecommender.java` | 새 파일. 기본값(mock)일 때 사용 |
| `backend/src/main/java/com/chaekdami/reading/presentation/BookController.java` | `GET /api/books/recommendations` 추가 |
| `backend/src/main/java/com/chaekdami/reading/presentation/dto/response/BookRecommendationResponse.java` | 새 파일. 응답 DTO |
| `backend/src/main/resources/application.properties` | `reading.recommend.*` 설정 추가 |
| `backend/src/test/java/com/chaekdami/reading/application/BookRecommendationServiceTest.java` | 새 파일. 서재 빈 경우, 서재 책 제외, YES24에 없는 후보 버림, 3권 제한, 캐시·지문, 실패 시 빈 목록 |
| `backend/src/test/java/com/chaekdami/reading/infrastructure/ai/GeminiBookRecommenderTest.java` | 새 파일. 응답 JSON 읽기, 코드 블록 감싼 답, 깨진 답, 이유 자르기 |
| `backend/http/` | 추천 요청 예시 추가 |
| `frontend/src/features/fe1/api/readingApi.ts` | `getBookRecommendations()` 추가 (http·mock 둘 다) |
| `frontend/src/features/fe1/types/reading.ts` | `BookRecommendation` 타입 추가 |
| `frontend/src/features/fe1/hooks/book/useBookRecommendations.ts` | 새 파일. 한 번 불러오기, 실패하면 빈 목록 |
| `frontend/src/features/fe1/components/book/RecommendedBookList.tsx` | 새 파일. 추천 도서 목록 |
| `frontend/src/features/fe1/screens/BookSearchScreen.tsx` | 최근 검색어 아래에 추천 목록 배치 |

## ④ 고칠 docs 문서

- [ ] `docs/domains/reading/api.md` — `GET /api/books/recommendations` 추가
- [ ] `docs/domains/reading/rules.md` — 추천 규칙(서재 요약, 제외, YES24 확인, 캐시, 실패 처리)
- [ ] `docs/domains/reading/overview.md` — 핵심 개념·코드 위치·현재 상태에 추천 추가
- [ ] `docs/conventions/testing.md` — 환경변수 `RECOMMEND_PROVIDER` 추가
- [ ] `docs/known-issues.md` — TODO-27 해결 처리 (main 병합 뒤)

## ⑤ 남은 질문 (❓)

- ❓ **개인정보 (BE3)**: 서재의 책 제목·저자를 Gemini(Google)에 보낸다. 개인정보처리방침이나 앱 안내에 적어야 하는가?
- ❓ **Gemini 사용량 (BE1)**: 독서 인증과 같은 임시 키를 쓴다. 추천 때문에 인증이 429를 더 자주 맞을 수 있다. 캐시로 사용자당 하루 1번 정도로 줄였지만, 따로 키를 둘지 정해야 한다 (TODO-23과 함께).
- ❓ **캐시 (BE1)**: 서버 메모리에 둔다. 서버가 여러 대가 되면 서버마다 따로 캐시한다. 지금은 한 대라 이대로 간다.

---

## 변경 기록

| 날짜 | 바뀐 내용 | 이유 | 결정 |
|---|---|---|---|
| 2026-11-29 | YES24 맞춰 보기: 제목이 완전히 같으면 저자를 보지 않음. 프롬프트: 같은 시리즈는 최대 1권 | 실제 확인에서 Gemini가 제목은 맞고 저자를 지어내 실제 책 4권이 모두 버려짐. 서재에 시리즈 책이 있으면 후보 6권이 모두 같은 시리즈로 나옴 | BE1 |
