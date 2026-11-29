package com.chaekdami.reading.infrastructure;

import com.chaekdami.reading.domain.Book;
import com.chaekdami.reading.domain.Certification;
import com.chaekdami.reading.domain.CertificationStatus;
import com.chaekdami.reading.domain.ReadingRecord;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** 재사용 검사 대상 조회 (스펙 017). H2를 쓰므로 PostgreSQL 전용 동작은 확인하지 않는다. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:cert-duplicate;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.properties.hibernate.show_sql=false",
        "jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "MAIL_PASSWORD=test", "reading.ocr.provider=mock"})
class CertificationRepositoryTest {

    private static final Long USER_ID = 1L;
    private static final Long OTHER_ID = 2L;

    @Autowired
    private CertificationRepository certifications;
    @Autowired
    private ReadingRecordRepository records;
    @Autowired
    private BookRepository books;

    private ReadingRecord myRecord;
    private ReadingRecord otherRecord;
    private long nextSessionId = 1000L;

    @BeforeEach
    void setUp() {
        myRecord = records.save(ReadingRecord.start(books.save(book(USER_ID)), 1));
        otherRecord = records.save(ReadingRecord.start(books.save(book(OTHER_ID)), 1));
    }

    @AfterEach
    void tearDown() {
        certifications.deleteAll();
        records.deleteAll();
        books.deleteAll();
    }

    @Test
    void 세션에_연결된_내_통과_인증만_비교_대상이다() {
        Certification linked = save(myRecord, CertificationStatus.PASSED, true);
        save(myRecord, CertificationStatus.PASSED, false);   // 세션에 안 쓴 통과 인증 (R1.1)
        save(myRecord, CertificationStatus.FAILED, false);   // 실패 (R1.2)
        save(myRecord, CertificationStatus.UNVERIFIED, false); // 확인 불가 (R1.2)
        save(otherRecord, CertificationStatus.PASSED, true); // 남의 인증 (R1.5)

        List<Certification> found = certifications
                .findTop50ByUserIdAndStatusAndReadingSessionIdIsNotNullOrderByIdDesc(USER_ID, CertificationStatus.PASSED);

        assertThat(found).extracting(Certification::getId).containsExactly(linked.getId());
    }

    @Test
    void 세션에_연결된_인증_중_최근_50건만_가져온다() {
        Long oldest = save(myRecord, CertificationStatus.PASSED, true).getId();
        for (int i = 0; i < 50; i++) {
            save(myRecord, CertificationStatus.PASSED, true);
        }
        // 연결 안 된 인증이 많아도 연결된 인증 50건은 그대로 채워진다 (R1.4)
        for (int i = 0; i < 10; i++) {
            save(myRecord, CertificationStatus.PASSED, false);
        }

        List<Certification> found = certifications
                .findTop50ByUserIdAndStatusAndReadingSessionIdIsNotNullOrderByIdDesc(USER_ID, CertificationStatus.PASSED);

        assertThat(found).hasSize(50);
        assertThat(found).allMatch(c -> c.getReadingSessionId() != null);
        assertThat(found).extracting(Certification::getId).doesNotContain(oldest);
    }

    private Certification save(ReadingRecord record, CertificationStatus status, boolean linked) {
        Certification c = Certification.of(record, "글자", "글자", null, true, status, "", false);
        if (linked) {
            c.linkSession(nextSessionId++);
        }
        return certifications.save(c);
    }

    private static Book book(Long userId) {
        return new Book(userId, null, "테스트 책", "저자", null, null, null, null, null, 300);
    }
}
