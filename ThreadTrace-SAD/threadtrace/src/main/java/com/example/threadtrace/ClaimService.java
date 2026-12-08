package com.example.threadtrace;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.util.*;

@Service
public class ClaimService {
    private final JdbcTemplate jdbc;
    public ClaimService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public Map<String,Object> evaluate(String code) {
        Map<String,Object> lot = jdbc.queryForMap(
            "SELECT id, recycled_pct FROM lot WHERE code=?", code);
        long id = ((Number) lot.get("id")).longValue();
        BigDecimal pct = (BigDecimal) lot.get("recycled_pct");
        List<Map<String,Object>> evidence = jdbc.queryForList("""
            WITH RECURSIVE lineage(id) AS (
              SELECT ?::bigint
              UNION
              SELECT lk.parent_lot_id FROM lot_link lk JOIN lineage x ON lk.child_lot_id=x.id
            )
            SELECT e.id, e.evidence_type, e.issuer, e.valid_until,
                   (e.valid_from IS NULL OR e.valid_from <= CURRENT_DATE)
                   AND (e.valid_until IS NULL OR e.valid_until >= CURRENT_DATE) AS valid
            FROM evidence e
            WHERE e.lot_id IN (SELECT id FROM lineage)
               OR e.party_id IN (
                 SELECT DISTINCT l.party_id FROM lot l JOIN lineage x ON x.id=l.id
                 WHERE l.party_id IS NOT NULL)
            ORDER BY e.id
            """, id);
        boolean evidenceValid = evidence.stream().anyMatch(e ->
            Boolean.TRUE.equals(e.get("valid")) &&
            String.valueOf(e.get("evidence_type")).toLowerCase().contains("recycl"));
        boolean publishable = pct.signum() == 0 || evidenceValid;
        Map<String,Object> result = new LinkedHashMap<>();
        result.put("lotCode", code);
        result.put("recycledContentPercent", pct);
        result.put("recycledClaimPublishable", publishable);
        result.put("reason", publishable ? "Valid recycled evidence found in lineage"
            : "No currently valid recycled evidence found in lineage");
        result.put("evidence", evidence);
        return result;
    }
}
