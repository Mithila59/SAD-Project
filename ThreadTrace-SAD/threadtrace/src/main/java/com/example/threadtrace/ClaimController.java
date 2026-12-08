package com.example.threadtrace;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestController
@RequestMapping("/api/claims")
public class ClaimController {
    private final ClaimService service;
    public ClaimController(ClaimService service) { this.service = service; }
    @GetMapping("/{code}/evaluate")
    public Map<String,Object> evaluate(@PathVariable String code) {
        return service.evaluate(code);
    }
}
