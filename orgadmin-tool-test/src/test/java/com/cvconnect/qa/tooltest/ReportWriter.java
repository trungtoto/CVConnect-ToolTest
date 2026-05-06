package com.cvconnect.qa.tooltest;

import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

final class ReportWriter {
    void writeAll(List<ToolTestResult> results) {
        try {
            Files.createDirectories(PathsConfig.REPORT_DIR);
            Files.createDirectories(PathsConfig.SCREENSHOT_DIR);
            writeCsv(results);
            writeHtml(results);
            updateWorkbook(results);
        } catch (IOException exception) {
            throw new RuntimeException("Unable to write tool test reports", exception);
        }
    }

    private void writeCsv(List<ToolTestResult> results) throws IOException {
        Path reportPath = PathsConfig.REPORT_DIR.resolve("tool-test-results.csv");
        StringBuilder csv = new StringBuilder();
        csv.append('\uFEFF');
        csv.append("Group,ID Test case,Objective,Input data,Expected result (UI),Expected result (Database),")
                .append("Actual result (UI),Actual result (Database),Rollback,Result,Note,Tester,Screenshot\n");
        for (ToolTestResult result : results) {
            ToolTestCase c = result.testCase();
            csv.append(row(
                    c.group(), c.id(), c.sourceSystemTc(), c.inputData(), c.expectedUi(), c.expectedDatabase(),
                    result.actualUi(), result.actualDatabase(), c.rollback(), result.result(), result.note(),
                    c.tester(), result.screenshot()
            ));
        }
        Files.writeString(reportPath, csv.toString(), StandardCharsets.UTF_8);
    }

    private String row(String... values) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                builder.append(',');
            }
            builder.append(csvValue(values[i]));
        }
        return builder.append('\n').toString();
    }

    private String csvValue(String value) {
        String safe = value == null ? "" : value;
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }

    private void writeHtml(List<ToolTestResult> results) throws IOException {
        int pass = (int) results.stream().filter(r -> "Pass".equals(r.result())).count();
        int fail = (int) results.stream().filter(r -> "Fail".equals(r.result())).count();
        int error = (int) results.stream().filter(r -> "Error".equals(r.result())).count();
        StringBuilder rows = new StringBuilder();
        for (ToolTestResult result : results) {
            ToolTestCase c = result.testCase();
            rows.append("<tr>")
                    .append(td(c.group()))
                    .append(td(c.id()))
                    .append(td(c.sourceSystemTc()))
                    .append(td(c.inputData()))
                    .append(td(result.actualUi()))
                    .append(td(result.actualDatabase()))
                    .append(td(result.result()))
                    .append(td(result.note()))
                    .append(td(c.tester()))
                    .append("<td><a href=\"").append(html(result.screenshot())).append("\">screenshot</a></td>")
                    .append("</tr>\n");
        }
        String html = """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                  <meta charset="UTF-8" />
                  <title>OrgAdmin Tool Test Report</title>
                  <style>
                    body { font-family: Arial, sans-serif; margin: 24px; color: #1f2937; }
                    table { border-collapse: collapse; width: 100%%; }
                    th, td { border: 1px solid #cbd5e1; padding: 8px; vertical-align: top; }
                    th { background: #e2e8f0; }
                    .summary { display: flex; gap: 16px; margin-bottom: 16px; }
                    .card { border: 1px solid #cbd5e1; border-radius: 8px; padding: 12px 16px; min-width: 120px; }
                  </style>
                </head>
                <body>
                  <h1>OrgAdmin Tool Test Report</h1>
                  <p>Tool: Selenium WebDriver for Java + JUnit 5. Generated at %s.</p>
                  <div class="summary">
                    <div class="card"><strong>Total</strong><div>%d</div></div>
                    <div class="card"><strong>Pass</strong><div>%d</div></div>
                    <div class="card"><strong>Fail</strong><div>%d</div></div>
                    <div class="card"><strong>Error</strong><div>%d</div></div>
                  </div>
                  <table>
                    <thead>
                      <tr>
                        <th>Group</th><th>ID Test case</th><th>Objective</th><th>Input data</th>
                        <th>Actual result (UI)</th><th>Actual result (Database)</th><th>Result</th>
                        <th>Note</th><th>Tester</th><th>Screenshot</th>
                      </tr>
                    </thead>
                    <tbody>
                %s
                    </tbody>
                  </table>
                </body>
                </html>
                """.formatted(
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
                results.size(), pass, fail, error, rows
        );
        Files.writeString(PathsConfig.REPORT_DIR.resolve("tool-test-report.html"), html, StandardCharsets.UTF_8);
    }

    private String td(String value) {
        return "<td>" + html(value) + "</td>";
    }

    private String html(String value) {
        return (value == null ? "" : value)
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }

    private void updateWorkbook(List<ToolTestResult> results) throws IOException {
        if (!Files.exists(PathsConfig.WORKBOOK_PATH)) {
            return;
        }
        Path target = PathsConfig.WORKBOOK_PATH;
        try (Workbook workbook = new XSSFWorkbook(Files.newInputStream(PathsConfig.WORKBOOK_PATH))) {
            org.apache.poi.ss.usermodel.Sheet sheet = workbook.getSheet("Tool Test");
            if (sheet == null) {
                return;
            }
            fillWorkbook(sheet, workbook, results);
            try (OutputStream output = Files.newOutputStream(target)) {
                workbook.write(output);
            } catch (IOException locked) {
                Path fallback = PathsConfig.REPORT_DIR.resolve("SQA-tool-test-updated.xlsx");
                try (OutputStream output = Files.newOutputStream(fallback)) {
                    workbook.write(output);
                }
            }
        }
    }

    private void fillWorkbook(org.apache.poi.ss.usermodel.Sheet sheet, Workbook workbook, List<ToolTestResult> results) {
        int pass = (int) results.stream().filter(r -> "Pass".equals(r.result())).count();
        int fail = (int) results.stream().filter(r -> "Fail".equals(r.result()) || "Error".equals(r.result())).count();
        set(sheet, 0, 1, "Candidate profile and recruitment management system for enterprise");
        set(sheet, 1, 1, "OrgAdmin administrative and human resource management");
        set(sheet, 2, 1, "Selenium WebDriver (Java) + JUnit 5 + Docker DB Validation");
        set(sheet, 6, 0, results.size());
        set(sheet, 6, 2, pass);
        set(sheet, 6, 3, fail);
        set(sheet, 6, 4, 0);
        set(sheet, 7, 0, "Execution note");
        set(sheet, 7, 1, "Automated through Java Selenium WebDriver and JUnit 5; test data loaded from CSV; UI checked through QA harness; DB checked in PostgreSQL/MySQL Docker containers; rollback executed where required.");

        CellStyle normal = style(workbook, false, IndexedColors.WHITE.getIndex(), HorizontalAlignment.LEFT);
        CellStyle centered = style(workbook, false, IndexedColors.WHITE.getIndex(), HorizontalAlignment.CENTER);
        CellStyle group = style(workbook, true, IndexedColors.ROSE.getIndex(), HorizontalAlignment.CENTER);

        for (int r = 10; r <= Math.max(sheet.getLastRowNum(), 90); r++) {
            Row row = row(sheet, r);
            for (int c = 0; c < 11; c++) {
                Cell cell = cell(row, c);
                cell.setBlank();
                cell.setCellStyle(normal);
            }
        }

        int rowIndex = 10;
        String currentGroup = "";
        int groupNumber = 1;
        for (ToolTestResult result : results) {
            if (!result.testCase().group().equals(currentGroup)) {
                currentGroup = result.testCase().group();
                Row row = row(sheet, rowIndex++);
                for (int c = 0; c < 11; c++) {
                    Cell cell = cell(row, c);
                    if (c == 0) {
                        cell.setCellValue(groupNumber++);
                    } else if (c == 1) {
                        cell.setCellValue(currentGroup);
                    } else {
                        cell.setCellValue("");
                    }
                    cell.setCellStyle(group);
                }
            }
            Row row = row(sheet, rowIndex++);
            String[] values = {
                    result.testCase().id(), result.testCase().sourceSystemTc(), result.testCase().inputData(),
                    result.testCase().expectedUi(), result.testCase().expectedDatabase(), result.actualUi(),
                    result.actualDatabase(), result.testCase().rollback(), result.result(), result.note(),
                    result.testCase().tester()
            };
            for (int c = 0; c < values.length; c++) {
                Cell cell = cell(row, c);
                cell.setCellValue(values[c]);
                cell.setCellStyle(c == 8 || c == 10 ? centered : normal);
            }
        }
    }

    private CellStyle style(Workbook workbook, boolean bold, short fill, HorizontalAlignment alignment) {
        CellStyle style = workbook.createCellStyle();
        style.setWrapText(true);
        style.setVerticalAlignment(VerticalAlignment.TOP);
        style.setAlignment(alignment);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setFillForegroundColor(fill);
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        Font font = workbook.createFont();
        font.setFontName("Times New Roman");
        font.setFontHeightInPoints((short) 11);
        font.setBold(bold);
        style.setFont(font);
        return style;
    }

    private void set(org.apache.poi.ss.usermodel.Sheet sheet, int rowIndex, int columnIndex, String value) {
        cell(row(sheet, rowIndex), columnIndex).setCellValue(value);
    }

    private void set(org.apache.poi.ss.usermodel.Sheet sheet, int rowIndex, int columnIndex, int value) {
        cell(row(sheet, rowIndex), columnIndex).setCellValue(value);
    }

    private Row row(org.apache.poi.ss.usermodel.Sheet sheet, int rowIndex) {
        Row row = sheet.getRow(rowIndex);
        return row == null ? sheet.createRow(rowIndex) : row;
    }

    private Cell cell(Row row, int columnIndex) {
        Cell cell = row.getCell(columnIndex);
        return cell == null ? row.createCell(columnIndex) : cell;
    }
}
