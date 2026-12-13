package dev.hank.cdms.core.usecase;

import dev.hank.cdms.excel.ProductWorkbook;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.databind.JsonNode;

@Service
@RequiredArgsConstructor
public class ProductImportService {
    private final ProductWorkbook workbook;
    private final SyncService sync;

    public record RowResult(int row, String partnerSKU, int httpStatus, JsonNode result) {}
    public record Report(int total, int succeeded, int pending, int failed, List<RowResult> rows) {}

    public Report upload(MultipartFile file, String key) {
        var items = workbook.read(file);
        String batch = batchKey(items, key);
        var rows = new ArrayList<RowResult>();
        int succeeded = 0;
        int pending = 0;
        // Each row uses the existing sync transaction and can be replayed after an interruption.
        for (var item : items) {
            String rowKey = batch + "-" + item.row();
            var response = sync.submit(rowKey, item.productId(), item.request());
            if (response.code().isSameCodeAs(HttpStatus.ACCEPTED)) pending++;
            else if (response.code().is2xxSuccessful()) succeeded++;
            rows.add(new RowResult(item.row(), item.request().getPartnerSKU(), response.code().value(), response.body()));
        }
        return new Report(rows.size(), succeeded, pending, rows.size() - succeeded - pending, rows);
    }

    private String batchKey(List<ProductWorkbook.Item> items, String key) {
        if (key != null && !key.isBlank()) {
            if (key.length() > 200) throw new ProductWorkbook.InvalidWorkbook("Idempotency-Key tối đa 200 ký tự.");
            return "excel-key-" + key;
        }
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            for (var item : items) {
                String value = item.row() + ":" + item.productId() + ":" + item.request().getPayload() + "\n";
                digest.update(value.getBytes(StandardCharsets.UTF_8));
            }
            return "excel-auto-" + HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
