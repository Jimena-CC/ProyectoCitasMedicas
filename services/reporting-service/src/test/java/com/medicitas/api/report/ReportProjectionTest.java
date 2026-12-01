package com.medicitas.api.report;
import com.medicitas.api.appointment.AppointmentStatus;
import com.medicitas.api.schedule.SlotStatus;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.util.Set;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
class ReportProjectionTest {
    @Test void retainsReportContractAndExports(){
        var date=LocalDate.of(2026,12,1);
        var snapshot=new ReportingSnapshot(date,date,Set.of(1L),Set.of(2L),List.of(
            new ReportDtos.AppointmentFact(1L,"Medicina",2L,"Sede",AppointmentStatus.BOOKED),
            new ReportDtos.AppointmentFact(1L,"Medicina",2L,"Sede",AppointmentStatus.NO_SHOW)),List.of(
            new ReportDtos.SlotFact(1L,"Medicina",2L,"Sede",SlotStatus.BOOKED),
            new ReportDtos.SlotFact(1L,"Medicina",2L,"Sede",SlotStatus.BOOKED)));
        var service=new ReportService();
        assertEquals(2,service.appointments(date,date,null,null,snapshot).totals().total());
        assertEquals(1,service.noShowRate(date,date,snapshot).total().noShow());
        assertEquals(2,service.occupancy(date,date,snapshot).total().slotsBooked());
        assertTrue(service.exportCsv("appointments",date,date,null,null,snapshot).content().length>0);
        byte[] xlsx=service.exportXlsx("appointments",date,date,null,null,snapshot).content();
        assertEquals((byte)'P',xlsx[0]);assertEquals((byte)'K',xlsx[1]);
        assertThrows(com.medicitas.api.common.BusinessException.class,()->service.appointments(date,date,999L,null,snapshot));
    }
}
