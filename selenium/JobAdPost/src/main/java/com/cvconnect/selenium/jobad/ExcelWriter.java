package com.cvconnect.selenium.jobad;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.*;

import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Ghi kết quả kiểm thử vào file Excel đầu ra (5-ToolTest.xlsx).
 *
 * Cấu trúc cột trong sheet "Job Ad Posting (Selenium)":
 *   Col 0 – ID Test case
 *   Col 1 – Objective
 *   Col 2 – Input data
 *   Col 3 – Expected result (UI)
 *   Col 4 – Expected result (Database)
 *   Col 5 – Actual result (UI)
 *   Col 6 – Actual result (Database)
 *   Col 7 – Rollback
 *   Col 8 – Result  (PASS / FAIL)
 *   Col 9 – Note
 */
public class ExcelWriter {

    private final String filePath;
    private Workbook workbook;
    private Sheet sheet;

    // Cố định tên sheet đầu ra
    private static final String SHEET_NAME = "Job Ad Posting (Selenium)";

    // Chỉ số cột kết quả
    private static final int COL_ID       = 0;
    private static final int COL_OBJ      = 1;
    private static final int COL_INPUT    = 2;
    private static final int COL_EXP_UI   = 3;
    private static final int COL_EXP_DB   = 4;
    private static final int COL_ACT_UI   = 5;
    private static final int COL_ACT_DB   = 6;
    private static final int COL_ROLLBACK = 7;
    private static final int COL_RESULT   = 8;
    private static final int COL_NOTE     = 9;

    // Dòng đầu tiên chứa dữ liệu (sau header)
    private static final int DATA_START_ROW = 5; // 0-based: dòng 6 trong Excel

    public ExcelWriter(String filePath) {
        this.filePath = filePath;
    }

    /**
     * Khởi tạo workbook – mở file nếu tồn tại, tạo mới nếu chưa có.
     */
    public void open() throws IOException {
        File file = new File(filePath);
        if (file.exists()) {
            try (FileInputStream fis = new FileInputStream(file)) {
                workbook = new XSSFWorkbook(fis);
            }
            sheet = workbook.getSheet(SHEET_NAME);
            if (sheet == null) {
                sheet = workbook.createSheet(SHEET_NAME);
                writeHeaders();
            }
        } else {
            workbook = new XSSFWorkbook();
            sheet    = workbook.createSheet(SHEET_NAME);
            writeHeaders();
        }
    }

    /**
     * Ghi kết quả cho một test case.
     *
     * @param tc           test case đã thực thi
     * @param actualResult kết quả thực tế quan sát được trên UI
     * @param passed       true nếu PASS, false nếu FAIL
     * @param note         ghi chú bổ sung (có thể null)
     */
    public void writeResult(TestCase tc, String actualResult,
                            boolean passed, String note) {
        // Tìm dòng có cùng TC ID hoặc thêm dòng mới
        int rowNum = findOrCreateRow(tc.getTestCaseId());
        Row row = sheet.getRow(rowNum);
        if (row == null) row = sheet.createRow(rowNum);

        // Tạo style cho ô kết quả
        CellStyle passStyle = createResultStyle(workbook, true);
        CellStyle failStyle = createResultStyle(workbook, false);

        setCellValue(row, COL_ID,       tc.getTestCaseId());
        setCellValue(row, COL_OBJ,      tc.getObjective());
        setCellValue(row, COL_INPUT,    tc.getInputData());
        setCellValue(row, COL_EXP_UI,   tc.getExpectedResult());
        setCellValue(row, COL_EXP_DB,   "");
        setCellValue(row, COL_ACT_UI,   actualResult);
        setCellValue(row, COL_ACT_DB,   "");
        setCellValue(row, COL_ROLLBACK, "");

        // Ô kết quả (PASS / FAIL) có màu nền
        Cell resultCell = row.createCell(COL_RESULT);
        resultCell.setCellValue(passed ? "PASS" : "FAIL");
        resultCell.setCellStyle(passed ? passStyle : failStyle);

        setCellValue(row, COL_NOTE,
                note != null ? note :
                        "[" + LocalDateTime.now().format(
                                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) + "]");
    }

    /**
     * Lưu workbook vào file.
     */
    public void save() throws IOException {
        try (FileOutputStream fos = new FileOutputStream(filePath)) {
            workbook.write(fos);
        }
    }

    /**
     * Đóng workbook và giải phóng tài nguyên.
     */
    public void close() throws IOException {
        if (workbook != null) {
            workbook.close();
        }
    }

    // -----------------------------------------------------------------
    // Private helpers
    // -----------------------------------------------------------------

    /** Tạo dòng header nếu sheet mới */
    private void writeHeaders() {
        // Dòng tiêu đề dự án (row 0)
        Row meta = sheet.createRow(0);
        setCellValue(meta, 0, "Project");
        setCellValue(meta, 1, "HỆ THỐNG QUẢN LÝ HỒ SƠ ỨNG VIÊN VÀ TUYỂN DỤNG DÀNH CHO DOANH NGHIỆP");

        Row toolRow = sheet.createRow(2);
        setCellValue(toolRow, 0, "Tool");
        setCellValue(toolRow, 1, "Selenium WebDriver + TestNG + Apache POI");

        // Dòng header cột (row 4, 0-based index 4)
        Row header = sheet.createRow(4);
        String[] headers = {
                "ID Test case", "Objective", "Input data",
                "Expected result (UI)", "Expected result (Database)",
                "Actual result (UI)", "Actual result (Database)",
                "Rollback", "Result", "Note"
        };
        CellStyle headerStyle = createHeaderStyle(workbook);
        for (int i = 0; i < headers.length; i++) {
            Cell cell = header.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }
    }

    /**
     * Tim dong da co TC ID tuong ung trong sheet.
     * Neu chua ton tai, tra ve chi so dong tiep theo (append).
     *
     * FIX: xu ly an toan ca STRING lan NUMERIC cell de tranh
     * "Cannot get a STRING value from a NUMERIC cell"
     */
    private int findOrCreateRow(String tcId) {
        for (int r = DATA_START_ROW; r <= sheet.getLastRowNum(); r++) {
            Row row = sheet.getRow(r);
            if (row == null) continue;
            Cell cell = row.getCell(COL_ID);
            if (cell == null) continue;

            // Doc gia tri cell an toan theo tung CellType
            String cellVal;
            switch (cell.getCellType()) {
                case STRING:
                    cellVal = cell.getStringCellValue().trim();
                    break;
                case NUMERIC:
                    // Cot 0 co the chua so nguyen (group header nhu 1, 2, 3...)
                    double d = cell.getNumericCellValue();
                    cellVal = (d == Math.floor(d))
                            ? String.valueOf((long) d)
                            : String.valueOf(d);
                    break;
                case FORMULA:
                    try { cellVal = cell.getStringCellValue().trim(); }
                    catch (Exception e) { cellVal = ""; }
                    break;
                case BLANK:
                default:
                    cellVal = "";
                    break;
            }

            if (tcId.equals(cellVal)) {
                return r;
            }
        }
        // Khong tim thay – them dong moi
        int nextRow = Math.max(DATA_START_ROW, sheet.getLastRowNum() + 1);
        sheet.createRow(nextRow);
        return nextRow;
    }


    private void setCellValue(Row row, int col, String value) {
        Cell cell = row.getCell(col);
        if (cell == null) cell = row.createCell(col);
        cell.setCellValue(value != null ? value : "");
    }

    /** Style cho cột header */
    private CellStyle createHeaderStyle(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setBold(true);
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        return style;
    }

    /** Style cho ô PASS / FAIL */
    private CellStyle createResultStyle(Workbook wb, boolean pass) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        style.setFillForegroundColor(pass
                ? IndexedColors.GREEN.getIndex()
                : IndexedColors.RED.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.CENTER);
        return style;
    }
}
