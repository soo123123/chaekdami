package com.chaekdami.reading.infrastructure.ai;

import com.chaekdami.reading.domain.ReadingStatus;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

// Gemini로 서재 기반 책 추천 후보를 받음 (reading.recommend.provider=gemini 일 때 사용, 스펙 020)
// - 키·모델은 독서 인증과 같은 GEMINI_API_KEY·GEMINI_MODEL
// - 다시 시도하지 않음. 실패(시간 초과·오류·사용 한도 초과)하거나 답을 읽지 못하면 빈 목록
@Slf4j
@Component
@ConditionalOnProperty(name = "reading.recommend.provider", havingValue = "gemini")
public class GeminiBookRecommender implements BookRecommender {

    static final int CANDIDATE_COUNT = 6;    // 3권을 채우려고 여유 있게 받음 (YES24에서 못 찾는 후보 감안)
    static final int MAX_REASON_LENGTH = 60;

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private static final String PROMPT = """
            너는 한국 독서 앱의 책 추천 담당이다. 아래는 사용자의 서재 목록이다.
            [완독]과 [읽는 중]인 책을 가장 중요한 취향으로 보고, [읽기 전]인 책은 참고만 한다.
            이 사용자가 다음에 읽으면 좋을 책 %d권을 골라라.
            - 한국에서 구할 수 있는 책(국내서 또는 한국어 번역서)만 고른다.
            - 서재 목록에 있는 책은 고르지 않는다. 같은 책을 두 번 고르지 않는다.
            - 같은 시리즈의 책은 최대 1권만 고른다. 서재에 있는 시리즈의 다른 권도 1권까지만.
            - 실제로 출간된 책만 고른다. 제목과 저자를 정확히 쓴다. 제목에 부제·권수는 붙이지 않는다.
            - reason은 왜 추천하는지 한국어 한 문장, %d자 이내.
            아래 JSON 배열 하나로만 답하라. 설명이나 코드 블록 없이 JSON만 출력한다.
            [{"title": "...", "author": "...", "reason": "..."}]

            서재 목록:
            %s
            """;

    private final RestClient restClient;
    private final String model;

    public GeminiBookRecommender(@Value("${reading.recommend.gemini.base-url:https://generativelanguage.googleapis.com}") String baseUrl,
                                 @Value("${reading.recommend.gemini.api-key:}") String apiKey,
                                 @Value("${reading.recommend.gemini.model:gemini-3.8-flash}") String model) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("reading.recommend.provider=gemini 인데 GEMINI_API_KEY 환경변수가 없습니다.");
        }
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(15));
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .defaultHeader("x-goog-api-key", apiKey)   // 키는 헤더로만 보냄 (URL에 넣지 않음)
                .build();
        this.model = model;
    }

    @Override
    public List<Candidate> recommend(List<ShelfBook> shelf) {
        if (shelf.isEmpty()) {
            return List.of();
        }
        Map<String, Object> body = Map.of(
                "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt(shelf))))),
                "generationConfig", Map.of("temperature", 0.7)
        );
        long started = System.currentTimeMillis();
        try {
            GeminiResponse response = restClient.post()
                    .uri("/v1beta/models/{model}:generateContent", model)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(GeminiResponse.class);
            List<Candidate> candidates = parse(firstText(response));
            log.info("Gemini 책 추천 완료 ({}): {}ms, 서재 {}권, 후보 {}권", model,
                    System.currentTimeMillis() - started, shelf.size(), candidates.size());
            return candidates;
        } catch (Exception e) {
            log.warn("Gemini 책 추천 실패 ({}ms, 모델 {}, 판단 {}): {}", System.currentTimeMillis() - started, model,
                    GeminiRetryPolicy.classify(e), e.getMessage());
            return List.of();
        }
    }

    static String prompt(List<ShelfBook> shelf) {
        StringBuilder sb = new StringBuilder();
        for (ShelfBook book : shelf) {
            sb.append("- [").append(label(book.status())).append("] ").append(book.title());
            if (book.author() != null && !book.author().isBlank()) {
                sb.append(" / ").append(book.author());
            }
            sb.append('\n');
        }
        return PROMPT.formatted(CANDIDATE_COUNT, MAX_REASON_LENGTH, sb);
    }

    private static String label(ReadingStatus status) {
        if (status == ReadingStatus.COMPLETED) {
            return "완독";
        }
        return status == ReadingStatus.IN_PROGRESS ? "읽는 중" : "읽기 전";
    }

    // 답에서 JSON 배열만 꺼내 읽음 (코드 블록으로 감싸 와도 됨). 읽지 못하면 빈 목록
    static List<Candidate> parse(String answer) {
        if (answer == null) {
            return List.of();
        }
        int start = answer.indexOf('[');
        int end = answer.lastIndexOf(']');
        if (start < 0 || end <= start) {
            return List.of();
        }
        JsonNode root;
        try {
            root = JSON.readTree(answer.substring(start, end + 1));
        } catch (Exception e) {
            return List.of();
        }
        if (!root.isArray()) {
            return List.of();
        }
        List<Candidate> result = new ArrayList<>();
        for (JsonNode node : root) {
            String title = text(node, "title");
            if (title == null) {
                continue;
            }
            result.add(new Candidate(title, text(node, "author"), cut(text(node, "reason"))));
            if (result.size() == CANDIDATE_COUNT) {
                break;
            }
        }
        return result;
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || !value.isString()) {
            return null;
        }
        String s = value.asString().trim();
        return s.isEmpty() ? null : s;
    }

    private static String cut(String reason) {
        if (reason == null || reason.length() <= MAX_REASON_LENGTH) {
            return reason;
        }
        return reason.substring(0, MAX_REASON_LENGTH);
    }

    private static String firstText(GeminiResponse response) {
        if (response == null || response.candidates() == null || response.candidates().isEmpty()) {
            return "";
        }
        Content content = response.candidates().get(0).content();
        if (content == null || content.parts() == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (Part part : content.parts()) {
            if (part.text() != null) {
                sb.append(part.text());
            }
        }
        return sb.toString();
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record GeminiResponse(List<GeminiCandidate> candidates) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record GeminiCandidate(Content content) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Content(List<Part> parts) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Part(String text) {}
}
