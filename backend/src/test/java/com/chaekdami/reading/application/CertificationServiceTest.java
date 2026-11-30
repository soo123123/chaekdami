package com.chaekdami.reading.application;

import com.chaekdami.reading.domain.Book;
import com.chaekdami.reading.domain.Certification;
import com.chaekdami.reading.domain.CertificationStatus;
import com.chaekdami.reading.domain.ReadingRecord;
import com.chaekdami.reading.infrastructure.CertificationRepository;
import com.chaekdami.reading.infrastructure.ReadingRecordRepository;
import com.chaekdami.reading.infrastructure.ai.PageExtraction;
import com.chaekdami.reading.infrastructure.ai.PageTextExtractor;
import com.chaekdami.reading.presentation.dto.response.CertificationResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.support.TransactionOperations;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 사진 재사용 검사 대상 (스펙 017). 어떤 인증을 고르는지는 CertificationRepositoryTest에서 H2로 확인한다. */
@ExtendWith(MockitoExtension.class)
class CertificationServiceTest {

    private static final Long USER_ID = 1L;
    private static final Long RECORD_ID = 10L;
    private static final String PAGE_TEXT = "새는 알에서 나오려고 투쟁한다. 알은 세계이다. 태어나려는 자는 하나의 세계를 깨뜨려야 한다.";
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0};

    @Mock
    private ReadingRecordRepository readingRecordRepository;
    @Mock
    private CertificationRepository certificationRepository;
    @Mock
    private PageTextExtractor pageTextExtractor;

    private CertificationService service;

    private final ReadingRecord record = ReadingRecord.start(
            new Book(USER_ID, null, "테스트 책", "저자", null, null, null, null, null, 300), 1);

    @BeforeEach
    void setUp() {
        service = new CertificationService(readingRecordRepository, certificationRepository, pageTextExtractor,
                new CertificationVerifier(), TransactionOperations.withoutTransaction());
        when(readingRecordRepository.findByIdAndUserId(RECORD_ID, USER_ID)).thenReturn(Optional.of(record));
        when(pageTextExtractor.extract(any(), anyString())).thenReturn(new PageExtraction(PAGE_TEXT, null, true));
        when(certificationRepository.save(any(Certification.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void 세션에_쓴_인증이_없으면_같은_페이지를_다시_붙여도_통과() {
        // 세션에 안 쓴 통과 인증·실패·확인 불가는 조회 조건에서 빠진다 (R1.1, R1.2)
        when(certificationRepository.findTop50ByUserIdAndStatusAndReadingSessionIdIsNotNullOrderByIdDesc(
                USER_ID, CertificationStatus.PASSED)).thenReturn(List.of());

        CertificationResponse response = certify();

        assertThat(response.status()).isEqualTo(CertificationStatus.PASSED);
        verify(certificationRepository).findTop50ByUserIdAndStatusAndReadingSessionIdIsNotNullOrderByIdDesc(
                USER_ID, CertificationStatus.PASSED);
    }

    @Test
    void 세션에_쓴_인증과_같은_페이지면_재사용으로_실패() {
        Certification linked = Certification.of(record, PAGE_TEXT, CertificationVerifier.normalize(PAGE_TEXT),
                null, true, CertificationStatus.PASSED, "", false);
        linked.linkSession(500L);
        when(certificationRepository.findTop50ByUserIdAndStatusAndReadingSessionIdIsNotNullOrderByIdDesc(
                USER_ID, CertificationStatus.PASSED)).thenReturn(List.of(linked));

        CertificationResponse response = certify();

        assertThat(response.status()).isEqualTo(CertificationStatus.FAILED); // R1.3
    }

    private CertificationResponse certify() {
        MockMultipartFile image = new MockMultipartFile("image", "page.jpg", "image/jpeg", JPEG);
        return service.certify(USER_ID, RECORD_ID, image, null, null, null);
    }
}
