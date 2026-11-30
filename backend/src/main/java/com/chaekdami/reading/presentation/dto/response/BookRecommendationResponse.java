package com.chaekdami.reading.presentation.dto.response;

import java.util.List;

// 서재 기반 추천 도서 (최대 3권, 스펙 020). 추천이 없거나 실패하면 items 가 빈 배열
public record BookRecommendationResponse(List<Item> items) {

    // 앞의 7개 필드는 검색 결과(BookSearchResponse.Item)와 같음 → 앱이 검색 결과처럼 책 정보 화면으로 이동
    public record Item(
            Long itemId,            // YES24 상품 번호
            String isbn,            // ISBN
            String title,           // 책 제목
            String author,          // 저자
            String publisher,       // 출판사
            String publishedDate,   // 출간일 (2019-02-26 형태)
            String coverUrl,        // 표지 이미지 주소
            String reason           // 추천 이유 한 문장 (최대 60자)
    ) {}

    public static BookRecommendationResponse empty() {
        return new BookRecommendationResponse(List.of());
    }
}
