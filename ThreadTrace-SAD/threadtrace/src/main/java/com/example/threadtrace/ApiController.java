package com.example.threadtrace;

import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ApiController {

    public record PartyReq(String name, String type, String country, String address) {}

    public record LotReq(Long partyId, String code, String kind, BigDecimal quantity,
                         String unit, BigDecimal massKg, BigDecimal recycledPct) {}

    private final LotService svc;

    public ApiController(LotService svc) {
        this.svc = svc;
    }

    @PostMapping("/parties")
    public Map<String, Object> party(@RequestBody PartyReq r) {
        return Map.of("id", svc.createParty(r.name(), r.type(), r.country(), r.address()));
    }

    @PostMapping("/lots")
    public Map<String, Object> lot(@RequestBody LotReq r) {
        return Map.of("id", svc.createLot(r.partyId(), r.code(), r.kind(), r.quantity(),
            r.unit(), r.massKg(), r.recycledPct()));
    }

    @PostMapping("/transform")
    public Map<String, Object> transform(@RequestBody LotService.TransformRequest r) {
        return Map.of("outputLotId", svc.transform(r));
    }

    @GetMapping("/trace/back/{code}")
    public List<Map<String, Object>> back(@PathVariable String code) {
        return svc.backward(code);
    }

    @GetMapping("/trace/forward/{code}")
    public List<Map<String, Object>> forward(@PathVariable String code) {
        return svc.forward(code);
    }

    @GetMapping("/lots/{code}/verify")
    public Map<String, Object> verify(@PathVariable String code) {
        return Map.of("code", code, "valid", svc.isValid(code));
    }

    @GetMapping("/passport/{code}")
    public LotService.PublicPassport passport(@PathVariable String code) {
        return svc.publicPassport(code);
    }
}