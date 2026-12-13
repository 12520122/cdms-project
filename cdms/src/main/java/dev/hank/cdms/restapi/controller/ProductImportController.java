package dev.hank.cdms.restapi.controller;

import dev.hank.cdms.core.usecase.ProductImportService;
import dev.hank.cdms.excel.ProductWorkbook.InvalidWorkbook;
import dev.hank.cdms.http.ProductHttpStatus;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiredArgsConstructor
public class ProductImportController {
    private final ProductImportService imports;

    @PostMapping(value = "/api/v1/products/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ProductImportService.Report upload(@RequestParam("file") MultipartFile file,
            @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        return imports.upload(file, key);
    }

    @ExceptionHandler(InvalidWorkbook.class)
    ResponseEntity<Map<String, String>> invalidFile(InvalidWorkbook ex) {
        return ResponseEntity.status(ProductHttpStatus.INVALID_REQUEST)
                .body(Map.of("status", "INVALID_WORKBOOK", "message", ex.getMessage()));
    }
}
