package com.example.threadtrace;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Date;
import java.time.LocalDate;
import java.util.*;

@Service
public class OperationsService {
    private final JdbcTemplate jdbc;
    public OperationsService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public long createFacility(long partyId, String name, String type, String identifier, String location) {
        return jdbc.queryForObject("""
            INSERT INTO facility(party_id,name,facility_type,identifier,location)
            VALUES (?,?,?,?,?) RETURNING id
            """, Long.class, partyId, name, type, identifier, location);
    }

    public long createLine(long facilityId, String name, String code) {
        return jdbc.queryForObject("""
            INSERT INTO production_line(facility_id,name,line_code)
            VALUES (?,?,?) RETURNING id
            """, Long.class, facilityId, name, code);
    }

    public List<Map<String,Object>> facilities() {
        return jdbc.queryForList("""
            SELECT f.id, f.name, f.facility_type, f.identifier, f.location, p.name AS party_name
            FROM facility f JOIN party p ON p.id=f.party_id ORDER BY f.id DESC
            """);
    }

    public long addEvidence(Long partyId, Long lotId, String type, String issuer, String scope,
                            String fileName, String storagePath, LocalDate from, LocalDate until) {
        return jdbc.queryForObject("""
            INSERT INTO evidence(party_id,lot_id,evidence_type,issuer,scope,file_name,storage_path,valid_from,valid_until)
            VALUES (?,?,?,?,?,?,?,?,?) RETURNING id
            """, Long.class, partyId, lotId, type, issuer, scope, fileName, storagePath,
                from == null ? null : Date.valueOf(from), until == null ? null : Date.valueOf(until));
    }

    public List<Map<String,Object>> expiringEvidence(int days) {
        return jdbc.queryForList("""
            SELECT e.id,e.evidence_type,e.issuer,e.valid_until,p.name AS supplier,l.code AS lot_code
            FROM evidence e
            LEFT JOIN party p ON p.id=e.party_id
            LEFT JOIN lot l ON l.id=e.lot_id
            WHERE e.valid_until BETWEEN CURRENT_DATE AND CURRENT_DATE + (? * INTERVAL '1 day')
            ORDER BY e.valid_until
            """, days);
    }

    public Map<String,Object> evidenceStatus(long lotId) {
        return jdbc.queryForMap("""
            SELECT COUNT(*) FILTER (WHERE valid_until >= CURRENT_DATE OR valid_until IS NULL) AS valid_count,
                   COUNT(*) FILTER (WHERE valid_until < CURRENT_DATE) AS expired_count
            FROM evidence WHERE lot_id=?
            """, lotId);
    }

    public long recordFootprint(String lotCode, String process, BigDecimal water,
                                BigDecimal energy, BigDecimal co2e) {
        Long lotId = jdbc.queryForObject("SELECT id FROM lot WHERE code=?", Long.class, lotCode);
        return jdbc.queryForObject("""
            INSERT INTO process_footprint(lot_id,process,water_liters,energy_kwh,co2e_kg)
            VALUES (?,?,?,?,?) RETURNING id
            """, Long.class, lotId, process, zero(water), zero(energy), zero(co2e));
    }

    public Map<String,Object> footprint(String lotCode) {
        return jdbc.queryForMap("""
            SELECT COALESCE(SUM(water_liters),0) AS water_liters,
                   COALESCE(SUM(energy_kwh),0) AS energy_kwh,
                   COALESCE(SUM(co2e_kg),0) AS co2e_kg
            FROM process_footprint pf JOIN lot l ON l.id=pf.lot_id WHERE l.code=?
            """, lotCode);
    }

    @Transactional
    public long savePassportVersion(String lotCode, String snapshotJson) {
        Long lotId = jdbc.queryForObject("SELECT id FROM lot WHERE code=?", Long.class, lotCode);
        Integer next = jdbc.queryForObject(
            "SELECT COALESCE(MAX(version_no),0)+1 FROM passport_version WHERE lot_id=?",
            Integer.class, lotId);
        return jdbc.queryForObject("""
            INSERT INTO passport_version(lot_id,version_no,snapshot)
            VALUES (?, ?, CAST(? AS jsonb)) RETURNING id
            """, Long.class, lotId, next, snapshotJson);
    }

    public List<Map<String,Object>> passportVersions(String lotCode) {
        return jdbc.queryForList("""
            SELECT pv.version_no,pv.snapshot,pv.created_at
            FROM passport_version pv JOIN lot l ON l.id=pv.lot_id
            WHERE l.code=? ORDER BY pv.version_no DESC
            """, lotCode);
    }

    public Map<String,Object> dashboard() {
        Map<String,Object> counts = new LinkedHashMap<>();
        counts.put("parties", jdbc.queryForObject("SELECT COUNT(*) FROM party", Integer.class));
        counts.put("facilities", jdbc.queryForObject("SELECT COUNT(*) FROM facility", Integer.class));
        counts.put("lots", jdbc.queryForObject("SELECT COUNT(*) FROM lot", Integer.class));
        counts.put("activeLots", jdbc.queryForObject("SELECT COUNT(*) FROM lot WHERE status='ACTIVE'", Integer.class));
        counts.put("evidence", jdbc.queryForObject("SELECT COUNT(*) FROM evidence", Integer.class));
        counts.put("expiringEvidence", jdbc.queryForObject(
            "SELECT COUNT(*) FROM evidence WHERE valid_until BETWEEN CURRENT_DATE AND CURRENT_DATE + INTERVAL '30 days'",
            Integer.class));
        counts.put("passports", jdbc.queryForObject("SELECT COUNT(*) FROM passport_version", Integer.class));
        return counts;
    }

    @Transactional
    public List<String> importLotsCsv(MultipartFile file, LotService lotService) {
        List<String> rejected = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String line = reader.readLine(); // header
            int row = 1;
            while ((line = reader.readLine()) != null) {
                row++;
                try {
                    String[] c = line.split(",", -1);
                    if (c.length < 7) throw new IllegalArgumentException("Expected 7 columns");
                    Long partyId = c[0].isBlank() ? null : Long.valueOf(c[0].trim());
                    lotService.createLot(partyId, c[1].trim(), c[2].trim(),
                        new BigDecimal(c[3].trim()), c[4].trim(),
                        new BigDecimal(c[5].trim()), new BigDecimal(c[6].trim()));
                } catch (Exception ex) {
                    rejected.add("Row " + row + ": " + ex.getMessage());
                }
            }
        } catch (Exception ex) {
            throw new IllegalArgumentException("Could not read CSV: " + ex.getMessage());
        }
        return rejected;
    }

    private BigDecimal zero(BigDecimal value) { return value == null ? BigDecimal.ZERO : value; }
}
