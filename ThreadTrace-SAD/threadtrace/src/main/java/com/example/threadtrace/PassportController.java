package com.example.threadtrace;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import java.util.Map;

@Controller
public class PassportController {
    private final LotService svc;
    private final ClaimService claims;
    public PassportController(LotService svc, ClaimService claims) {
        this.svc = svc; this.claims = claims;
    }
    @GetMapping("/p/{code}")
    public String page(@PathVariable String code, Model model) {
        model.addAttribute("p", svc.publicPassport(code));
        Map<String,Object> claim = claims.evaluate(code);
        model.addAttribute("claim", claim);
        model.addAttribute("qrPath", "/qr/" + code);
        return "passport";
    }
}
