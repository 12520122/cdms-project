package dev.hank.cdms.excel;

import dev.hank.cdms.restapi.controller.uidto.request.ProductSaveRequest;
import jakarta.validation.Validator;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipInputStream;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

@Component
@RequiredArgsConstructor
public class ProductWorkbook {
    private static final int MAX_ROWS = 50;
    private static final List<String> HEADERS = List.of("productId", "partnerSKU", "sku",
            "productName", "unitCode", "unitName", "categories", "productUnits");
    private final ObjectMapper mapper;
    private final Validator validator;

    public record Item(int row, Integer productId, ProductSaveRequest request) {}

    public static class InvalidWorkbook extends RuntimeException {
        public InvalidWorkbook(String message) {
            super(message);
        }
    }

    public List<Item> read(MultipartFile file) {
        String name = file.getOriginalFilename();
        if (file.isEmpty() || name == null || !name.toLowerCase(Locale.ROOT).endsWith(".xlsx")) {
            throw new InvalidWorkbook("Chọn file .xlsx có dữ liệu.");
        }
        try {
            byte[] bytes = file.getBytes();
            checkSize(bytes);
            try (var book = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
                if (book.getNumberOfSheets() != 1 || book.isMacroEnabled()) {
                    throw new InvalidWorkbook("File cần đúng một sheet và không chứa macro.");
                }
                var sheet = book.getSheetAt(0);
                var formatter = new DataFormatter(Locale.ROOT);
                if (!HEADERS.equals(values(sheet.getRow(0), formatter))) {
                    throw new InvalidWorkbook("Tiêu đề phải theo mẫu " + HEADERS);
                }
                var items = new ArrayList<Item>();
                var partners = new HashSet<String>();
                var ids = new HashSet<Integer>();
                for (Row row : sheet) {
                    if (row.getRowNum() == 0) continue;
                    var cells = values(row, formatter);
                    if (cells.stream().allMatch(String::isEmpty)) continue;
                    if (items.size() >= MAX_ROWS) throw new InvalidWorkbook("Tối đa 50 dòng Product.");
                    Item item = parse(row.getRowNum() + 1, cells);
                    if (!partners.add(item.request().getPartnerSKU())
                            || (item.productId() != null && !ids.add(item.productId()))) {
                        throw new InvalidWorkbook("Dòng " + item.row() + " trùng partnerSKU hoặc productId.");
                    }
                    items.add(item);
                }
                if (items.isEmpty()) throw new InvalidWorkbook("Không có dòng Product.");
                return items;
            }
        } catch (InvalidWorkbook ex) {
            throw ex;
        } catch (IOException | RuntimeException ex) {
            throw new InvalidWorkbook("Không đọc được file .xlsx.");
        }
    }

    private void checkSize(byte[] bytes) throws IOException {
        try (var zip = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            byte[] buffer = new byte[8192];
            int total = 0;
            int entries = 0;
            while (zip.getNextEntry() != null) {
                if (++entries > 100) throw new InvalidWorkbook("File có quá nhiều thành phần.");
                int count;
                while ((count = zip.read(buffer)) != -1) {
                    total += count;
                    if (total > 4 * 1024 * 1024) throw new InvalidWorkbook("File giải nén vượt 4 MB.");
                }
            }
        }
    }

    private List<String> values(Row row, DataFormatter formatter) {
        if (row == null) return List.of();
        var result = new ArrayList<String>();
        for (int i = 0; i < Math.max(row.getLastCellNum(), HEADERS.size()); i++) {
            var cell = row.getCell(i);
            if (cell != null && (cell.getCellType() == CellType.FORMULA || cell.getCellType() == CellType.ERROR)) {
                throw new InvalidWorkbook("Ô " + cell.getAddress() + " chứa công thức hoặc lỗi.");
            }
            String value = formatter.formatCellValue(cell).strip();
            if (i < HEADERS.size()) result.add(value);
            else if (!value.isEmpty()) throw new InvalidWorkbook("Thừa cột tại dòng " + (row.getRowNum() + 1));
        }
        return result;
    }

    private Item parse(int row, List<String> cells) {
        Integer id = null;
        if (!cells.getFirst().isEmpty()) {
            try {
                id = Integer.valueOf(cells.getFirst());
                if (id <= 0) throw new NumberFormatException();
            } catch (NumberFormatException ex) {
                throw new InvalidWorkbook("Dòng " + row + " có productId không hợp lệ.");
            }
        }
        ObjectNode data = mapper.createObjectNode();
        for (int i = 1; i <= 5; i++) data.put(HEADERS.get(i), cells.get(i));
        for (int i = 6; i < HEADERS.size(); i++) {
            try {
                var array = mapper.readTree(cells.get(i));
                if (array == null || !array.isArray()) throw new IllegalArgumentException();
                data.set(HEADERS.get(i), array);
            } catch (RuntimeException ex) {
                throw new InvalidWorkbook("Dòng " + row + " cần mảng JSON tại " + HEADERS.get(i));
            }
        }
        var request = new ProductSaveRequest(data);
        for (var error : validator.validate(request)) {
            throw new InvalidWorkbook("Dòng " + row + " " + error.getMessage());
        }
        return new Item(row, id, request);
    }
}
