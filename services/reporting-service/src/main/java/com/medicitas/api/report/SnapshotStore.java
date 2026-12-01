package com.medicitas.api.report;
import com.medicitas.api.appointment.AppointmentStatus;
import com.medicitas.api.schedule.SlotStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;
import java.util.HashSet;
import java.util.ArrayList;
import java.util.List;
@Service
public class SnapshotStore {
    private final JdbcTemplate jdbc;
    public SnapshotStore(JdbcTemplate jdbc){this.jdbc=jdbc;}
    @Transactional
    public ReportingSnapshot storeAndRead(ReportingSnapshot snapshot){
        var id=UUID.randomUUID();
        jdbc.update("INSERT INTO report_snapshot(id,range_from,range_to) VALUES (?,?,?)",id,snapshot.from(),snapshot.to());
        List<Object[]> rows=new ArrayList<>();
        for(var a:snapshot.appointments()) rows.add(new Object[]{id,"A",a.specialtyId(),a.specialtyName(),a.locationId(),a.locationName(),a.status().name()});
        for(var a:snapshot.slots()) rows.add(new Object[]{id,"S",a.specialtyId(),a.specialtyName(),a.locationId(),a.locationName(),a.status().name()});
        if(!rows.isEmpty())jdbc.batchUpdate("INSERT INTO report_fact(snapshot_id,kind,specialty_id,specialty_name,location_id,location_name,status) VALUES (?,?,?,?,?,?,?)",rows);
        List<Object[]> catalog=new ArrayList<>();
        for(var s:snapshot.specialtyIds())catalog.add(new Object[]{id,"S",s});
        for(var l:snapshot.locationIds())catalog.add(new Object[]{id,"L",l});
        if(!catalog.isEmpty())jdbc.batchUpdate("INSERT INTO report_catalog(snapshot_id,kind,catalog_id) VALUES (?,?,?)",catalog);
        var appointments=jdbc.query("SELECT specialty_id,specialty_name,location_id,location_name,status FROM report_fact WHERE snapshot_id=? AND kind='A'",
            (rs,n)->new ReportDtos.AppointmentFact(rs.getLong(1),rs.getString(2),rs.getLong(3),rs.getString(4),AppointmentStatus.valueOf(rs.getString(5))),id);
        var slots=jdbc.query("SELECT specialty_id,specialty_name,location_id,location_name,status FROM report_fact WHERE snapshot_id=? AND kind='S'",
            (rs,n)->new ReportDtos.SlotFact(rs.getLong(1),rs.getString(2),rs.getLong(3),rs.getString(4),SlotStatus.valueOf(rs.getString(5))),id);
        return new ReportingSnapshot(snapshot.from(),snapshot.to(),new HashSet<>(jdbc.queryForList("SELECT catalog_id FROM report_catalog WHERE snapshot_id=? AND kind='S'",Long.class,id)),
            new HashSet<>(jdbc.queryForList("SELECT catalog_id FROM report_catalog WHERE snapshot_id=? AND kind='L'",Long.class,id)),appointments,slots);
    }
    @Scheduled(fixedDelayString="${reporting.cleanup-interval-ms:60000}")
    public void cleanup(){jdbc.update("DELETE FROM report_snapshot WHERE captured_at < now()-interval '1 hour'");}
}
