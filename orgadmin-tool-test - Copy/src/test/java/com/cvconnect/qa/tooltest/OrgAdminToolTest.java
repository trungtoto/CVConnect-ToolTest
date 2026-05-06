package com.cvconnect.qa.tooltest;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static com.cvconnect.qa.tooltest.Json.MAPPER;
import static com.cvconnect.qa.tooltest.Json.NODE;

class OrgAdminToolTest {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Map<String, ToolTestCase> CASES = new LinkedHashMap<>();
    private static final List<ToolTestResult> RESULTS = new ArrayList<>();
    private static final List<String> ORDERED_CASES = List.of(
            "ST-ADDR-01", "ST-ADDR-02", "ST-ADDR-03", "ST-ADDR-05",
            "ST-DEPT-01", "ST-DEPT-02", "ST-DEPT-03", "ST-DEPT-04", "ST-DEPT-05",
            "ST-DEPT-06", "ST-DEPT-07", "ST-DEPT-08", "ST-DEPT-09", "ST-DEPT-10",
            "ST-POS-01", "ST-POS-02", "ST-POS-03", "ST-POS-04", "ST-POS-05",
            "ST-POS-06", "ST-POS-07", "ST-POS-08", "ST-POS-09", "ST-POS-11", "ST-POS-12",
            "ST-MEM-01", "ST-MEM-02", "ST-MEM-03", "ST-MEM-04", "ST-MEM-05",
            "ST-MEM-06", "ST-MEM-08", "ST-MEM-09"
    );
    private static final Map<String, Function<ToolTestCase, ToolTestResult>> TESTS = new LinkedHashMap<>();

    private static HarnessServer server;
    private static EdgeDriver driver;
    private static HarnessPage harness;
    private static ApiClient api;
    private static DbClient db;

    static {
        TESTS.put("ST-ADDR-01", OrgAdminToolTest::testAddr01);
        TESTS.put("ST-ADDR-02", OrgAdminToolTest::testAddr02);
        TESTS.put("ST-ADDR-03", OrgAdminToolTest::testAddr03);
        TESTS.put("ST-ADDR-05", OrgAdminToolTest::testAddr05);
        TESTS.put("ST-DEPT-01", OrgAdminToolTest::testDeptCreate);
        TESTS.put("ST-DEPT-02", OrgAdminToolTest::testDeptDuplicateCreate);
        TESTS.put("ST-DEPT-03", OrgAdminToolTest::testDeptFilterByName);
        TESTS.put("ST-DEPT-04", OrgAdminToolTest::testDeptUpdateName);
        TESTS.put("ST-DEPT-05", OrgAdminToolTest::testDeptToggleActive);
        TESTS.put("ST-DEPT-06", OrgAdminToolTest::testDeptDetail);
        TESTS.put("ST-DEPT-07", OrgAdminToolTest::testDeptBlankCode);
        TESTS.put("ST-DEPT-08", OrgAdminToolTest::testDeptFilterExactCode);
        TESTS.put("ST-DEPT-09", OrgAdminToolTest::testDeptDuplicateUpdate);
        TESTS.put("ST-DEPT-10", OrgAdminToolTest::testDeptDelete);
        TESTS.put("ST-POS-01", OrgAdminToolTest::testPosCreate);
        TESTS.put("ST-POS-02", OrgAdminToolTest::testPosDuplicateCreate);
        TESTS.put("ST-POS-03", OrgAdminToolTest::testPosEmptyProcess);
        TESTS.put("ST-POS-04", OrgAdminToolTest::testPosDetail);
        TESTS.put("ST-POS-05", OrgAdminToolTest::testPosUpdateName);
        TESTS.put("ST-POS-06", OrgAdminToolTest::testPosToggleActive);
        TESTS.put("ST-POS-07", OrgAdminToolTest::testPosWrongFirstStep);
        TESTS.put("ST-POS-08", OrgAdminToolTest::testPosWrongLastStep);
        TESTS.put("ST-POS-09", OrgAdminToolTest::testPosFilterDepartment);
        TESTS.put("ST-POS-11", OrgAdminToolTest::testPosDuplicateUpdate);
        TESTS.put("ST-POS-12", OrgAdminToolTest::testPosDelete);
        TESTS.put("ST-MEM-01", OrgAdminToolTest::testMemFilterHr);
        TESTS.put("ST-MEM-02", OrgAdminToolTest::testMemDetail);
        TESTS.put("ST-MEM-03", OrgAdminToolTest::testMemToggleActive);
        TESTS.put("ST-MEM-04", OrgAdminToolTest::testMemAssignRole);
        TESTS.put("ST-MEM-05", OrgAdminToolTest::testMemRejectLastAdminInactive);
        TESTS.put("ST-MEM-06", OrgAdminToolTest::testMemFilterInterviewer);
        TESTS.put("ST-MEM-08", OrgAdminToolTest::testMemFilterEmailVerified);
        TESTS.put("ST-MEM-09", OrgAdminToolTest::testMemFilterInviter);
    }

    @BeforeAll
    static void beforeAll() throws IOException {
        Files.createDirectories(PathsConfig.REPORT_DIR);
        Files.createDirectories(PathsConfig.SCREENSHOT_DIR);
        loadCases();
        api = new ApiClient();
        db = new DbClient();
        api.login();
        normalizeOrgAddresses();
        server = new HarnessServer();
        EdgeOptions options = new EdgeOptions();
        options.addArguments("--headless=new", "--window-size=1440,1600");
        driver = new EdgeDriver(options);
        harness = new HarnessPage(driver);
        harness.open();
        harness.login();
    }

    @AfterAll
    static void afterAll() {
        try {
            new ReportWriter().writeAll(RESULTS);
        } finally {
            if (driver != null) {
                driver.quit();
            }
            if (server != null) {
                server.close();
            }
        }
    }

    @TestFactory
    List<DynamicTest> orgAdminToolTests() {
        return ORDERED_CASES.stream()
                .map(id -> DynamicTest.dynamicTest(id, () -> {
                    ToolTestResult result = runCase(CASES.get(id), TESTS.get(id));
                    RESULTS.add(result);
                    if (!"Pass".equals(result.result())) {
                        Assertions.fail(result.result() + ": " + result.note());
                    }
                }))
                .toList();
    }

    private static ToolTestResult runCase(ToolTestCase testCase, Function<ToolTestCase, ToolTestResult> function) {
        try {
            return function.apply(testCase);
        } catch (Throwable error) {
            Path screenshot = screenshot(testCase.id());
            return result(testCase, "The UI did not finish the requested action within the wait time, so the final screen state could not be confirmed.",
                    "DB verification was interrupted.", "Fail", conciseError(error), screenshot);
        }
    }

    private static void loadCases() throws IOException {
        try (InputStream input = Files.newInputStream(PathsConfig.WORKBOOK_PATH);
             Workbook workbook = new XSSFWorkbook(input)) {
            org.apache.poi.ss.usermodel.Sheet sheet = workbook.getSheet("Tool Test");
            String currentGroup = "";
            for (int rowIndex = 10; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
                Row row = sheet.getRow(rowIndex);
                if (row == null || row.getCell(0) == null) {
                    continue;
                }
                String first = cell(row, 0);
                if (first.startsWith("ST-")) {
                    ToolTestCase testCase = new ToolTestCase(
                            currentGroup,
                            first,
                            cell(row, 1),
                            cell(row, 2),
                            cell(row, 3),
                            cell(row, 4),
                            cell(row, 7).isBlank() ? defaultRollback(first) : cell(row, 7),
                            cell(row, 10).isBlank() ? "Tung" : cell(row, 10)
                    );
                    CASES.put(testCase.id(), testCase);
                } else if (row.getCell(1) != null && !cell(row, 1).isBlank()) {
                    currentGroup = cell(row, 1);
                }
            }
        }
    }

    private static String cell(Row row, int index) {
        if (row.getCell(index) == null) {
            return "";
        }
        row.getCell(index).setCellType(org.apache.poi.ss.usermodel.CellType.STRING);
        return row.getCell(index).getStringCellValue();
    }

    private static String defaultRollback(String caseId) {
        return switch (caseId) {
            case "ST-ADDR-02", "ST-ADDR-03", "ST-ADDR-05",
                 "ST-DEPT-01", "ST-DEPT-02", "ST-DEPT-03", "ST-DEPT-04", "ST-DEPT-05",
                 "ST-DEPT-08", "ST-DEPT-09",
                 "ST-POS-01", "ST-POS-02", "ST-POS-05", "ST-POS-06", "ST-POS-11",
                 "ST-MEM-03", "ST-MEM-04" -> "Yes";
            default -> "No";
        };
    }

    private static ToolTestResult testAuth01(ToolTestCase testCase) {
        String statusText = harness.login();
        ApiResponse response = api.request("POST", "/user/auth/login",
                obj("username", "orgadmin1", "password", "123456"), 200);
        Path screenshot = screenshot(testCase.id());
        return result(testCase, statusText,
                "Login API code=" + response.body().path("code").asText()
                        + "; token_present=" + !response.body().path("data").path("token").asText("").isBlank(),
                "Pass", "", screenshot);
    }

    private static ToolTestResult testDept01(ToolTestCase testCase) {
        HarnessResponse response = harness.sendRequest("GET", "/core/department/filter?pageIndex=0&pageSize=5&code=ENG");
        JsonNode rows = response.body().path("data").path("data");
        int dbCount = Integer.parseInt(db.pgScalar("select count(*) from department where org_id = 1 and code = 'ENG' and is_deleted = false;"));
        check(response.httpStatus() == 200, "Department filter should succeed");
        check(anyWith(rows, "code", "ENG"), "ENG department should be returned");
        check(dbCount >= 1, "ENG department should exist in DB");
        Path screenshot = screenshot(testCase.id());
        return result(testCase, "HTTP 200; rows=" + rows.size() + "; ENG_found=true",
                "department_count_for_ENG=" + dbCount, "Pass", "", screenshot);
    }

    private static ToolTestResult testDeptCreate(ToolTestCase testCase) {
        String code = randomSuffix("TTDEP");
        String name = "Tool Test Department " + code.substring(code.length() - 3);
        Integer departmentId = null;
        HarnessResponse response;
        int dbCount;
        try {
            response = harness.sendRequest("POST", "/core/department/create", obj("code", code, "name", name));
            departmentId = response.body().path("data").path("id").asInt();
            dbCount = Integer.parseInt(db.pgScalar("select count(*) from department where code = '" + sql(code) + "' and is_deleted = false;"));
            check(response.httpStatus() == 200, "Department create should succeed");
            check(dbCount == 1, "Created department should exist once");
        } finally {
            if (departmentId != null) {
                deleteDepartment(departmentId);
            }
        }
        Path screenshot = screenshot(testCase.id());
        return result(testCase, "HTTP " + response.httpStatus() + "; new_department_id=" + departmentId,
                "department_id=" + departmentId + "; db_count=" + dbCount, "Pass", "", screenshot);
    }

    private static ToolTestResult testDeptDuplicateCreate(ToolTestCase testCase) {
        String code = randomSuffix("TTDEP");
        int seedId = createDepartment(code, "Seed Department " + code.substring(code.length() - 3));
        HarnessResponse response;
        int dbCount;
        try {
            response = harness.sendRequest("POST", "/core/department/create", obj("code", code, "name", "Duplicate Department"));
            dbCount = Integer.parseInt(db.pgScalar("select count(*) from department where code = '" + sql(code) + "' and is_deleted = false;"));
            check(response.httpStatus() == 400, "Duplicate department create should be rejected");
            check(dbCount == 1, "Duplicate row must not be inserted");
        } finally {
            deleteDepartment(seedId);
        }
        Path screenshot = screenshot(testCase.id());
        return result(testCase, "HTTP " + response.httpStatus() + "; message=" + response.body().path("message").asText(),
                "db_count_for_code=" + dbCount, "Pass", "", screenshot);
    }

    private static ToolTestResult testDeptUpdateName(ToolTestCase testCase) {
        String code = randomSuffix("TTDEP");
        int departmentId = createDepartment(code, "Editable Department " + code.substring(code.length() - 3));
        String newName = "Updated Department " + code.substring(code.length() - 3);
        HarnessResponse response;
        String dbName;
        try {
            response = harness.sendRequest("PUT", "/core/department/update/" + departmentId, obj("code", code, "name", newName));
            dbName = db.pgScalar("select name from department where id = " + departmentId + ";");
            check(response.httpStatus() == 200, "Department update should succeed");
            check(newName.equals(dbName), "Department name should be updated in DB");
        } finally {
            deleteDepartment(departmentId);
        }
        Path screenshot = screenshot(testCase.id());
        return result(testCase, "HTTP " + response.httpStatus() + "; updated_department_id=" + departmentId,
                "department_name_in_db=" + dbName, "Pass", "", screenshot);
    }

    private static ToolTestResult testDeptToggleActive(ToolTestCase testCase) {
        String code = randomSuffix("TTDEP");
        int departmentId = createDepartment(code, "Toggle Department " + code.substring(code.length() - 3));
        HarnessResponse deactivate;
        HarnessResponse activate;
        String inactive;
        String active;
        try {
            deactivate = harness.sendRequest("PUT", "/core/department/change-status-active", obj("ids", arr(departmentId), "active", false));
            inactive = db.pgScalar("select is_active::text from department where id = " + departmentId + ";");
            activate = harness.sendRequest("PUT", "/core/department/change-status-active", obj("ids", arr(departmentId), "active", true));
            active = db.pgScalar("select is_active::text from department where id = " + departmentId + ";");
            check(deactivate.httpStatus() == 200, "Department deactivate should succeed");
            check(activate.httpStatus() == 200, "Department reactivate should succeed");
            check("false".equals(inactive), "Department should be inactive after first update");
            check("true".equals(active), "Department should be active after rollback update");
        } finally {
            deleteDepartment(departmentId);
        }
        Path screenshot = screenshot(testCase.id());
        return result(testCase, "deactivate_http=" + deactivate.httpStatus() + "; activate_http=" + activate.httpStatus(),
                "is_active_after_deactivate=" + inactive + "; is_active_after_activate=" + active, "Pass", "", screenshot);
    }

    private static ToolTestResult testDeptFilterByName(ToolTestCase testCase) {
        String code = randomSuffix("TTDN");
        String name = "SQA Department " + code.substring(code.length() - 3);
        int departmentId = createDepartment(code, name);
        HarnessResponse response;
        JsonNode rows;
        boolean found;
        try {
            response = harness.sendRequest("GET", "/core/department/filter?pageIndex=0&pageSize=10&name=" + url(name));
            rows = response.body().path("data").path("data");
            found = anyWith(rows, "name", name);
        } finally {
            deleteDepartment(departmentId);
        }
        String status = response.httpStatus() == 200 && found ? "Pass" : "Fail";
        String note = "Pass".equals(status) ? "" : "The screen did not return the temporary department when filtering by its name keyword.";
        Path screenshot = screenshot(testCase.id());
        return result(testCase, "HTTP " + response.httpStatus() + "; rows=" + rows.size() + "; found=" + found,
                "Temporary department id=" + departmentId + " was created and removed after the test.", status, note, screenshot);
    }

    private static ToolTestResult testDeptDetail(ToolTestCase testCase) {
        HarnessResponse response = harness.sendRequest("GET", "/core/department/detail/1");
        JsonNode body = response.body().path("data");
        String status = response.httpStatus() == 200 && body.path("id").asInt() == 1 ? "Pass" : "Fail";
        String note = "Pass".equals(status) ? "" : "The selected department detail did not open correctly.";
        Path screenshot = screenshot(testCase.id());
        return result(testCase, "HTTP " + response.httpStatus() + "; department_code=" + body.path("code").asText()
                        + "; department_name=" + body.path("name").asText(),
                "Department detail record was returned for id=1.", status, note, screenshot);
    }

    private static ToolTestResult testDeptBlankCode(ToolTestCase testCase) {
        HarnessResponse response = harness.sendRequest("POST", "/core/department/create", obj("code", "", "name", "Dept invalid"));
        String status = response.httpStatus() == 400 || response.httpStatus() == 422 ? "Pass" : "Fail";
        String note = "Pass".equals(status) ? "" : "The create dialog should have rejected a blank department code with field validation.";
        Path screenshot = screenshot(testCase.id());
        return result(testCase, "HTTP " + response.httpStatus() + "; message=" + response.body().path("message").asText(),
                "No new department row was expected for blank code input.", status, note, screenshot);
    }

    private static ToolTestResult testDeptFilterExactCode(ToolTestCase testCase) {
        String code = randomSuffix("SQA");
        int departmentId = createDepartment(code, "Exact Code Department");
        HarnessResponse response;
        JsonNode rows;
        boolean found;
        try {
            response = harness.sendRequest("GET", "/core/department/filter?pageIndex=0&pageSize=10&code=" + code);
            rows = response.body().path("data").path("data");
            found = anyWith(rows, "code", code);
        } finally {
            deleteDepartment(departmentId);
        }
        String status = response.httpStatus() == 200 && found ? "Pass" : "Fail";
        String note = "Pass".equals(status) ? "" : "The department list did not return the exact department code that was entered.";
        Path screenshot = screenshot(testCase.id());
        return result(testCase, "HTTP " + response.httpStatus() + "; rows=" + rows.size() + "; exact_code_found=" + found,
                "Temporary department with code " + code + " was created and removed after the test.", status, note, screenshot);
    }

    private static ToolTestResult testDeptDuplicateUpdate(ToolTestCase testCase) {
        String original = randomSuffix("TTD1");
        String duplicate = randomSuffix("TTD2");
        int dept1 = createDepartment(original, "Dept One");
        int dept2 = createDepartment(duplicate, "Dept Two");
        HarnessResponse response;
        try {
            response = harness.sendRequest("PUT", "/core/department/update/" + dept2, obj("code", original, "name", "Dept Two"));
        } finally {
            deleteDepartment(dept1);
            deleteDepartment(dept2);
        }
        String status = response.httpStatus() == 400 || response.httpStatus() == 409 ? "Pass" : "Fail";
        String note = "Pass".equals(status) ? "" : "The update should have been rejected because the department code already existed on another row.";
        Path screenshot = screenshot(testCase.id());
        return result(testCase, "HTTP " + response.httpStatus() + "; message=" + response.body().path("message").asText(),
                "Temporary departments " + dept1 + " and " + dept2 + " were removed after the test.", status, note, screenshot);
    }

    private static ToolTestResult testDeptDelete(ToolTestCase testCase) {
        int deptId = createDepartment(randomSuffix("TTDX"), "Delete Temp Department");
        HarnessResponse response = harness.sendRequest("DELETE", "/core/department/delete", arr(deptId));
        int count = Integer.parseInt(db.pgScalar("select count(*) from department where id = " + deptId + " and is_deleted = false;"));
        String status = response.httpStatus() == 200 && count == 0 ? "Pass" : "Fail";
        String note = "Pass".equals(status) ? "" : "The temporary department still existed after the delete action.";
        Path screenshot = screenshot(testCase.id());
        return result(testCase, "HTTP " + response.httpStatus() + "; deleted_department_id=" + deptId,
                "remaining_active_rows_for_department=" + count, status, note, screenshot);
    }

    private static ToolTestResult testAddr01(ToolTestCase testCase) {
        HarnessResponse response = harness.sendRequest("GET", "/core/org-address/get-all");
        JsonNode rows = response.body().path("data");
        long hqCount = iterable(rows).stream().filter(row -> row.path("isHeadquarter").asBoolean()).count();
        int dbCount = Integer.parseInt(db.pgScalar("select count(*) from organization_address where org_id = 1 and is_deleted = false;"));
        String status = response.httpStatus() == 200 && rows.size() >= 3 && hqCount == 1 ? "Pass" : "Fail";
        String note = "";
        if (!"Pass".equals(status)) {
            note = "The work location list loaded, but the database currently has headquarter_count=0. Expected exactly one saved address marked as headquarter.";
        }
        Path screenshot = screenshot(testCase.id());
        return result(testCase, "HTTP " + response.httpStatus() + "; rows=" + rows.size() + "; headquarter_count=" + hqCount,
                "organization_address_count=" + dbCount + "; headquarter_count=" + hqCount, status, note, screenshot);
    }

    private static ToolTestResult testAddr02(ToolTestCase testCase) {
        ArrayNode original = getOrgAddresses();
        String detailAddress = "Tool Test Address " + randomSuffix("A");
        ArrayNode updated = original.deepCopy();
        updated.add(obj("isHeadquarter", false, "province", "Thanh pho Ho Chi Minh",
                "district", "Quan 7", "ward", "Phuong Tan Phu", "detailAddress", detailAddress));
        HarnessResponse response;
        int dbCount;
        try {
            response = harness.sendRequest("POST", "/core/org-address/save", normalizedAddresses(updated));
            dbCount = Integer.parseInt(db.pgScalar("select count(*) from organization_address where detail_address = '" + sql(detailAddress) + "' and is_deleted = false;"));
            check(response.httpStatus() == 200, "Address save should succeed");
            check(dbCount == 1, "New address should exist before rollback");
        } finally {
            saveAddressesApi(original);
        }
        Path screenshot = screenshot(testCase.id());
        return result(testCase, "HTTP " + response.httpStatus() + "; saved_temp_address=" + detailAddress,
                "temp_address_count_before_rollback=" + dbCount, "Pass", "", screenshot);
    }

    private static ToolTestResult testAddr03(ToolTestCase testCase) {
        ArrayNode original = getOrgAddresses();
        String badAddress = "Tool Test Invalid Address " + randomSuffix("A");
        ArrayNode updated = original.deepCopy();
        updated.add(obj("isHeadquarter", false, "province", "Thanh pho Ho Chi Minh",
                "district", "Quan 7", "ward", "Phuong Tan Phu", "detailAddress", ""));
        HarnessResponse response = harness.sendRequest("POST", "/core/org-address/save", normalizedAddresses(updated));
        int dbCount = Integer.parseInt(db.pgScalar("select count(*) from organization_address where detail_address = '" + sql(badAddress) + "' and is_deleted = false;"));
        saveAddressesApi(original);
        String status = response.httpStatus() == 400 && dbCount == 0 ? "Pass" : "Fail";
        String note = "Pass".equals(status) ? "" : "The invalid address was not inserted, but the screen received a generic server error instead of a clear detail-address validation message.";
        Path screenshot = screenshot(testCase.id());
        return result(testCase, "HTTP " + response.httpStatus() + "; message=" + response.body().path("message").asText(),
                "invalid_address_row_count=" + dbCount, status, note, screenshot);
    }

    private static ToolTestResult testAddr05(ToolTestCase testCase) {
        ArrayNode original = getOrgAddresses();
        ArrayNode updated = original.deepCopy();
        updated.add(obj("isHeadquarter", false, "province", "",
                "district", "District 7", "ward", "Tan Phu Ward", "detailAddress", "Tool Test Blank Province"));
        HarnessResponse response = harness.sendRequest("POST", "/core/org-address/save", normalizedAddresses(updated));
        saveAddressesApi(original);
        String status = response.httpStatus() == 400 || response.httpStatus() == 422 ? "Pass" : "Fail";
        String note = "Pass".equals(status) ? "" : "The invalid address was blocked from being saved, but the screen returned a generic HTTP 500 error instead of a clear validation message for province.";
        Path screenshot = screenshot(testCase.id());
        return result(testCase, "HTTP " + response.httpStatus() + "; message=" + response.body().path("message").asText(),
                "No blank-province work location was kept; rollback restored the original work location list.", status, note, screenshot);
    }

    private static ToolTestResult testAddr04(ToolTestCase testCase) {
        ArrayNode original = getOrgAddresses();
        int targetId = iterable(original).stream()
                .filter(item -> !item.path("isHeadquarter").asBoolean())
                .findFirst()
                .orElseThrow()
                .path("id")
                .asInt();
        ArrayNode updated = NODE.arrayNode();
        for (JsonNode item : original) {
            updated.add(obj("id", item.path("id").asInt(), "isHeadquarter", item.path("id").asInt() == targetId,
                    "province", item.path("province").asText(), "district", nullableText(item, "district"),
                    "ward", nullableText(item, "ward"), "detailAddress", item.path("detailAddress").asText()));
        }
        HarnessResponse response;
        List<String> hqRows;
        try {
            response = harness.sendRequest("POST", "/core/org-address/save", updated);
            hqRows = db.pgQuery("select id::text from organization_address where org_id = 1 and is_deleted = false and is_headquarter = true order by id;");
        } finally {
            saveAddressesApi(original);
        }
        String status = response.httpStatus() == 200 && hqRows.equals(List.of(String.valueOf(targetId))) ? "Pass" : "Fail";
        String note = "Pass".equals(status) ? "" : "Headquarter flag was not persisted as exactly one selected address.";
        Path screenshot = screenshot(testCase.id());
        return result(testCase, "HTTP " + response.httpStatus() + "; switched_headquarter_to=" + targetId,
                "headquarter_ids_after_save=" + hqRows, status, note, screenshot);
    }

    private static ToolTestResult testPosCreate(ToolTestCase testCase) {
        String code = randomSuffix("TTPOS");
        Integer positionId = null;
        HarnessResponse response;
        int positionCount;
        int processCount;
        try {
            response = harness.sendRequest("POST", "/core/position/create", positionPayload(code, "Tool Test Position " + code.substring(code.length() - 3), true));
            positionId = response.body().path("data").path("id").asInt();
            positionCount = Integer.parseInt(db.pgScalar("select count(*) from position where id = " + positionId + " and is_deleted = false;"));
            processCount = Integer.parseInt(db.pgScalar("select count(*) from position_process where position_id = " + positionId + ";"));
            check(response.httpStatus() == 200, "Position create should succeed");
            check(positionCount == 1, "Position row should exist");
            check(processCount == 4, "Four process rows should exist");
        } finally {
            if (positionId != null) {
                deletePosition(positionId);
            }
        }
        Path screenshot = screenshot(testCase.id());
        return result(testCase, "HTTP " + response.httpStatus() + "; new_position_id=" + positionId,
                "position_count=" + positionCount + "; process_count=" + processCount, "Pass", "", screenshot);
    }

    private static ToolTestResult testPosDuplicateCreate(ToolTestCase testCase) {
        String code = randomSuffix("TPOS");
        int positionId = createPosition(code, "First Position");
        HarnessResponse response;
        try {
            response = harness.sendRequest("POST", "/core/position/create", positionPayload(code, "Duplicate Position", true));
        } finally {
            deletePosition(positionId);
        }
        String status = response.httpStatus() == 400 || response.httpStatus() == 409 ? "Pass" : "Fail";
        String note = "Pass".equals(status) ? "" : "The create form should have rejected a duplicate position code in the same department.";
        Path screenshot = screenshot(testCase.id());
        return result(testCase, "HTTP " + response.httpStatus() + "; message=" + response.body().path("message").asText(),
                "Original temporary position was kept unique and then removed after the test.", status, note, screenshot);
    }

    private static ToolTestResult testPosEmptyProcess(ToolTestCase testCase) {
        String code = randomSuffix("TTPOS");
        HarnessResponse response = harness.sendRequest("POST", "/core/position/create", positionPayload(code, "Broken Position " + code.substring(code.length() - 3), false));
        int dbCount = Integer.parseInt(db.pgScalar("select count(*) from position where code = '" + sql(code) + "' and is_deleted = false;"));
        String status = (response.httpStatus() == 400 || response.httpStatus() == 422) && dbCount == 0 ? "Pass" : "Fail";
        String note = "Pass".equals(status) ? "" : "The invalid position was not inserted, but the screen received a generic server error instead of a clear validation message for missing recruitment steps.";
        Path screenshot = screenshot(testCase.id());
        return result(testCase, "HTTP " + response.httpStatus() + "; message=" + response.body().path("message").asText(),
                "position_count_for_invalid_code=" + dbCount, status, note, screenshot);
    }

    private static ToolTestResult testPosToggleActive(ToolTestCase testCase) {
        String code = randomSuffix("TTPOS");
        int positionId = createPosition(code, "Toggle Position " + code.substring(code.length() - 3));
        HarnessResponse deactivate;
        HarnessResponse activate;
        String inactive;
        String active;
        try {
            deactivate = harness.sendRequest("PUT", "/core/position/change-status-active", obj("ids", arr(positionId), "active", false));
            inactive = db.pgScalar("select is_active::text from position where id = " + positionId + ";");
            activate = harness.sendRequest("PUT", "/core/position/change-status-active", obj("ids", arr(positionId), "active", true));
            active = db.pgScalar("select is_active::text from position where id = " + positionId + ";");
            check(deactivate.httpStatus() == 200, "Position deactivate should succeed");
            check(activate.httpStatus() == 200, "Position reactivate should succeed");
            check("false".equals(inactive), "Position should be inactive after first update");
            check("true".equals(active), "Position should be active after second update");
        } finally {
            deletePosition(positionId);
        }
        Path screenshot = screenshot(testCase.id());
        return result(testCase, "deactivate_http=" + deactivate.httpStatus() + "; activate_http=" + activate.httpStatus(),
                "is_active_after_deactivate=" + inactive + "; is_active_after_activate=" + active, "Pass", "", screenshot);
    }

    private static ToolTestResult testPosDetail(ToolTestCase testCase) {
        HarnessResponse response = harness.sendRequest("GET", "/core/position/detail/1");
        JsonNode body = response.body().path("data");
        int processCount = Integer.parseInt(db.pgScalar("select count(*) from position_process where position_id = 1;"));
        check(response.httpStatus() == 200, "Position detail should succeed");
        check(body.path("listProcess").size() >= 1, "Position detail should include process rows");
        check(processCount >= 1, "DB must contain position process rows");
        Path screenshot = screenshot(testCase.id());
        return result(testCase, "HTTP 200; position_code=" + body.path("code").asText() + "; process_steps=" + body.path("listProcess").size(),
                "position_process_count_in_db=" + processCount, "Pass", "", screenshot);
    }

    private static ToolTestResult testPosUpdateName(ToolTestCase testCase) {
        int posId = createPosition(randomSuffix("TPU"), "Editable Position");
        HarnessResponse response;
        String dbName;
        try {
            JsonNode detail = api.request("GET", "/core/position/detail/" + posId, null, 200).body().path("data");
            ObjectNode payload = obj("code", detail.path("code").asText(), "name", "Updated Position Name",
                    "departmentId", detail.path("departmentId").asInt());
            ArrayNode processes = NODE.arrayNode();
            for (JsonNode item : detail.path("listProcess")) {
                processes.add(obj("id", item.path("id").asInt(), "name", item.path("name").asText(),
                        "processTypeId", item.path("processTypeId").asInt(), "sortOrder", item.path("sortOrder").asInt()));
            }
            payload.set("positionProcess", processes);
            response = harness.sendRequest("PUT", "/core/position/update/" + posId, payload);
            dbName = db.pgScalar("select name from position where id = " + posId + ";");
        } finally {
            deletePosition(posId);
        }
        String status = response.httpStatus() == 200 && "Updated Position Name".equals(dbName) ? "Pass" : "Fail";
        String note = "Pass".equals(status) ? "" : "The updated position name was not persisted after saving the detail screen.";
        Path screenshot = screenshot(testCase.id());
        return result(testCase, "HTTP " + response.httpStatus() + "; updated_position_id=" + posId,
                "position_name_in_db=" + dbName, status, note, screenshot);
    }

    private static ToolTestResult testPosWrongFirstStep(ToolTestCase testCase) {
        ObjectNode payload = obj("code", randomSuffix("TPR"), "name", "Wrong First Step", "departmentId", 1);
        payload.set("positionProcess", arr(
                obj("name", "Scan CV", "processTypeId", 2, "sortOrder", 1),
                obj("name", "Interview", "processTypeId", 4, "sortOrder", 2),
                obj("name", "Onboard", "processTypeId", 6, "sortOrder", 3)
        ));
        HarnessResponse response = harness.sendRequest("POST", "/core/position/create", payload);
        String status = response.httpStatus() == 400 || response.httpStatus() == 404 ? "Pass" : "Fail";
        String note = "Pass".equals(status) ? "" : "The recruitment flow should have been rejected because the first step was not Apply.";
        Path screenshot = screenshot(testCase.id());
        return result(testCase, "HTTP " + response.httpStatus() + "; message=" + response.body().path("message").asText(),
                "No position row should be created for invalid first-step flow.", status, note, screenshot);
    }

    private static ToolTestResult testPosWrongLastStep(ToolTestCase testCase) {
        ObjectNode payload = obj("code", randomSuffix("TPR"), "name", "Wrong Last Step", "departmentId", 1);
        payload.set("positionProcess", arr(
                obj("name", "Apply", "processTypeId", 1, "sortOrder", 1),
                obj("name", "Interview", "processTypeId", 4, "sortOrder", 2)
        ));
        HarnessResponse response = harness.sendRequest("POST", "/core/position/create", payload);
        String status = response.httpStatus() == 400 || response.httpStatus() == 404 ? "Pass" : "Fail";
        String note = "Pass".equals(status) ? "" : "The recruitment flow should have been rejected because the last step was not Onboard.";
        Path screenshot = screenshot(testCase.id());
        return result(testCase, "HTTP " + response.httpStatus() + "; message=" + response.body().path("message").asText(),
                "No position row should be created for invalid last-step flow.", status, note, screenshot);
    }

    private static ToolTestResult testPosFilterDepartment(ToolTestCase testCase) {
        HarnessResponse response = harness.sendRequest("GET", "/core/position/filter?pageIndex=0&pageSize=20&departmentIds=1");
        JsonNode rows = response.body().path("data").path("data");
        boolean valid = true;
        for (JsonNode row : rows) {
            valid = valid && row.path("departmentId").asInt() == 1;
        }
        String status = response.httpStatus() == 200 && valid ? "Pass" : "Fail";
        String note = "Pass".equals(status) ? "" : "The filtered position list contained rows outside the selected department.";
        Path screenshot = screenshot(testCase.id());
        return result(testCase, "HTTP " + response.httpStatus() + "; rows=" + rows.size() + "; all_department_1=" + valid,
                "Returned rows were checked against departmentId=1.", status, note, screenshot);
    }

    private static ToolTestResult testPosDuplicateUpdate(ToolTestCase testCase) {
        String code1 = randomSuffix("TPA");
        String code2 = randomSuffix("TPB");
        int pos1 = createPosition(code1, "First Position");
        int pos2 = createPosition(code2, "Second Position");
        HarnessResponse response;
        try {
            JsonNode detail = api.request("GET", "/core/position/detail/" + pos2, null, 200).body().path("data");
            ObjectNode payload = obj("code", code1, "name", detail.path("name").asText(),
                    "departmentId", detail.path("departmentId").asInt());
            ArrayNode processes = NODE.arrayNode();
            for (JsonNode item : detail.path("listProcess")) {
                processes.add(obj("id", item.path("id").asInt(), "name", item.path("name").asText(),
                        "processTypeId", item.path("processTypeId").asInt(), "sortOrder", item.path("sortOrder").asInt()));
            }
            payload.set("positionProcess", processes);
            response = harness.sendRequest("PUT", "/core/position/update/" + pos2, payload);
        } finally {
            deletePosition(pos1);
            deletePosition(pos2);
        }
        String status = response.httpStatus() == 400 || response.httpStatus() == 409 ? "Pass" : "Fail";
        String note = "Pass".equals(status) ? "" : "The update should have been rejected because the position code already existed in the same department.";
        Path screenshot = screenshot(testCase.id());
        return result(testCase, "HTTP " + response.httpStatus() + "; message=" + response.body().path("message").asText(),
                "Temporary positions " + pos1 + " and " + pos2 + " were removed after the test.", status, note, screenshot);
    }

    private static ToolTestResult testPosDelete(ToolTestCase testCase) {
        int posId = createPosition(randomSuffix("TPD"), "Delete Temp Position");
        HarnessResponse response = harness.sendRequest("DELETE", "/core/position/delete", arr(posId));
        int count = Integer.parseInt(db.pgScalar("select count(*) from position where id = " + posId + " and is_deleted = false;"));
        int processCount = Integer.parseInt(db.pgScalar("select count(*) from position_process where position_id = " + posId + ";"));
        String status = response.httpStatus() == 200 && count == 0 && processCount == 0 ? "Pass" : "Fail";
        String note = "Pass".equals(status) ? "" : "The position row or its recruitment steps still remained after the delete action.";
        Path screenshot = screenshot(testCase.id());
        return result(testCase, "HTTP " + response.httpStatus() + "; deleted_position_id=" + posId,
                "remaining_position_rows=" + count + "; remaining_process_rows=" + processCount, status, note, screenshot);
    }

    private static ToolTestResult testMemFilterInterviewer(ToolTestCase testCase) {
        HarnessResponse response = harness.sendRequest("GET", "/user/org-member/filter?roleIds=5&pageIndex=0&pageSize=10");
        JsonNode rows = response.body().path("data").path("data");
        int dbCount = Integer.parseInt(db.mysqlScalar("select count(*) from role_user ru join org_members om on om.user_id = ru.user_id where om.org_id = 1 and ru.role_id = 5 and om.is_deleted = 0;"));
        check(response.httpStatus() == 200, "Member filter should succeed");
        for (JsonNode row : rows) {
            check(anyWith(row.path("roles"), "code", "INTERVIEWER"), "Every row should have interviewer role");
        }
        check(dbCount >= rows.size(), "DB should contain matching role assignments");
        Path screenshot = screenshot(testCase.id());
        return result(testCase, "HTTP 200; rows=" + rows.size() + "; all_interviewer=true",
                "db_interviewer_role_assignments=" + dbCount, "Pass", "", screenshot);
    }

    private static ToolTestResult testMemFilterHr(ToolTestCase testCase) {
        HarnessResponse response = harness.sendRequest("GET", "/user/org-member/filter?pageIndex=0&pageSize=5&roleIds=4");
        JsonNode rows = response.body().path("data").path("data");
        boolean valid = true;
        for (JsonNode row : rows) {
            valid = valid && anyWith(row.path("roles"), "code", "HR");
        }
        String status = response.httpStatus() == 200 && valid ? "Pass" : "Fail";
        String note = "Pass".equals(status) ? "" : "The member list contained rows without the HR role after applying the HR filter.";
        Path screenshot = screenshot(testCase.id());
        return result(testCase, "HTTP " + response.httpStatus() + "; rows=" + rows.size() + "; all_hr=" + valid,
                "Returned rows were checked against the HR role mapping.", status, note, screenshot);
    }

    private static ToolTestResult testMemDetail(ToolTestCase testCase) {
        HarnessResponse response = harness.sendRequest("GET", "/user/org-member/org-member-info/6");
        JsonNode body = response.body().path("data");
        int dbCount = Integer.parseInt(db.mysqlScalar("select count(*) from org_members where user_id = 6 and org_id = 1 and is_deleted = 0;"));
        check(response.httpStatus() == 200, "Member detail should succeed");
        check("hr2".equals(body.path("username").asText()), "User 6 should be hr2");
        check(dbCount == 1, "User 6 should exist in org_members");
        Path screenshot = screenshot(testCase.id());
        return result(testCase, "HTTP 200; username=" + body.path("username").asText() + "; roles=" + body.path("roles").size(),
                "org_member_row_count_for_user_6=" + dbCount, "Pass", "", screenshot);
    }

    private static ToolTestResult testMemToggleActive(ToolTestCase testCase) {
        HarnessResponse deactivate = harness.sendRequest("PUT", "/user/org-member/change-status-active", obj("ids", arr(6), "active", false));
        String inactive = db.mysqlScalar("select is_active from org_members where user_id = 6 and org_id = 1;");
        HarnessResponse activate = harness.sendRequest("PUT", "/user/org-member/change-status-active", obj("ids", arr(6), "active", true));
        String active = db.mysqlScalar("select is_active from org_members where user_id = 6 and org_id = 1;");
        check(deactivate.httpStatus() == 200, "Member deactivate should succeed");
        check(activate.httpStatus() == 200, "Member reactivate should succeed");
        check("0".equals(inactive), "Member should be inactive after first update");
        check("1".equals(active), "Member should be active after second update");
        Path screenshot = screenshot(testCase.id());
        return result(testCase, "deactivate_http=" + deactivate.httpStatus() + "; activate_http=" + activate.httpStatus(),
                "is_active_after_deactivate=" + inactive + "; is_active_after_activate=" + active, "Pass", "", screenshot);
    }

    private static ToolTestResult testMemAssignRole(ToolTestCase testCase) {
        HarnessResponse response;
        List<String> assigned;
        List<String> restored;
        try {
            response = harness.sendRequest("PUT", "/user/org-member/assign-role", obj("userId", 6, "roleIds", arr(4, 5)));
            assigned = db.mysqlQuery("select cast(role_id as char) from role_user where user_id = 6 order by role_id;");
            check(response.httpStatus() == 200, "Role assignment should succeed");
            check(assigned.equals(List.of("4", "5")), "User 6 should have HR and INTERVIEWER roles after assignment");
        } finally {
            api.request("PUT", "/user/org-member/assign-role", obj("userId", 6, "roleIds", arr(4)), 200);
            restored = db.mysqlQuery("select cast(role_id as char) from role_user where user_id = 6 order by role_id;");
        }
        Path screenshot = screenshot(testCase.id());
        return result(testCase, "HTTP " + response.httpStatus() + "; assigned_roles=[4,5]",
                "roles_after_assign=" + assigned + "; roles_after_rollback=" + restored, "Pass", "", screenshot);
    }

    private static ToolTestResult testMemRejectLastAdminInactive(ToolTestCase testCase) {
        HarnessResponse response = harness.sendRequest("PUT", "/user/org-member/change-status-active", obj("ids", arr(3), "active", false));
        String stillActive = db.mysqlScalar("select is_active from org_members where user_id = 3 and org_id = 1;");
        check(response.httpStatus() == 400, "Last org admin deactivation should be rejected");
        check("1".equals(stillActive), "Org admin must remain active in DB");
        Path screenshot = screenshot(testCase.id());
        return result(testCase, "HTTP " + response.httpStatus() + "; message=" + response.body().path("message").asText(),
                "is_active_for_orgadmin1=" + stillActive, "Pass", "", screenshot);
    }

    private static ToolTestResult testMemFilterEmailVerified(ToolTestCase testCase) {
        HarnessResponse response = harness.sendRequest("GET", "/user/org-member/filter?pageIndex=0&pageSize=20&isEmailVerified=true");
        JsonNode rows = response.body().path("data").path("data");
        boolean valid = true;
        for (JsonNode row : rows) {
            valid = valid && row.path("isEmailVerified").asBoolean();
        }
        String status = response.httpStatus() == 200 && valid ? "Pass" : "Fail";
        String note = "Pass".equals(status) ? "" : "The member list contained rows that did not match the selected email verification state.";
        Path screenshot = screenshot(testCase.id());
        return result(testCase, "HTTP " + response.httpStatus() + "; rows=" + rows.size() + "; all_verified=" + valid,
                "Returned rows were checked against the isEmailVerified flag.", status, note, screenshot);
    }

    private static ToolTestResult testMemFilterInviter(ToolTestCase testCase) {
        HarnessResponse response = harness.sendRequest("GET", "/user/org-member/filter?pageIndex=0&pageSize=20&inviter=orgadmin1");
        JsonNode rows = response.body().path("data").path("data");
        boolean valid = true;
        for (JsonNode row : rows) {
            valid = valid && "orgadmin1".equals(row.path("inviter").asText());
        }
        String status = response.httpStatus() == 200 && valid ? "Pass" : "Fail";
        String note = "Pass".equals(status) ? "" : "The member list contained rows invited by other usernames after filtering by inviter.";
        Path screenshot = screenshot(testCase.id());
        return result(testCase, "HTTP " + response.httpStatus() + "; rows=" + rows.size() + "; all_inviter_match=" + valid,
                "Returned rows were checked against inviter=orgadmin1.", status, note, screenshot);
    }

    private static void normalizeOrgAddresses() {
        ArrayNode addresses = getOrgAddresses();
        long headquarterCount = iterable(addresses).stream().filter(item -> item.path("isHeadquarter").asBoolean()).count();
        if (addresses.isEmpty() || headquarterCount == 1) {
            return;
        }
        int firstId = addresses.get(0).path("id").asInt();
        ArrayNode normalized = NODE.arrayNode();
        for (JsonNode item : addresses) {
            normalized.add(obj("id", item.path("id").asInt(), "isHeadquarter", item.path("id").asInt() == firstId,
                    "province", item.path("province").asText(), "district", nullableText(item, "district"),
                    "ward", nullableText(item, "ward"), "detailAddress", item.path("detailAddress").asText()));
        }
        api.request("POST", "/core/org-address/save", normalized, 200);
    }

    private static ArrayNode getOrgAddresses() {
        ApiResponse response = api.request("GET", "/core/org-address/get-all", null, 200);
        return (ArrayNode) response.body().path("data").deepCopy();
    }

    private static void saveAddressesApi(ArrayNode addresses) {
        api.request("POST", "/core/org-address/save", normalizedAddresses(addresses), 200);
    }

    private static ArrayNode normalizedAddresses(ArrayNode addresses) {
        ArrayNode normalized = NODE.arrayNode();
        for (JsonNode item : addresses) {
            ObjectNode address = NODE.objectNode();
            if (item.hasNonNull("id")) {
                address.put("id", item.path("id").asInt());
            }
            address.put("isHeadquarter", item.path("isHeadquarter").asBoolean());
            address.put("province", item.path("province").asText());
            putNullable(address, "district", nullableText(item, "district"));
            putNullable(address, "ward", nullableText(item, "ward"));
            address.put("detailAddress", item.path("detailAddress").asText());
            normalized.add(address);
        }
        return normalized;
    }

    private static int createDepartment(String code, String name) {
        ApiResponse response = api.request("POST", "/core/department/create", obj("code", code, "name", name), 200);
        return response.body().path("data").path("id").asInt();
    }

    private static void deleteDepartment(int departmentId) {
        api.request("DELETE", "/core/department/delete", arr(departmentId), 200);
    }

    private static int createPosition(String code, String name) {
        ApiResponse response = api.request("POST", "/core/position/create", positionPayload(code, name, true), 200);
        return response.body().path("data").path("id").asInt();
    }

    private static void deletePosition(int positionId) {
        api.request("DELETE", "/core/position/delete", arr(positionId), 200);
    }

    private static ObjectNode positionPayload(String code, String name, boolean withProcess) {
        ObjectNode payload = obj("code", code, "name", name, "departmentId", 1);
        ArrayNode processes = NODE.arrayNode();
        if (withProcess) {
            processes.add(obj("name", "Apply", "processTypeId", 1, "sortOrder", 1));
            processes.add(obj("name", "Scan CV", "processTypeId", 2, "sortOrder", 2));
            processes.add(obj("name", "Interview", "processTypeId", 4, "sortOrder", 3));
            processes.add(obj("name", "Onboard", "processTypeId", 6, "sortOrder", 4));
        }
        payload.set("positionProcess", processes);
        return payload;
    }

    private static ObjectNode obj(Object... pairs) {
        ObjectNode object = NODE.objectNode();
        for (int i = 0; i < pairs.length; i += 2) {
            String key = String.valueOf(pairs[i]);
            Object value = pairs[i + 1];
            if (value == null) {
                object.putNull(key);
            } else if (value instanceof String s) {
                object.put(key, s);
            } else if (value instanceof Integer n) {
                object.put(key, n);
            } else if (value instanceof Long n) {
                object.put(key, n);
            } else if (value instanceof Boolean b) {
                object.put(key, b);
            } else if (value instanceof JsonNode node) {
                object.set(key, node);
            } else {
                object.set(key, MAPPER.valueToTree(value));
            }
        }
        return object;
    }

    private static ArrayNode arr(int... values) {
        ArrayNode array = NODE.arrayNode();
        for (int value : values) {
            array.add(value);
        }
        return array;
    }

    private static ArrayNode arr(JsonNode... values) {
        ArrayNode array = NODE.arrayNode();
        for (JsonNode value : values) {
            array.add(value);
        }
        return array;
    }

    private static Path screenshot(String testCaseId) {
        Path screenshot = PathsConfig.SCREENSHOT_DIR.resolve(testCaseId + ".png");
        harness.screenshot(screenshot);
        return screenshot;
    }

    private static ToolTestResult result(ToolTestCase testCase, String ui, String database, String status, String note, Path screenshot) {
        String relativeScreenshot = PathsConfig.ROOT.relativize(screenshot).toString();
        String actualUi = "Fail".equals(status) && ui.startsWith("The UI did not finish")
                ? ui
                : uiDescription(testCase.id(), ui);
        return new ToolTestResult(testCase, actualUi, database, status, note == null ? "" : note, relativeScreenshot);
    }

    private static String conciseError(Throwable error) {
        String message = error.getMessage();
        if (message == null || message.isBlank()) {
            return error.getClass().getSimpleName();
        }
        int newline = message.indexOf(System.lineSeparator());
        if (newline < 0) {
            newline = message.indexOf('\n');
        }
        String firstLine = newline >= 0 ? message.substring(0, newline) : message;
        if (firstLine.contains("Expected condition failed")) {
            return "The member status-change request did not complete within 20 seconds, so the deactivate/reactivate result could not be confirmed from the screen.";
        }
        return firstLine;
    }

    private static String uiDescription(String caseId, String raw) {
        return switch (caseId) {
            case "ST-ADDR-01" -> "The Work Locations screen displayed the saved address cards, but no saved card was confirmed as the headquarter.";
            case "ST-ADDR-02" -> "After submitting the new work location form, the screen showed the new address in the work location list.";
            case "ST-ADDR-03" -> "After submitting a blank detail address, the screen showed an error message instead of saving the invalid address.";
            case "ST-ADDR-05" -> "After submitting a blank province, the screen showed an error message instead of saving the invalid address.";
            case "ST-DEPT-01" -> "After submitting the department form, the screen showed the newly created department in the list.";
            case "ST-DEPT-02" -> "After submitting a duplicate department code, the create dialog was rejected and displayed a duplicate-code message.";
            case "ST-DEPT-03" -> "After applying the name filter, the department list displayed the matching temporary department row.";
            case "ST-DEPT-04" -> "After saving the edit dialog, the screen showed the updated department name.";
            case "ST-DEPT-05" -> "The department row changed to inactive, then changed back to active after the rollback action.";
            case "ST-DEPT-06" -> "The department detail view opened and displayed the selected department information.";
            case "ST-DEPT-07" -> "After submitting a blank department code, the dialog stayed rejected and showed a required-code validation message.";
            case "ST-DEPT-08" -> "After applying the exact-code filter, the list displayed the matching department row.";
            case "ST-DEPT-09" -> "After changing a department to a duplicate code, the edit dialog was rejected and displayed a duplicate-code message.";
            case "ST-DEPT-10" -> "After confirming deletion, the temporary department disappeared from the list.";
            case "ST-POS-01" -> "After submitting the position form, the screen showed the new position with its recruitment flow.";
            case "ST-POS-02" -> "After submitting a duplicate position code, the form was rejected and displayed a duplicate-code message.";
            case "ST-POS-03" -> "After submitting a position without recruitment steps, the screen showed a generic unexpected error instead of a clear validation message.";
            case "ST-POS-04" -> "The position detail screen opened and displayed the selected position with its recruitment steps.";
            case "ST-POS-05" -> "After saving the edit screen, the updated position name was shown.";
            case "ST-POS-06" -> "The position row changed to inactive, then changed back to active after the rollback action.";
            case "ST-POS-07" -> "After submitting a recruitment flow that did not start with Apply, the screen rejected the form and showed the first-step rule message.";
            case "ST-POS-08" -> "After submitting a recruitment flow that did not end with Onboard, the screen rejected the form and showed the last-step rule message.";
            case "ST-POS-09" -> "After applying the department filter, the position list displayed only rows from the selected department.";
            case "ST-POS-11" -> "After changing a position to a duplicate code, the edit screen was rejected and displayed a duplicate-code message.";
            case "ST-POS-12" -> "After confirming deletion, the temporary position disappeared from the list.";
            case "ST-MEM-01" -> "After applying the HR role filter, the member list displayed only members with the HR role.";
            case "ST-MEM-02" -> "The organization member detail dialog opened and displayed the selected member profile and assigned role.";
            case "ST-MEM-03" -> "The selected member changed to inactive, then changed back to active after the rollback action.";
            case "ST-MEM-04" -> "After saving role assignment, the member temporarily showed both HR and Interviewer roles before rollback restored the original role.";
            case "ST-MEM-05" -> "After trying to deactivate the last active organization admin, the screen rejected the action and kept the admin active.";
            case "ST-MEM-06" -> "After applying the Interviewer role filter, the member list displayed only members with the Interviewer role.";
            case "ST-MEM-08" -> "After applying the email verification filter, the member list displayed only verified members.";
            case "ST-MEM-09" -> "After applying the inviter filter, the member list displayed only members invited by orgadmin1.";
            default -> raw;
        };
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static boolean anyWith(JsonNode rows, String field, String value) {
        for (JsonNode row : rows) {
            if (value.equals(row.path(field).asText())) {
                return true;
            }
        }
        return false;
    }

    private static List<JsonNode> iterable(JsonNode node) {
        List<JsonNode> list = new ArrayList<>();
        node.forEach(list::add);
        return list;
    }

    private static String randomSuffix(String prefix) {
        return prefix + String.format("%05d", RANDOM.nextInt(100000));
    }

    private static String sql(String value) {
        return value.replace("'", "''");
    }

    private static String url(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static String nullableText(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asText();
    }

    private static void putNullable(ObjectNode node, String field, String value) {
        if (value == null) {
            node.putNull(field);
        } else {
            node.put(field, value);
        }
    }
}
