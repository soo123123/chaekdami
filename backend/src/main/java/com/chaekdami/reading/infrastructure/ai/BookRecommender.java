package com.chaekdami.reading.infrastructure.ai;

import com.chaekdami.reading.domain.ReadingStatus;

import java.util.List;

// 내 서재 요약을 받아 다음에 읽을 책 후보를 돌려줌 (reading.recommend.provider 로 구현 선택, 스펙 020)
// - 후보는 실제로 있는 책인지 모르므로, 서비스가 YES24에서 다시 확인한다
// - 실패하면 예외 대신 빈 목록을 돌려준다
public interface BookRecommender {

    List<Candidate> recommend(List<ShelfBook> shelf);

    // AI에 보내는 서재 책 한 권 (사용자 번호·닉네임은 보내지 않음)
    record ShelfBook(String title, String author, ReadingStatus status) {}

    // AI가 고른 후보 한 권
    record Candidate(String title, String author, String reason) {}
}
