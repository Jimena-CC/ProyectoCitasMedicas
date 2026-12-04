package com.medicitas.api.report;
import com.medicitas.api.appointment.AppointmentRepository;
import com.medicitas.api.catalog.SpecialtyRepository;
import com.medicitas.api.catalog.LocationRepository;
import com.medicitas.api.schedule.SlotRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.stream.Collectors;
import io.swagger.v3.oas.annotations.Hidden;
@RestController
@Hidden
@Profile("broker-publisher")
@RequestMapping("/internal/v1/reporting")
public class InternalReportingController {
    private final AppointmentRepository appointments;
    private final SlotRepository slots;
    private final SpecialtyRepository specialties;
    private final LocationRepository locations;
    public InternalReportingController(AppointmentRepository appointments,SlotRepository slots,SpecialtyRepository specialties,LocationRepository locations){
        this.appointments=appointments;this.slots=slots;this.specialties=specialties;this.locations=locations;
    }
    @GetMapping("/snapshot")
    @Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ)
    public ReportingSnapshot snapshot(@RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to){
        ReportService.validateRange(from,to);
        return new ReportingSnapshot(from,to,specialties.findAll().stream().map(s->s.getId()).collect(Collectors.toSet()),
            locations.findAll().stream().map(l->l.getId()).collect(Collectors.toSet()),
            appointments.findWithDetailBySlotDateBetween(from,to).stream().map(ReportDtos.AppointmentFact::from).toList(),
            slots.findWithDetailByRange(from,to).stream().map(ReportDtos.SlotFact::from).toList());
    }
}
