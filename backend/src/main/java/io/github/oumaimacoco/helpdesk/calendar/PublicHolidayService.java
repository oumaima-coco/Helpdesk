package io.github.oumaimacoco.helpdesk.calendar;

import io.github.oumaimacoco.helpdesk.common.BusinessRuleException;
import io.github.oumaimacoco.helpdesk.common.NotFoundException;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PublicHolidayService {

    private final PublicHolidayRepository holidays;

    public PublicHolidayService(PublicHolidayRepository holidays) {
        this.holidays = holidays;
    }

    @Transactional(readOnly = true)
    public List<HolidayResponse> list() {
        return holidays.findAllByOrderByHolidayDateAsc().stream()
                .map(HolidayResponse::from)
                .toList();
    }

    @Transactional
    public HolidayResponse create(CreateHolidayRequest request) {
        LocalDate date = request.date();
        if (WorkingCalendar.isFixedHoliday(date)) {
            throw new BusinessRuleException(date + " is already a fixed public holiday");
        }
        if (holidays.existsByHolidayDate(date)) {
            throw new BusinessRuleException("A holiday already exists on " + date);
        }
        return HolidayResponse.from(holidays.save(new PublicHoliday(date, request.name().strip())));
    }

    @Transactional
    public void delete(Long id) {
        PublicHoliday holiday = holidays.findById(id)
                .orElseThrow(() -> new NotFoundException("Holiday " + id + " not found"));
        holidays.delete(holiday);
    }
}