package com.example.threadtrace;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class OperationsController {
    public record FacilityRequest(long partyId, String name, String type, String identifier, String location) {}
    public record LineRequest(long facilityId, String name, String code) {}
    public record EvidenceRequest(Long partyId, Long lotId, String type, String issuer, String scope,
                                  String fileName, String storagePath, LocalDate validFrom, LocalDate validUntil) {}
    public record FootprintRequest(String lotCode, String process, BigDecimal waterLiters,
                                   BigDecimal energyKwh, BigDecimal co2eKg) {}
    public record PassportSnapshot(String lotCode, String snapshotJson) {}

    private final OperationsService ops;
    private final LotService lots;

    public OperationsController(OperationsService ops, LotService lots) {
        this.ops = ops;
        this.lots = lots;
    }

    @PostMapping("/facilities")
    public Map<String,Object> facility(@RequestBody FacilityRequest r) {
        return Map.of("id", ops.createFacility(r.partyId(), r.name(), r.type(), r.identifier(), r.location()));
    }

    @GetMapping("/facilities")
    public List<Map<String,Object>> facilities() { return ops.facilities(); }

    @PostMapping("/production-lines")
    public Map<String,Object> line(@RequestBody LineRequest r) {
        return Map.of("id", ops.createLine(r.facilityId(), r.name(), r.code()));
    }

    @PostMapping("/evidence")
    public Map<String,Object> evidence(@RequestBody EvidenceRequest r) {
        return Map.of("id", ops.addEvidence(r.partyId(), r.lotId(), r.type(), r.issuer(), r.scope(),
            r.fileName(), r.storagePath(), r.validFrom(), r.validUntil()));
    }

    @GetMapping("/evidence/expiring")
    public List<Map<String,Object>> expiring(@RequestParam(defaultValue="30") int days) {
        if (days < 0 || days > 365) throw new IllegalArgumentException("days must be 0..365");
        return ops.expiringEvidence(days);
    }

    @GetMapping("/lots/{id}/evidence-status")
    public Map<String,Object> evidenceStatus(@PathVariable long id) {
        return ops.evidenceStatus(id);
    }

    @PostMapping("/footprints")
    public Map<String,Object> footprint(@RequestBody FootprintRequest r) {
        return Map.of("id", ops.recordFootprint(r.lotCode(), r.process(), r.waterLiters(),
            r.energyKwh(), r.co2eKg()));
    }

    @GetMapping("/footprints/{lotCode}")
    public Map<String,Object> footprint(@PathVariable String lotCode) {
        return ops.footprint(lotCode);
    }

    @PostMapping("/passports/versions")
    public Map<String,Object> passportVersion(@RequestBody PassportSnapshot r) {
        return Map.of("id", ops.savePassportVersion(r.lotCode(), r.snapshotJson()));
    }

    @GetMapping("/passports/{lotCode}/versions")
    public List<Map<String,Object>> passportVersions(@PathVariable String lotCode) {
        return ops.passportVersions(lotCode);
    }

    @GetMapping("/dashboard/summary")
    public Map<String,Object> dashboard() { return ops.dashboard(); }

    @PostMapping(value="/imports/lots", consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String,Object> importLots(@RequestPart("file") MultipartFile file) {
        if (file.isEmpty()) throw new IllegalArgumentException("CSV file is empty");
        List<String> rejected = ops.importLotsCsv(file, lots);
        return Map.of("rejectedRows", rejected, "rejectedCount", rejected.size());
    }
}
