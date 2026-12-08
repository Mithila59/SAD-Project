package com.example.threadtrace;

import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class Seed implements CommandLineRunner {

    private final LotService svc;
    private final JdbcTemplate jdbc;

    public Seed(LotService svc, JdbcTemplate jdbc) {
        this.svc = svc;
        this.jdbc = jdbc;
    }

    private static BigDecimal bd(String s) {
        return new BigDecimal(s);
    }

    @Override
    public void run(String... args) {
        Integer n = jdbc.queryForObject("SELECT count(*) FROM lot", Integer.class);
        if (n != null && n > 0) return;

        long mill = svc.createParty("Dhaka Fabrics Mill", "MILL", "BD", "Plot 12, Gazipur");
        long factory = svc.createParty("Rose Garments", "FACTORY", "BD", "Block C, Ashulia");

        svc.createLot(mill, "FAB-001", "FABRIC", bd("1000"), "kg", bd("1000"), bd("30"));

        svc.transform(new LotService.TransformRequest("CUT",
            List.of(new LotService.Input("FAB-001", bd("800"))),
            "BUNDLE-001", "BUNDLE", factory, bd("3000"), "pcs", bd("720")));

        svc.transform(new LotService.TransformRequest("SEW",
            List.of(new LotService.Input("BUNDLE-001", bd("720"))),
            "SEWN-001", "SEWN", factory, bd("2900"), "pcs", bd("710")));

        svc.transform(new LotService.TransformRequest("PACK",
            List.of(new LotService.Input("SEWN-001", bd("710"))),
            "CARTON-001", "CARTON", factory, bd("60"), "cartons", bd("710")));
    }
}