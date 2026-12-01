package com.medicitas.api.report;

import com.medicitas.api.common.BusinessException;
import com.medicitas.api.report.ReportDtos.AppointmentsReport;
import com.medicitas.api.report.ReportDtos.CsvFile;
import com.medicitas.api.report.ReportDtos.NoShowRateReport;
import com.medicitas.api.report.ReportDtos.OccupancyReport;
import com.medicitas.api.report.ReportDtos.XlsxFile;
import org.apache.commons.lang3.StringUtils;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Locale;

/**
 * Reportes del administrador (CU-025 a CU-027, RF-24 a RF-26). Solo rol {@code ADMIN}.
 */
@RestController
@RequestMapping("/api/v1/admin/reports")
public class ReportController {

    /** Tipo de contenido de la exportación: CSV en UTF-8. */
    static final MediaType TEXT_CSV = new MediaType("text", "csv", StandardCharsets.UTF_8);

    /** Tipo de contenido de la exportación a Excel ({@code .xlsx}). */
    static final MediaType APPLICATION_XLSX =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final ReportService reportService;
    private final ReportingDataProvider data;

    public ReportController(ReportService reportService, ReportingDataProvider data) {
        this.reportService = reportService;
        this.data = data;
    }

    /**
     * Citas por estado en el rango, con desglose por especialidad y sede.
     *
     * @param from        primera fecha de cita (inclusive)
     * @param to          última fecha de cita (inclusive)
     * @param specialtyId limita a una especialidad, opcional
     * @param locationId  limita a una sede, opcional
     * @return el reporte
     */
    @GetMapping("/appointments")
    public AppointmentsReport appointments(
            @RequestHeader(name="Authorization", required=false) String authorization,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Long specialtyId,
            @RequestParam(required = false) Long locationId) {
        return reportService.appointments(from, to, specialtyId, locationId, data.fetch(from,to,authorization));
    }

    /**
     * Tasa de inasistencia por especialidad.
     *
     * @param from primera fecha de cita (inclusive)
     * @param to   última fecha de cita (inclusive)
     * @return el reporte
     */
    @GetMapping("/no-show-rate")
    public NoShowRateReport noShowRate(
            @RequestHeader(name="Authorization", required=false) String authorization,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reportService.noShowRate(from, to, data.fetch(from,to,authorization));
    }

    /**
     * Ocupación por especialidad y sede.
     *
     * @param from primera fecha (inclusive)
     * @param to   última fecha (inclusive)
     * @return el reporte
     */
    @GetMapping("/occupancy")
    public OccupancyReport occupancy(
            @RequestHeader(name="Authorization", required=false) String authorization,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reportService.occupancy(from, to, data.fetch(from,to,authorization));
    }

    /**
     * Descarga un reporte en CSV (UTF-8 con BOM, separador coma) o en Excel ({@code .xlsx}).
     *
     * @param report      {@code appointments}, {@code no-show-rate} u {@code occupancy}
     * @param from        primera fecha (inclusive)
     * @param to          última fecha (inclusive)
     * @param format      {@code csv} (por defecto) o {@code xlsx}
     * @param specialtyId limita el reporte de citas a una especialidad, opcional
     * @param locationId  limita el reporte de citas a una sede, opcional
     * @return el archivo como adjunto
     */
    @GetMapping("/export")
    public ResponseEntity<byte[]> export(
            @RequestHeader(name="Authorization", required=false) String authorization,
            @RequestParam String report,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "csv") String format,
            @RequestParam(required = false) Long specialtyId,
            @RequestParam(required = false) Long locationId) {
        var snapshot = data.fetch(from,to,authorization);
        String requested = StringUtils.trimToEmpty(format).toLowerCase(Locale.ROOT);
        if ("csv".equals(requested)) {
            CsvFile file = reportService.exportCsv(report, from, to, specialtyId, locationId, snapshot);
            return attachment(TEXT_CSV, file.fileName(), file.content());
        }
        if ("xlsx".equals(requested)) {
            XlsxFile file = reportService.exportXlsx(report, from, to, specialtyId, locationId, snapshot);
            return attachment(APPLICATION_XLSX, file.fileName(), file.content());
        }
        throw BusinessException.invalidData("format", "El formato debe ser csv o xlsx.");
    }

    private static ResponseEntity<byte[]> attachment(MediaType type, String fileName, byte[] content) {
        return ResponseEntity.ok()
                .contentType(type)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(fileName).build().toString())
                .body(content);
    }
}
