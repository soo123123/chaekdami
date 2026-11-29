package com.chaekdami.reading.infrastructure.ai;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;

// 개발용 가짜 추천기 (reading.recommend.provider=mock, 기본값). 서재와 상관없이 고정 후보 6권
// 실제 책인지 확인(YES24)과 서재 책 제외는 서비스가 똑같이 한다
@Component
@ConditionalOnProperty(name = "reading.recommend.provider", havingValue = "mock", matchIfMissing = true)
public class MockBookRecommender implements BookRecommender {

    private static final List<Candidate> CANDIDATES = List.of(
            new Candidate("아몬드", "손원평", "감정을 배워 가는 성장 이야기를 좋아한다면"),
            new Candidate("불편한 편의점", "김호연", "따뜻한 일상 이야기를 좋아한다면"),
            new Candidate("데미안", "헤르만 헤세", "자신을 찾아가는 고전을 읽어 보고 싶다면"),
            new Candidate("달러구트 꿈 백화점", "이미예", "가볍게 읽히는 판타지를 원한다면"),
            new Candidate("어린 왕자", "생텍쥐페리", "짧지만 오래 남는 책을 원한다면"),
            new Candidate("미드나잇 라이브러리", "매트 헤이그", "인생의 선택을 돌아보는 소설을 원한다면")
    );

    @Override
    public List<Candidate> recommend(List<ShelfBook> shelf) {
        return CANDIDATES;
    }
}
