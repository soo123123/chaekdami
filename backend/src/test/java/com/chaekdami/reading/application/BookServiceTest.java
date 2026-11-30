package com.chaekdami.reading.application;

import com.chaekdami.reading.application.port.BookActivityCleaner;
import com.chaekdami.reading.domain.Book;
import com.chaekdami.reading.infrastructure.BookRepository;
import com.chaekdami.reading.infrastructure.CertificationRepository;
import com.chaekdami.reading.infrastructure.ReadingRecordRepository;
import com.chaekdami.reading.infrastructure.ReadingSessionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.chaekdami.reading.domain.ReadingRecord;
import com.chaekdami.reading.presentation.dto.request.CreateBookRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {

    private static final Long USER_ID = 1L;
    private static final Long BOOK_ID = 10L;

    @Mock
    private BookRepository bookRepository;
    @Mock
    private ReadingRecordRepository readingRecordRepository;
    @Mock
    private ReadingSessionRepository readingSessionRepository;
    @Mock
    private CertificationRepository certificationRepository;
    @Mock
    private BookActivityCleaner bookActivityCleaner;
    @InjectMocks
    private BookService service;

    private final Book book = new Book(USER_ID, null, "테스트 책", "저자", null, null, null, null, null, 300);

    @Test
    void 책을_지우면_독후활동_인증_세션_기록_책_순서로_지운다() {
        when(bookRepository.findByIdAndUserId(BOOK_ID, USER_ID)).thenReturn(Optional.of(book));

        service.deleteBook(USER_ID, BOOK_ID);

        InOrder order = inOrder(bookActivityCleaner, certificationRepository, readingSessionRepository,
                readingRecordRepository, bookRepository);
        order.verify(bookActivityCleaner).deleteAllOfBook(BOOK_ID);
        order.verify(certificationRepository).deleteAllByReadingRecordBookId(BOOK_ID);
        order.verify(readingSessionRepository).deleteAllByReadingRecordBookId(BOOK_ID);
        order.verify(readingRecordRepository).deleteAllByBookId(BOOK_ID);
        order.verify(bookRepository).delete(book);
    }

    @Test
    void 독후활동_정리가_실패하면_예외가_나가고_이후_삭제를_하지_않는다() {
        when(bookRepository.findByIdAndUserId(BOOK_ID, USER_ID)).thenReturn(Optional.of(book));
        doThrow(new IllegalStateException("정리 실패")).when(bookActivityCleaner).deleteAllOfBook(BOOK_ID);

        assertThatThrownBy(() -> service.deleteBook(USER_ID, BOOK_ID)).isInstanceOf(IllegalStateException.class);

        verify(certificationRepository, never()).deleteAllByReadingRecordBookId(anyLong());
        verify(bookRepository, never()).delete(any());
        // 실제 DB에서는 @Transactional로 이미 지운 독후활동도 롤백된다
    }

    @Test
    void 내_책이_아니면_404이고_아무것도_지우지_않는다() {
        when(bookRepository.findByIdAndUserId(BOOK_ID, USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteBook(USER_ID, BOOK_ID)).isInstanceOf(ResponseStatusException.class);

        verify(bookActivityCleaner, never()).deleteAllOfBook(anyLong());
    }

    @Test
    void 같은_YES24_책_유니크_제약에_걸리면_409() {
        when(bookRepository.saveAndFlush(any(Book.class))).thenThrow(new DataIntegrityViolationException(
                "could not execute statement",
                new RuntimeException("duplicate key value violates unique constraint \"" + Book.ITEM_UNIQUE_CONSTRAINT + "\"")));

        assertThatThrownBy(() -> service.createBook(USER_ID, request("테스트 책", 123L)))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> {
                    assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(((ResponseStatusException) e).getReason()).isEqualTo("이미 서재에 있는 책입니다.");
                });
    }

    @Test
    void 중복이_아닌_무결성_오류는_중복으로_바꾸지_않는다() {
        DataIntegrityViolationException other = new DataIntegrityViolationException(
                "could not execute statement", new RuntimeException("value too long for type character varying(255)"));
        when(bookRepository.saveAndFlush(any(Book.class))).thenThrow(other);

        assertThatThrownBy(() -> service.createBook(USER_ID, request("테스트 책", null))).isSameAs(other);
        verify(readingRecordRepository, never()).save(any(ReadingRecord.class));
    }

    @Test
    void 글자_수가_255자를_넘으면_저장_전에_400() {
        assertThatThrownBy(() -> service.createBook(USER_ID, request("가".repeat(256), null)))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> {
                    assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(((ResponseStatusException) e).getReason()).isEqualTo("제목은 255자 이하여야 합니다.");
                });
        verify(bookRepository, never()).saveAndFlush(any(Book.class));
    }

    @Test
    void 제목은_앞뒤_공백을_뺀_길이로_검사한다() {
        when(bookRepository.saveAndFlush(any(Book.class))).thenAnswer(inv -> inv.getArgument(0));
        when(readingRecordRepository.save(any(ReadingRecord.class))).thenAnswer(inv -> inv.getArgument(0));

        service.createBook(USER_ID, request("  " + "가".repeat(255) + "  ", null));

        verify(bookRepository).saveAndFlush(any(Book.class));
    }

    private static CreateBookRequest request(String title, Long itemId) {
        return new CreateBookRequest(itemId, title, "저자", null, null, null, null, null, 300);
    }
}
