package com.chaekdami.dday.application;

import com.chaekdami.dday.domain.DdayRecord;
import com.chaekdami.dday.domain.DdayRecordStatus;
import com.chaekdami.dday.infrastructure.DdayRecordRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DdayCalendarServiceTest {

    private static final Long USER_ID = 1L;
    private static final LocalDate DAY = LocalDate.of(2026, 11, 30);

    @Mock
    private DdayRecordRepository ddayRecordRepository;
    @InjectMocks
    private DdayCalendarService ddayCalendarService;

    @Test
    void 기록이_없는_날을_읽음으로_새로_기록한다() {
        when(ddayRecordRepository.findByUserIdAndRecordDate(USER_ID, DAY)).thenReturn(Optional.empty());

        ddayCalendarService.markRead(USER_ID, DAY);

        ArgumentCaptor<DdayRecord> saved = ArgumentCaptor.forClass(DdayRecord.class);
        verify(ddayRecordRepository).save(saved.capture());
        assertThat(saved.getValue().getStatus()).isEqualTo(DdayRecordStatus.READ);
        assertThat(saved.getValue().getRecordDate()).isEqualTo(DAY);
    }

    @Test
    void 방어로_막힌_날은_읽음으로_바꾼다() {
        DdayRecord record = DdayRecord.create(USER_ID, DAY, DdayRecordStatus.PROTECTED);
        when(ddayRecordRepository.findByUserIdAndRecordDate(USER_ID, DAY)).thenReturn(Optional.of(record));

        ddayCalendarService.markRead(USER_ID, DAY);

        assertThat(record.getStatus()).isEqualTo(DdayRecordStatus.READ);
        verify(ddayRecordRepository, never()).save(any());
    }

    @Test
    void 방어로_기록된_날만_방어로_본다() {
        when(ddayRecordRepository.findByUserIdAndRecordDate(USER_ID, DAY))
                .thenReturn(Optional.of(DdayRecord.create(USER_ID, DAY, DdayRecordStatus.PROTECTED)));
        when(ddayRecordRepository.findByUserIdAndRecordDate(USER_ID, DAY.minusDays(1)))
                .thenReturn(Optional.of(DdayRecord.create(USER_ID, DAY.minusDays(1), DdayRecordStatus.READ)));
        when(ddayRecordRepository.findByUserIdAndRecordDate(USER_ID, DAY.minusDays(2))).thenReturn(Optional.empty());

        assertThat(ddayCalendarService.isProtected(USER_ID, DAY)).isTrue();
        assertThat(ddayCalendarService.isProtected(USER_ID, DAY.minusDays(1))).isFalse();
        assertThat(ddayCalendarService.isProtected(USER_ID, DAY.minusDays(2))).isFalse();
    }
}
