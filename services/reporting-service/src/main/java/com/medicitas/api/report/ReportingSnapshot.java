package com.medicitas.api.report;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
public record ReportingSnapshot(LocalDate from, LocalDate to, Set<Long> specialtyIds, Set<Long> locationIds,
    List<ReportDtos.AppointmentFact> appointments, List<ReportDtos.SlotFact> slots) {}
