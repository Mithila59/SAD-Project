package com.example.threadtrace;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.qrcode.QRCodeWriter;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import java.io.ByteArrayOutputStream;

@RestController
public class QrController {
    @GetMapping(value="/qr/{code}", produces=MediaType.IMAGE_PNG_VALUE)
    public byte[] qr(@PathVariable String code) throws Exception {
        String base = System.getenv().getOrDefault("TT_PUBLIC_BASE_URL", "http://localhost:8080");
        var matrix = new QRCodeWriter().encode(base + "/p/" + code, BarcodeFormat.QR_CODE, 320, 320);
        var out = new ByteArrayOutputStream();
        MatrixToImageWriter.writeToStream(matrix, "PNG", out);
        return out.toByteArray();
    }
}
