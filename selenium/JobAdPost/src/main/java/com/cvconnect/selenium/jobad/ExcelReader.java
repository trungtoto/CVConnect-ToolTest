package com.cvconnect.selenium.jobad;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Đọc danh sách test case từ file Excel (5_system_test.xlsx).
 *
 * Cấu trúc cột trong sheet:
 *   Col 0  – Test Case ID
 *   Col 1  – Objective
 *   Col 2  – Technique
 *   Col 3  – Steps
 *   Col 4  – Input Data
 *   Col 5  – Expected Result
 *
 * Chỉ đọc các dòng có Test Case ID bắt đầu bằng "TC-" để bỏ qua header / metadata.
 */
public class ExcelReader {

    private final String filePath;

    public ExcelReader(String filePath) {
        this.filePath = filePath;
    }

    /**
     * Đọc tất cả test case từ sheet đầu tiên của file Excel.
     *
     * @return danh sách TestCase (không bao gồm header / dòng trống)
     * @throws IOException nếu không mở được file
     */
    public List<TestCase> readTestCases() throws IOException {
        List<TestCase> testCases = new ArrayList<>();

        try (FileInputStream fis = new FileInputStream(filePath);
             Workbook workbook = new XSSFWorkbook(fis)) {

            // Lấy sheet đầu tiên
            Sheet sheet = workbook.getSheetAt(0);

            for (Row row : sheet) {
                // Bỏ qua dòng null hoặc dòng không có dữ liệu ở cột đầu
                if (row == null) continue;
                Cell idCell = row.getCell(0);
                if (idCell == null) continue;

                String tcId = getCellValue(idCell).trim();

                // Chỉ xử lý dòng có ID bắt đầu bằng "TC-"
                if (!tcId.startsWith("TC-")) continue;

                String objective     = getCellValue(row.getCell(1));
                String technique     = getCellValue(row.getCell(2));
                String steps         = getCellValue(row.getCell(3));
                String inputData     = getCellValue(row.getCell(4));
                String expectedResult= getCellValue(row.getCell(5));

                TestCase tc = new TestCase(
                        tcId, objective, technique,
                        steps, inputData, expectedResult,
                        row.getRowNum()   // 0-based row index
                );
                testCases.add(tc);
            }
        }

        return testCases;
    }

    // -----------------------------------------------------------------
    // Helper: đọc giá trị cell dưới dạng String an toàn
    // -----------------------------------------------------------------

    private String getCellValue(Cell cell) {
        if (cell == null) return "";
        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    return cell.getLocalDateTimeCellValue().toString();
                }
                // Trả về số nguyên nếu không có phần thập phân
                double d = cell.getNumericCellValue();
                if (d == Math.floor(d)) {
                    return String.valueOf((long) d);
                }
                return String.valueOf(d);
            case BOOLEAN:
                return String.valueOf(cell.getBooleanCellValue());
            case FORMULA:
                // Đọc kết quả được cache của formula cell
                try {
                    return cell.getStringCellValue();
                } catch (Exception e) {
                    try {
                        double val = cell.getNumericCellValue();
                        if (val == Math.floor(val)) return String.valueOf((long) val);
                        return String.valueOf(val);
                    } catch (Exception ex) {
                        return "";
                    }
                }
            case BLANK:
            default:
                return "";
        }
    }
}
