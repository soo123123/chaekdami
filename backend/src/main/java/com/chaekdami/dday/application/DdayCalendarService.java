package com.chaekdami.dday.application;

import com.chaekdami.dday.domain.DdayRecord;
import com.chaekdami.dday.domain.DdayRecordStatus;
import com.chaekdami.dday.infrastructure.DdayRecordRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * D-day 달력 기록. 달력은 서버만 쓴다: 독서 완료 보상의 "읽음", 방어권 자동 차감의 "방어".
 * reward 는 port(DdayCalendar)로 이 클래스를 부른다. 이 클래스는 reward 를 부르지 않는다. (TODO-19)
 */
@Service
@RequiredArgsConstructor
public class DdayCalendarService {

    private final DdayRecordRepository ddayRecordRepository;

    @Transactional(readOnly = true)
    public List<DdayRecord> findAll(Long userId) {
        return ddayRecordRepository.findAllByUserIdOrderByRecordDateAsc(userId);
    }

    @Transactional(readOnly = true)
    public boolean isProtected(Long userId, LocalDate date) {
        return ddayRecordRepository.findByUserIdAndRecordDate(userId, date)
                .map(record -> record.getStatus() == DdayRecordStatus.PROTECTED)
                .orElse(false);
    }

    @Transactional
    public void markProtected(Long userId, LocalDate date) {
        ddayRecordRepository.save(DdayRecord.create(userId, date, DdayRecordStatus.PROTECTED));
    }

    /**
     * readDate 날짜를 읽은 날로 기록한다. 독서 완료 보상이 세션 종료 날짜로 호출해,
     * 완료 화면이 자정을 넘겨 열려도 독서한 날에 기록된다.
     */
    @Transactional
    public void markRead(Long userId, LocalDate readDate) {
        DdayRecord record = ddayRecordRepository.findByUserIdAndRecordDate(userId, readDate).orElse(null);
        if (record == null) {
            ddayRecordRepository.save(DdayRecord.create(userId, readDate, DdayRecordStatus.READ));
            return;
        }
        if (record.getStatus() != DdayRecordStatus.READ) {
            record.changeStatus(DdayRecordStatus.READ);
        }
    }
}
