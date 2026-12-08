package com.example.threadtrace;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.util.StringUtils;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api/evidence-files")
public class EvidenceFileController {
    private final OperationsService operations;
    public EvidenceFileController(OperationsService operations) { this.operations = operations; }

    @PostMapping(consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String,Object> upload(@RequestPart("file") MultipartFile file,
        @RequestParam(required=false) Long partyId, @RequestParam(required=false) Long lotId,
        @RequestParam String type, @RequestParam String issuer,
        @RequestParam(required=false) String scope,
        @RequestParam(required=false) String validFrom,
        @RequestParam(required=false) String validUntil) throws Exception {

        if (file.isEmpty() || file.getSize() > 10 * 1024 * 1024)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "File must be 1 byte to 10 MB");
        String original = StringUtils.cleanPath(Objects.requireNonNullElse(file.getOriginalFilename(), "evidence"));
        String ext = original.contains(".") ? original.substring(original.lastIndexOf('.') + 1).toLowerCase() : "";
        if (!Set.of("pdf", "png", "jpg", "jpeg").contains(ext))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only PDF, PNG and JPG are allowed");

        Path root = Paths.get(System.getenv().getOrDefault("TT_EVIDENCE_DIR", "data/evidence"))
            .toAbsolutePath().normalize();
        Files.createDirectories(root);
        String stored = UUID.randomUUID() + "." + ext;
        Path target = root.resolve(stored).normalize();
        if (!target.startsWith(root)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid path");
        Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);

        Long evidenceId = operations.addEvidence(partyId, lotId, type, issuer, scope, original,
            target.toString(), blankDate(validFrom), blankDate(validUntil));
        return Map.of("evidenceId", evidenceId, "fileName", original, "stored", true);
    }

    private LocalDate blankDate(String value) {
        return value == null || value.isBlank() ? null : LocalDate.parse(value);
    }
}
