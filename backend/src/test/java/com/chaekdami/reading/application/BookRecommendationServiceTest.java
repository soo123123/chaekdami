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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BookRecommendationServiceTest {

    private static final Long USER_ID = 1L;

    @Mock
    private BookRepository bookRepository;
    @Mock
    private ReadingRecordRepository readingRecordRepository;
    @Mock
    private BookRecommender recommender;
    @Mock
    private Yes24Client yes24Client;

    private MutableClock clock;
    private BookRecommendationService service;

    // YES24 검색: 제목 → 결과 목록
    private final Map<String, List<GoodsItem>> yes24 = new java.util.HashMap<>();

    @BeforeEach
    void setUp() {
        clock = new MutableClock(Instant.parse("2026-11-29T00:00:00Z"));
        service = new BookRecommendationService(bookRepository, readingRecordRepository, recommender, yes24Client, clock);
        when(readingRecordRepository.findAllByUserId(USER_ID)).thenReturn(List.of());
        when(yes24Client.searchBooks(anyString(), eq("BOOK"), eq("RELATION"), eq(1), anyInt()))
                .thenAnswer(inv -> response(yes24.getOrDefault(inv.getArgument(0, String.class), List.of())));
    }

    @Test
    void 서재가_비어_있으면_AI를_부르지_않고_빈_목록() {
        when(bookRepository.findAllByUserIdOrderByIdDesc(USER_ID)).thenReturn(List.of());

        BookRecommendationResponse response = service.recommend(USER_ID);

        assertThat(response.items()).isEmpty();
        verify(recommender, never()).recommend(anyList());
    }

    @Test
    void 완독_읽는중_읽기전_순서로_AI에_보낸다() {
        Book notStarted = book(3L, "읽기 전 책", null, null);
        Book completed = book(2L, "완독한 책", null, null);
        Book reading = book(1L, "읽는 중 책", null, null);
        when(bookRepository.findAllByUserIdOrderByIdDesc(USER_ID)).thenReturn(List.of(notStarted, completed, reading));
        List<ReadingRecord> records = List.of(
                record(completed, 1, ReadingStatus.IN_PROGRESS),
                record(completed, 2, ReadingStatus.COMPLETED),   // 최근 회차의 상태를 씀
                record(reading, 1, ReadingStatus.IN_PROGRESS));
        when(readingRecordRepository.findAllByUserId(USER_ID)).thenReturn(records);
        when(recommender.recommend(anyList())).thenReturn(List.of());

        service.recommend(USER_ID);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<ShelfBook>> shelf = ArgumentCaptor.forClass(List.class);
        verify(recommender).recommend(shelf.capture());
        assertThat(shelf.getValue()).extracting(ShelfBook::title).containsExactly("완독한 책", "읽는 중 책", "읽기 전 책");
        assertThat(shelf.getValue()).extracting(ShelfBook::status)
                .containsExactly(ReadingStatus.COMPLETED, ReadingStatus.IN_PROGRESS, ReadingStatus.NOT_STARTED);
    }

    @Test
    void 서재_책은_최근_30권만_보낸다() {
        List<Book> books = new ArrayList<>();
        for (long id = 40; id >= 1; id--) {
            books.add(book(id, "책" + id, null, null));
        }
        when(bookRepository.findAllByUserIdOrderByIdDesc(USER_ID)).thenReturn(books);
        when(recommender.recommend(anyList())).thenReturn(List.of());

        service.recommend(USER_ID);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<ShelfBook>> shelf = ArgumentCaptor.forClass(List.class);
        verify(recommender).recommend(shelf.capture());
        assertThat(shelf.getValue()).hasSize(30);
        assertThat(shelf.getValue().get(0).title()).isEqualTo("책40");
    }

    @Test
    void YES24에_없는_후보와_서재에_있는_책은_빼고_3권까지() {
        when(bookRepository.findAllByUserIdOrderByIdDesc(USER_ID)).thenReturn(List.of(
                book(1L, "이미 있는 책", 100L, "9780000000100"),
                book(2L, "수동 등록 책", null, null)));
        when(recommender.recommend(anyList())).thenReturn(List.of(
                new Candidate("지어낸 책", "없는 저자", "이유0"),
                new Candidate("이미 있는 책", null, "이유1"),
                new Candidate("수동 등록 책", null, "이유2"),
                new Candidate("아몬드", "손원평", "이유3"),
                new Candidate("데미안", "헤르만 헤세", "이유4"),
                new Candidate("아몬드", "손원평", "같은 책 또"),
                new Candidate("어린 왕자", "생텍쥐페리", "이유5"),
                new Candidate("채식주의자", "한강", "이유6")));
        yes24.put("이미 있는 책", List.of(item(100L, "이미 있는 책", "누군가 저", "9780000000100")));
        yes24.put("수동 등록 책", List.of(item(200L, "수동 등록 책", "누군가 저", "9780000000200")));
        yes24.put("아몬드", List.of(item(1L, "아몬드", "손원평 저", "9780000000001")));
        yes24.put("데미안", List.of(
                item(9L, "데미안 세트", "헤르만 헤세 저", ""),                  // ISBN 없는 세트는 건너뜀
                item(2L, "데미안", "헤르만 헤세 저/전영애 역", "9780000000002")));
        yes24.put("어린 왕자", List.of(item(3L, "어린 왕자 (양장)", "앙투안 드 생텍쥐페리 저", "9780000000003")));
        yes24.put("채식주의자", List.of(item(4L, "채식주의자", "한강 저", "9780000000004")));

        BookRecommendationResponse response = service.recommend(USER_ID);

        assertThat(response.items()).extracting(BookRecommendationResponse.Item::itemId).containsExactly(1L, 2L, 3L);
        assertThat(response.items().get(0).reason()).isEqualTo("이유3");
        assertThat(response.items().get(0).publishedDate()).isEqualTo("2020-03-20");
        verify(yes24Client, never()).searchBooks(eq("채식주의자"), anyString(), anyString(), anyInt(), anyInt());
    }

    @Test
    void 제목이_일부만_같고_저자가_다르면_같은_책으로_보지_않는다() {
        when(bookRepository.findAllByUserIdOrderByIdDesc(USER_ID)).thenReturn(List.of(book(1L, "내 책", null, null)));
        when(recommender.recommend(anyList())).thenReturn(List.of(new Candidate("봄", "김작가", "이유")));
        yes24.put("봄", List.of(item(5L, "봄날의 산책 (개정판)", "박다른 저", "9780000000005")));

        assertThat(service.recommend(USER_ID).items()).isEmpty();
    }

    @Test
    void 제목이_완전히_같으면_AI가_저자를_틀려도_추천한다() {
        when(bookRepository.findAllByUserIdOrderByIdDesc(USER_ID)).thenReturn(List.of(book(1L, "Why? 와이 똥", null, null)));
        when(recommender.recommend(anyList())).thenReturn(List.of(new Candidate("Why? 와이 질병", "시공사", "이유")));
        yes24.put("Why? 와이 질병", List.of(item(6L, "Why? 와이 질병", "이지양 글/이항선 그림", "9780000000006")));

        assertThat(service.recommend(USER_ID).items()).extracting(BookRecommendationResponse.Item::itemId).containsExactly(6L);
    }

    @Test
    void AI가_실패하거나_YES24가_실패하면_빈_목록() {
        when(bookRepository.findAllByUserIdOrderByIdDesc(USER_ID)).thenReturn(List.of(book(1L, "내 책", null, null)));
        when(recommender.recommend(anyList())).thenThrow(new IllegalStateException("AI 오류"));

        assertThat(service.recommend(USER_ID).items()).isEmpty();

        clock.advance(BookRecommendationService.EMPTY_TTL);
        doReturn(List.of(new Candidate("아몬드", "손원평", "이유"))).when(recommender).recommend(anyList());
        doThrow(new IllegalStateException("YES24 오류"))
                .when(yes24Client).searchBooks(anyString(), anyString(), anyString(), anyInt(), anyInt());

        assertThat(service.recommend(USER_ID).items()).isEmpty();
    }

    @Test
    void 서재가_그대로면_하루_동안_다시_부르지_않고_책이_바뀌면_새로_추천() {
        List<Book> shelf = new ArrayList<>(List.of(book(1L, "내 책", null, null)));
        when(bookRepository.findAllByUserIdOrderByIdDesc(USER_ID)).thenAnswer(inv -> List.copyOf(shelf));
        when(recommender.recommend(anyList())).thenReturn(List.of(new Candidate("아몬드", "손원평", "이유")));
        yes24.put("아몬드", List.of(item(1L, "아몬드", "손원평 저", "9780000000001")));

        service.recommend(USER_ID);
        clock.advance(Duration.ofHours(23));
        BookRecommendationResponse cached = service.recommend(USER_ID);
        verify(recommender, times(1)).recommend(anyList());
        assertThat(cached.items()).hasSize(1);

        clock.advance(Duration.ofHours(2));   // 24시간 지남
        service.recommend(USER_ID);
        verify(recommender, times(2)).recommend(anyList());

        shelf.add(0, book(2L, "새로 등록한 책", null, null));   // 서재가 바뀜
        service.recommend(USER_ID);
        verify(recommender, times(3)).recommend(anyList());
    }

    @Test
    void 빈_결과는_10분만_보관한다() {
        when(bookRepository.findAllByUserIdOrderByIdDesc(USER_ID)).thenReturn(List.of(book(1L, "내 책", null, null)));
        when(recommender.recommend(anyList())).thenReturn(List.of());

        service.recommend(USER_ID);
        clock.advance(Duration.ofMinutes(9));
        service.recommend(USER_ID);
        verify(recommender, times(1)).recommend(anyList());

        clock.advance(Duration.ofMinutes(2));
        service.recommend(USER_ID);
        verify(recommender, times(2)).recommend(anyList());
    }

    @Test
    void 저자_맞춰_보기() {
        assertThat(BookRecommendationService.authorMatches("생텍쥐페리", "앙투안 드 생텍쥐페리 저/황현산 역")).isTrue();
        assertThat(BookRecommendationService.authorMatches("Matt Haig", "매트 헤이그 저")).isFalse();
        assertThat(BookRecommendationService.authorMatches(null, "누구든")).isTrue();
        assertThat(BookRecommendationService.authorMatches("손원평", null)).isTrue();   // YES24에 저자가 없으면 제목만으로
    }

    private Book book(Long id, String title, Long itemId, String isbn) {
        Book book = new Book(USER_ID, itemId, title, "저자", isbn, null, null, null, null, 300);
        ReflectionTestUtils.setField(book, "id", id);
        return book;
    }

    private ReadingRecord record(Book book, int round, ReadingStatus status) {
        ReadingRecord record = mock(ReadingRecord.class);
        when(record.getBook()).thenReturn(book);
        when(record.getRound()).thenReturn(round);
        when(record.getStatus()).thenReturn(status);
        return record;
    }

    private static GoodsItem item(Long itemId, String title, String author, String isbn) {
        return new GoodsItem(itemId, title, author, "출판사", isbn, "20200320", "https://cover/" + itemId, null, null);
    }

    private static Yes24ItemListResponse response(List<GoodsItem> items) {
        return new Yes24ItemListResponse(new Yes24ItemListResponse.PagedData(items, 1, items.size(), items.size()));
    }

    private static final class MutableClock extends Clock {
        private Instant now;

        MutableClock(Instant now) {
            this.now = now;
        }

        void advance(Duration d) {
            now = now.plus(d);
        }

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
