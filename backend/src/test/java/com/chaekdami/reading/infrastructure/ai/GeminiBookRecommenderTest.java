package com.chaekdami.reading.infrastructure.ai;

import com.chaekdami.reading.domain.ReadingStatus;
import com.chaekdami.reading.infrastructure.ai.BookRecommender.Candidate;
import com.chaekdami.reading.infrastructure.ai.BookRecommender.ShelfBook;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class GeminiBookRecommenderTest {

    @Test
    void JSON_배열을_읽는다() {
        List<Candidate> result = GeminiBookRecommender.parse("""
                [{"title": "아몬드", "author": "손원평", "reason": "성장 이야기를 좋아한다면"},
                 {"title": "데미안", "author": "헤르만 헤세", "reason": "고전을 원한다면"}]
                """);

        assertThat(result).containsExactly(
                new Candidate("아몬드", "손원평", "성장 이야기를 좋아한다면"),
                new Candidate("데미안", "헤르만 헤세", "고전을 원한다면"));
    }

    @Test
    void 코드_블록으로_감싸도_읽는다() {
        List<Candidate> result = GeminiBookRecommender.parse("""
                ```json
                [{"title": "아몬드", "author": "손원평", "reason": "이유"}]
                ```
                """);

        assertThat(result).extracting(Candidate::title).containsExactly("아몬드");
    }

    @Test
    void 깨진_답이나_빈_답은_빈_목록() {
        assertThat(GeminiBookRecommender.parse("추천할 책이 없습니다")).isEmpty();
        assertThat(GeminiBookRecommender.parse("[{\"title\": \"아몬드\", ")).isEmpty();
        assertThat(GeminiBookRecommender.parse("{\"title\": \"아몬드\"}")).isEmpty();
        assertThat(GeminiBookRecommender.parse("")).isEmpty();
        assertThat(GeminiBookRecommender.parse(null)).isEmpty();
    }

    @Test
    void 제목이_없는_항목은_빼고_저자_이유는_없어도_된다() {
        List<Candidate> result = GeminiBookRecommender.parse("""
                [{"author": "누구"}, {"title": "  "}, {"title": "봄", "author": 3}]
                """);

        assertThat(result).containsExactly(new Candidate("봄", null, null));
    }

    @Test
    void 이유는_60자까지_자르고_후보는_6권까지() {
        String longReason = "가".repeat(80);
        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < 8; i++) {
            json.append(i == 0 ? "" : ",").append("{\"title\": \"책").append(i).append("\", \"reason\": \"").append(longReason).append("\"}");
        }
        List<Candidate> result = GeminiBookRecommender.parse(json.append("]").toString());

        assertThat(result).hasSize(GeminiBookRecommender.CANDIDATE_COUNT);
        assertThat(result.get(0).reason()).hasSize(GeminiBookRecommender.MAX_REASON_LENGTH);
    }

    @Test
    void 프롬프트에_상태와_제목_저자를_넣는다() {
        String prompt = GeminiBookRecommender.prompt(List.of(
                new ShelfBook("아몬드", "손원평", ReadingStatus.COMPLETED),
                new ShelfBook("데미안", null, ReadingStatus.NOT_STARTED)));

        assertThat(prompt).contains("- [완독] 아몬드 / 손원평", "- [읽기 전] 데미안\n", "6권", "같은 시리즈의 책은 최대 1권");
    }
}
