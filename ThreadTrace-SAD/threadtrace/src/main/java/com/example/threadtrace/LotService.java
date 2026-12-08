package com.example.threadtrace;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.*;

@Service
public class LotService {

    public record Input(String lotCode, BigDecimal massKg) {}

    public record TransformRequest(String process, List<Input> inputs, String outputCode,
                                   String outputKind, Long partyId, BigDecimal outputQty,
                                   String unit, BigDecimal outputMassKg) {}

    public record Origin(String process, String fromKind, String supplier, String country) {}

    public record PublicPassport(String code, String kind, BigDecimal recycledPct,
                                 boolean verified, List<Origin> origin) {}

    private final JdbcTemplate jdbc;
    private final TtProps props;

    public LotService(JdbcTemplate jdbc, TtProps props) {
        this.jdbc = jdbc;
        this.props = props;
    }

    public long createParty(String name, String type, String country, String address) {
        return jdbc.queryForObject(
            "INSERT INTO party(name,type,country,address) VALUES (?,?,?,?) RETURNING id",
            Long.class, name, type, country, address);
    }

    @Transactional
    public long createLot(Long partyId, String code, String kind, BigDecimal qty, String unit,
                          BigDecimal massKg, BigDecimal recycledPct) {
        BigDecimal rec = recycledPct == null ? BigDecimal.ZERO : recycledPct;
        if (rec.signum() < 0 || rec.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException("recycledPct must be between 0 and 100");
        }
        long id = jdbc.queryForObject(
            "INSERT INTO lot(code,kind,party_id,quantity,unit,mass_kg,remaining_kg,recycled_pct) "
          + "VALUES (?,?,?,?,?,?,?,?) RETURNING id",
            Long.class, code, kind, partyId, qty, unit, massKg, massKg, rec);
        addEvent(id, "RECEIVE", qty, unit, "received");
        return id;
    }

    @Transactional
    public long transform(TransformRequest r) {
        Double loss = props.loss().get(r.process().toLowerCase());
        if (loss == null) throw new IllegalArgumentException("Unknown process: " + r.process());
        if (r.inputs() == null || r.inputs().isEmpty()) throw new IllegalArgumentException("No input lots");

        BigDecimal inMass = BigDecimal.ZERO;
        BigDecimal recWeighted = BigDecimal.ZERO;
        List<Long> ids = new ArrayList<>();

        for (Input in : r.inputs()) {
            Map<String, Object> lot = jdbc.queryForMap(
                "SELECT id, remaining_kg, recycled_pct FROM lot WHERE code=?", in.lotCode());
            BigDecimal remaining = (BigDecimal) lot.get("remaining_kg");
            if (in.massKg().compareTo(remaining) > 0) {
                throw new IllegalArgumentException("Lot " + in.lotCode() + " has only " + remaining + " kg left");
            }
            ids.add(((Number) lot.get("id")).longValue());
            inMass = inMass.add(in.massKg());
            recWeighted = recWeighted.add(in.massKg().multiply((BigDecimal) lot.get("recycled_pct")));
        }

        BigDecimal minOut = inMass.multiply(BigDecimal.ONE.subtract(BigDecimal.valueOf(loss)));
        if (r.outputMassKg().compareTo(inMass) > 0) {
            throw new IllegalArgumentException("Mass balance violated: output " + r.outputMassKg()
                + " kg exceeds input " + inMass + " kg");
        }
        if (r.outputMassKg().compareTo(minOut) < 0) {
            throw new IllegalArgumentException("Mass balance violated: loss is above the allowed "
                + (loss * 100) + "% for " + r.process());
        }

        BigDecimal recPct = recWeighted.divide(inMass, 2, RoundingMode.HALF_UP);

        long outId = jdbc.queryForObject(
            "INSERT INTO lot(code,kind,party_id,quantity,unit,mass_kg,remaining_kg,recycled_pct) "
          + "VALUES (?,?,?,?,?,?,?,?) RETURNING id",
            Long.class, r.outputCode(), r.outputKind(), r.partyId(), r.outputQty(), r.unit(),
            r.outputMassKg(), r.outputMassKg(), recPct);

        for (int i = 0; i < ids.size(); i++) {
            Input in = r.inputs().get(i);
            long parentId = ids.get(i);
            jdbc.update("INSERT INTO lot_link(parent_lot_id,child_lot_id,mass_kg,process) VALUES (?,?,?,?)",
                parentId, outId, in.massKg(), r.process().toUpperCase());
            jdbc.update("UPDATE lot SET remaining_kg = remaining_kg - ?, "
                + "status = CASE WHEN remaining_kg - ? <= 0 THEN 'CONSUMED' ELSE status END WHERE id = ?",
                in.massKg(), in.massKg(), parentId);
            addEvent(parentId, r.process().toUpperCase() + "_CONSUMED", in.massKg(), "kg", "to " + r.outputCode());
        }
        addEvent(outId, r.process().toUpperCase(), r.outputQty(), r.unit(),
            "from " + r.inputs().size() + " lot(s)");
        return outId;
    }

    private void addEvent(long lotId, String type, BigDecimal qty, String unit, String note) {
        String prev = jdbc.query(
            "SELECT hash FROM lot_event WHERE lot_id=? ORDER BY id DESC LIMIT 1",
            rs -> rs.next() ? rs.getString(1) : "GENESIS", lotId);
        String ts = Instant.now().toString();
        String hash = hashOf(prev, lotId, type, qty, unit, note, ts);
        jdbc.update("INSERT INTO lot_event(lot_id,type,quantity,unit,note,created_at,prev_hash,hash) "
            + "VALUES (?,?,?,?,?,?,?,?)", lotId, type, qty, unit, note, ts, prev, hash);
    }

    private static String hashOf(String prev, long lotId, String type, BigDecimal qty,
                                 String unit, String note, String ts) {
        String raw = String.join("|", prev, String.valueOf(lotId), type,
            qty.stripTrailingZeros().toPlainString(), unit, note == null ? "" : note, ts);
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    public boolean isValid(String code) {
        List<Map<String, Object>> rows = jdbc.queryForList(
            "SELECT e.* FROM lot_event e JOIN lot l ON l.id = e.lot_id WHERE l.code=? ORDER BY e.id", code);
        String prev = "GENESIS";
        for (Map<String, Object> r : rows) {
            String expected = hashOf(prev, ((Number) r.get("lot_id")).longValue(), (String) r.get("type"),
                (BigDecimal) r.get("quantity"), (String) r.get("unit"), (String) r.get("note"),
                (String) r.get("created_at"));
            if (!prev.equals(r.get("prev_hash")) || !expected.equals(r.get("hash"))) return false;
            prev = expected;
        }
        return true;
    }

    public List<Map<String, Object>> backward(String code) {
        return jdbc.queryForList("""
            WITH RECURSIVE up AS (
              SELECT k.parent_lot_id, k.child_lot_id, k.process, 1 AS depth
              FROM lot_link k JOIN lot c ON c.id = k.child_lot_id WHERE c.code = ?
              UNION ALL
              SELECT k.parent_lot_id, k.child_lot_id, k.process, up.depth + 1
              FROM lot_link k JOIN up ON k.child_lot_id = up.parent_lot_id
            )
            SELECT up.depth, up.process, p.code AS from_lot, p.kind AS from_kind, c.code AS to_lot,
                   pa.name AS supplier, pa.country AS country
            FROM up
            JOIN lot p ON p.id = up.parent_lot_id
            JOIN lot c ON c.id = up.child_lot_id
            LEFT JOIN party pa ON pa.id = p.party_id
            ORDER BY up.depth
            """, code);
    }

    public List<Map<String, Object>> forward(String code) {
        return jdbc.queryForList("""
            WITH RECURSIVE down AS (
              SELECT k.parent_lot_id, k.child_lot_id, k.process, 1 AS depth
              FROM lot_link k JOIN lot p ON p.id = k.parent_lot_id WHERE p.code = ?
              UNION ALL
              SELECT k.parent_lot_id, k.child_lot_id, k.process, down.depth + 1
              FROM lot_link k JOIN down ON k.parent_lot_id = down.child_lot_id
            )
            SELECT down.depth, down.process, p.code AS from_lot, c.code AS to_lot, c.kind AS to_kind
            FROM down
            JOIN lot p ON p.id = down.parent_lot_id
            JOIN lot c ON c.id = down.child_lot_id
            ORDER BY down.depth
            """, code);
    }

    public PublicPassport publicPassport(String code) {
        Map<String, Object> lot = jdbc.queryForMap(
            "SELECT code, kind, recycled_pct FROM lot WHERE code=?", code);
        List<Map<String, Object>> edges = backward(code);

        boolean ok = isValid(code);
        for (Map<String, Object> e : edges) {
            ok = ok && isValid((String) e.get("from_lot"));
        }

        List<Origin> origin = edges.stream()
            .map(e -> new Origin((String) e.get("process"), (String) e.get("from_kind"),
                (String) e.get("supplier"), (String) e.get("country")))
            .toList();

        return new PublicPassport((String) lot.get("code"), (String) lot.get("kind"),
            (BigDecimal) lot.get("recycled_pct"), ok, origin);
    }
}