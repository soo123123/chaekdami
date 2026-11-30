package com.chaekdami.reading.application;

import com.chaekdami.reading.domain.Book;
import com.chaekdami.reading.domain.ReadingRecord;
import com.chaekdami.reading.domain.ReadingStatus;
import com.chaekdami.reading.infrastructure.BookRepository;
import com.chaekdami.reading.infrastructure.ReadingRecordRepository;
import com.chaekdami.reading.infrastructure.ai.BookRecommender;
import com.chaekdami.reading.infrastructure.ai.BookRecommender.Candidate;
import com.chaekdami.reading.infrastructure.ai.BookRecommender.ShelfBook;
import com.chaekdami.reading.infrastructure.yes24.Yes24Client;
import com.chaekdami.reading.infrastructure.yes24.dto.Yes24ItemListResponse;
import com.chaekdami.reading.infrastructure.yes24.dto.Yes24ItemListResponse.GoodsItem;
import com.chaekdami.reading.presentation.dto.response.BookRecommendationResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

// 내 서재를 바탕으로 다음에 읽을 책 최대 3권 추천 (스펙 020)
// 1. 서재 읽기 → 2. 캐시 확인 → 3. AI 후보 → 4. YES24에서 실제 책과 맞춰 보기 → 5. 3권까지 응답
// - 이 클래스에는 트랜잭션을 걸지 않는다. 서재 조회는 저장소 호출마다 짧게 끝나고, AI·YES24 호출 동안 DB 연결을 쥐지 않는다
// - 어디서 실패해도 오류 대신 빈 목록 (검색 화면을 막지 않음)
@Slf4j
@Service
public class BookRecommendationService {

    static final int MAX_RESULTS = 3;
    static final int MAX_SHELF_BOOKS = 30;                    // AI에 보내는 서재 책 수 (최근 등록 순)
    static final int SEARCH_PAGE_SIZE = 5;                    // 후보 한 권당 YES24 검색 결과 수
    static final Duration HIT_TTL = Duration.ofHours(24);     // 추천이 있으면 하루 보관
    static final Duration EMPTY_TTL = Duration.ofMinutes(10); // 빈 결과(실패 포함)는 짧게 보관해 AI를 계속 부르지 않음
    static final int MAX_CACHE_USERS = 10_000;

    // 다 읽은 책 → 읽는 중 → 읽기 전 순서로 AI에 보냄
    private static final Map<ReadingStatus, Integer> STATUS_ORDER = Map.of(
            ReadingStatus.COMPLETED, 0, ReadingStatus.IN_PROGRESS, 1, ReadingStatus.NOT_STARTED, 2);

    private final BookRepository bookRepository;
    private final ReadingRecordRepository readingRecordRepository;
    private final BookRecommender recommender;
    private final Yes24Client yes24Client;
    private final Clock clock;
    private final Map<Long, CacheEntry> cache = new ConcurrentHashMap<>();

    @Autowired
    public BookRecommendationService(BookRepository bookRepository, ReadingRecordRepository readingRecordRepository,
                                     BookRecommender recommender, Yes24Client yes24Client) {
        this(bookRepository, readingRecordRepository, recommender, yes24Client, Clock.systemUTC());
    }

    BookRecommendationService(BookRepository bookRepository, ReadingRecordRepository readingRecordRepository,
                              BookRecommender recommender, Yes24Client yes24Client, Clock clock) {
        this.bookRepository = bookRepository;
        this.readingRecordRepository = readingRecordRepository;
        this.recommender = recommender;
        this.yes24Client = yes24Client;
        this.clock = clock;
    }

    public BookRecommendationResponse recommend(Long userId) {
        List<Book> books = bookRepository.findAllByUserIdOrderByIdDesc(userId);
        if (books.isEmpty()) {
            return BookRecommendationResponse.empty();
        }

        // 서재 지문: 책을 등록·삭제하면 바뀌어 새로 추천함
        String fingerprint = books.stream().map(Book::getId).sorted().map(String::valueOf)
                .collect(Collectors.joining(","));
        Instant now = clock.instant();
        CacheEntry cached = cache.get(userId);
        if (cached != null && cached.fingerprint().equals(fingerprint) && now.isBefore(cached.expiresAt())) {
            return new BookRecommendationResponse(cached.items());
        }

        List<Candidate> candidates;
        try {
            candidates = recommender.recommend(shelf(userId, books));
        } catch (Exception e) {
            log.warn("책 추천 후보 받기 실패: {}", e.getMessage());
            candidates = List.of();
        }
        List<BookRecommendationResponse.Item> items = findBooks(candidates, books);
        remember(userId, new CacheEntry(fingerprint, items, now.plus(items.isEmpty() ? EMPTY_TTL : HIT_TTL)));
        return new BookRecommendationResponse(items);
    }

    // 최근 등록 30권을 읽기 상태와 함께. 같은 책은 가장 최근 회차의 상태를 씀
    private List<ShelfBook> shelf(Long userId, List<Book> books) {
        Map<Long, ReadingRecord> latest = new HashMap<>();
        for (ReadingRecord record : readingRecordRepository.findAllByUserId(userId)) {
            latest.merge(record.getBook().getId(), record, (a, b) -> a.getRound() >= b.getRound() ? a : b);
        }
        return books.stream()
                .limit(MAX_SHELF_BOOKS)
                .map(book -> {
                    ReadingRecord record = latest.get(book.getId());
                    ReadingStatus status = record == null || record.getStatus() == null
                            ? ReadingStatus.NOT_STARTED : record.getStatus();
                    return new ShelfBook(book.getTitle(), book.getAuthor(), status);
                })
                .sorted(Comparator.comparing(b -> STATUS_ORDER.get(b.status())))   // 같은 상태 안에서는 최근 순 유지
                .toList();
    }

    // 후보를 YES24에서 찾아 실제 책만, 서재에 있는 책·중복은 빼고 3권까지
    private List<BookRecommendationResponse.Item> findBooks(List<Candidate> candidates, List<Book> books) {
        Set<Long> ownedItemIds = new HashSet<>();
        Set<String> ownedIsbns = new HashSet<>();
        Set<String> ownedTitles = new HashSet<>();
        for (Book book : books) {
            if (book.getItemId() != null) {
                ownedItemIds.add(book.getItemId());
            }
            if (book.getIsbn() != null && !book.getIsbn().isBlank()) {
                ownedIsbns.add(book.getIsbn());
            }
            ownedTitles.add(normalize(book.getTitle()));
        }

        List<BookRecommendationResponse.Item> result = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        for (Candidate candidate : candidates) {
            if (result.size() == MAX_RESULTS) {
                break;
            }
            GoodsItem item = search(candidate, skipped);
            if (item == null) {
                continue;
            }
            if (ownedItemIds.contains(item.itemId())
                    || ownedIsbns.contains(item.isbn13())
                    || ownedTitles.contains(normalize(item.title()))) {
                skipped.add(candidate.title() + "(서재에 있음·중복)");
                continue;
            }
            ownedItemIds.add(item.itemId());   // 같은 책이 두 번 나오지 않게
            ownedIsbns.add(item.isbn13());
            result.add(new BookRecommendationResponse.Item(item.itemId(), item.isbn13(), item.title(), item.author(),
                    item.publisher(), formatDate(item.publishDate()), item.cover(), candidate.reason()));
        }
        log.info("책 추천 YES24 확인: 후보 {}권 → 추천 {}권, 뺀 후보 {}", candidates.size(), result.size(), skipped);
        return List.copyOf(result);
    }

    // 후보 제목으로 검색해 제목이 같거나, 비슷하고 저자도 맞는 첫 책. 없거나 YES24 호출이 실패하면 null
    private GoodsItem search(Candidate candidate, List<String> skipped) {
        String title = normalize(candidate.title());
        if (title.length() < 2) {
            skipped.add(candidate.title() + "(제목 너무 짧음)");
            return null;
        }
        Yes24ItemListResponse response;
        try {
            response = yes24Client.searchBooks(candidate.title(), "BOOK", "RELATION", 1, SEARCH_PAGE_SIZE);
        } catch (Exception e) {
            log.warn("추천 후보 YES24 확인 실패 ({}): {}", candidate.title(), e.getMessage());
            skipped.add(candidate.title() + "(YES24 오류)");
            return null;
        }
        if (response == null || response.data() == null || response.data().items() == null
                || response.data().items().isEmpty()) {
            skipped.add(candidate.title() + "(YES24 검색 결과 없음)");
            return null;
        }
        for (GoodsItem item : response.data().items()) {
            if (item.itemId() == null || item.isbn13() == null || item.isbn13().isBlank()) {
                continue;   // 세트 상품 등 ISBN 없는 상품은 등록할 수 없음
            }
            String found = normalize(item.title());
            if (found.isEmpty()) {
                continue;
            }
            // 제목이 완전히 같으면 저자는 보지 않음 (LLM이 저자를 자주 틀림). 일부만 같으면(부제·판형) 저자도 확인
            boolean sameTitle = found.equals(title);
            boolean similarTitle = found.contains(title) || title.contains(found);
            if (sameTitle || (similarTitle && authorMatches(candidate.author(), item.author()))) {
                return item;
            }
        }
        GoodsItem first = response.data().items().get(0);
        skipped.add(candidate.title() + "/" + candidate.author() + "(안 맞음, YES24 첫 결과: "
                + first.title() + "/" + first.author() + ")");
        return null;
    }

    // 후보 저자의 이름 조각(2글자 이상) 중 하나라도 YES24 저자에 있으면 같은 책으로 봄. 어느 한쪽에 저자가 없으면 통과
    static boolean authorMatches(String candidateAuthor, String yes24Author) {
        String found = normalize(yes24Author);
        if (candidateAuthor == null || candidateAuthor.isBlank() || found.isEmpty()) {
            return true;   // 어느 한쪽에 저자가 없으면 제목만으로 판단
        }
        for (String part : candidateAuthor.split("[\\s,·/]+")) {
            String p = normalize(part);
            if (p.length() >= 2 && found.contains(p)) {
                return true;
            }
        }
        return false;
    }

    // 비교용: 글자·숫자만 남기고 소문자로
    static String normalize(String s) {
        if (s == null) {
            return "";
        }
        return s.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]", "");
    }

    // "20190226" -> "2019-02-26" (검색 결과와 같은 형태)
    private static String formatDate(String yyyyMMdd) {
        if (yyyyMMdd == null || yyyyMMdd.length() != 8) {
            return yyyyMMdd;
        }
        return yyyyMMdd.substring(0, 4) + "-" + yyyyMMdd.substring(4, 6) + "-" + yyyyMMdd.substring(6, 8);
    }

    private void remember(Long userId, CacheEntry entry) {
        if (cache.size() >= MAX_CACHE_USERS) {
            Instant now = clock.instant();
            cache.values().removeIf(e -> !now.isBefore(e.expiresAt()));
            if (cache.size() >= MAX_CACHE_USERS) {
                cache.clear();
            }
        }
        cache.put(userId, entry);
    }

    private record CacheEntry(String fingerprint, List<BookRecommendationResponse.Item> items, Instant expiresAt) {}
}
