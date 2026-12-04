package io.github.oumaimacoco.helpdesk.calendar;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/holidays")
@PreAuthorize("hasRole('ADMIN')")
public class PublicHolidayController {

    private final PublicHolidayService holidays;

    public PublicHolidayController(PublicHolidayService holidays) {
        this.holidays = holidays;
    }

    @GetMapping
    public List<HolidayResponse> list() {
        return holidays.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public HolidayResponse create(@Valid @RequestBody CreateHolidayRequest request) {
        return holidays.create(request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        holidays.delete(id);
    }
}