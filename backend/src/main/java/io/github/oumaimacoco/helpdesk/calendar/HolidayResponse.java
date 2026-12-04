package io.github.oumaimacoco.helpdesk.calendar;

import java.time.LocalDate;

public record HolidayResponse(Long id, LocalDate date, String name) {

    static HolidayResponse from(PublicHoliday holiday) {
        return new HolidayResponse(holiday.getId(), holiday.getHolidayDate(), holiday.getName());
    }
}