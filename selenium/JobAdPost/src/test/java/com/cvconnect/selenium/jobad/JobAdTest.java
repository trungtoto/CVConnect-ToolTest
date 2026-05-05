package com.cvconnect.selenium.jobad;

import org.testng.annotations.*;
import org.testng.Assert;

import java.io.IOException;
import java.util.*;

/**
 * JobAdTest - Bo kiem thu tu dong cho chuc nang Dang tin tuyen dung.
 *
 * Luồng chạy cho MỖI test case:
 *   1. Đăng nhập với tài khoản orgadmin1
 *   2. Điều hướng đến trang danh sách tin tuyển dụng
 *   3. Nhấn "Tạo mới" → chuyển sang trang tạo tin
 *   4. Điền form từ dữ liệu Excel
 *   5. Nhấn Submit
 *   6. Ghi nhận kết quả thực tế
 *   7. So sánh với kết quả mong đợi → PASS / FAIL
 *   8. Ghi kết quả vào Excel đầu ra
 *
 * Du lieu doc tu: 5_system_test.xlsx
 * Ket qua ghi vao: 5-ToolTest.xlsx
 */
public class JobAdTest extends BaseTest {

    private static final String USERNAME = "orgadmin1";
    private static final String PASSWORD = "123456";

    private LoginPage   loginPage;
    private JobAdPage   jobAdPage;

    private List<TestCase> testCases;

    // ---------------------------------------------------------------
    // Setup: khoi tao driver, dang nhap 1 lan, doc Excel
    // ---------------------------------------------------------------

    @BeforeClass(alwaysRun = true)
    @Override
    public void setupDriver() {
        super.setupDriver();

        loginPage = new LoginPage(driver, wait);
        jobAdPage = new JobAdPage(driver, wait);

        // Doc danh sach test case tu Excel
        excelReader = new ExcelReader(inputExcelPath);
        try {
            testCases = excelReader.readTestCases();
            System.out.printf("[JobAdTest] Doc duoc %d test case tu Excel.%n", testCases.size());
        } catch (IOException e) {
            throw new RuntimeException("Khong the doc file Excel dau vao: " + inputExcelPath, e);
        }

        // *** LOGIN 1 LAN DUY NHAT cho toan bo suite ***
        System.out.println("[JobAdTest] Dang nhap voi tai khoan: " + USERNAME);
        loginPage.open(baseUrl);
        loginPage.login(USERNAME, PASSWORD);
        System.out.println("[JobAdTest] Dang nhap thanh cong. URL: " + driver.getCurrentUrl());
    }

    // ---------------------------------------------------------------
    // DataProvider – cung cap toi da 20 test case dau tien
    // ---------------------------------------------------------------

    @DataProvider(name = "testCaseProvider")
    public Object[][] provideTestCases() {
        int limit = Math.min(testCases.size(), 20);
        Object[][] data = new Object[limit][1];
        for (int i = 0; i < limit; i++) {
            data[i][0] = testCases.get(i);
        }
        return data;
    }

    // ---------------------------------------------------------------
    // Test chinh – chay cho tung test case
    // ---------------------------------------------------------------

    @Test(dataProvider = "testCaseProvider",
          description = "Kiem thu dang tin tuyen dung (Data-driven)")
    public void testJobAdPosting(TestCase tc) {
        String tcId      = tc.getTestCaseId();
        String objective = tc.getObjective();
        String technique = tc.getTechnique();

        System.out.printf("%n========================================%n");
        System.out.printf("// %s: %s%n", tcId, objective);
        System.out.printf("// Muc tieu: %s%n", objective);
        System.out.printf("// Ky thuat: %s%n", technique);
        System.out.printf("// Du lieu dau vao:%n%s%n", tc.getInputData());
        System.out.printf("// Ket qua mong doi: %s%n", tc.getExpectedResult());

        String actualResult = "";
        boolean passed      = false;
        String  note        = "";

        try {
            // ---- BUOC 1: Navigate thang den trang tao tin --------
            // (Khong can dang nhap lai vi da login trong @BeforeClass)
            driver.get(baseUrl + "/org/job-ad/create");
            // Cho trang render xong
            wait.until(d -> d.getCurrentUrl().contains("/job-ad/create")
                    || d.getCurrentUrl().contains("/auth/login"));

            // Neu bi redirect ve trang login (session het han) -> dang nhap lai
            if (driver.getCurrentUrl().contains("/auth/login")
                    || driver.getCurrentUrl().contains("/login")) {
                System.out.println("[JobAdTest] Session het han, dang nhap lai...");
                loginPage.open(baseUrl);
                loginPage.login(USERNAME, PASSWORD);
                driver.get(baseUrl + "/org/job-ad/create");
            }

            // ---- BUOC 2: Dien form --------------------------------
            Map<String, String> inputData = InputDataParser.parse(tc.getInputData());
            fillRequiredDefaults(inputData, tcId);
            jobAdPage.fillForm(inputData);

            // ---- BUOC 2.5 + BUOC 3: Chon che do va Submit ---
            // Flow Reka UI: click trigger -> dropdown mo -> click menuitem
            String steps = tc.getSteps() != null ? tc.getSteps().toLowerCase() : "";
            String visibility;
            if (steps.contains("internal") || steps.contains("nội bộ")
                    || steps.contains("noi bo")) {
                visibility = "Nội bộ";    // "Nội bộ"
            } else {
                visibility = "Công khai"; // "Công khai" - mac dinh
            }
            jobAdPage.submitWithVisibility(visibility);

            // ---- BUOC 4: Thu thap ket qua thuc te ----------------
            String errorMsg    = jobAdPage.getAllErrorMessages();
            String successMsg  = jobAdPage.getSuccessMessage();
            boolean redirected = jobAdPage.isRedirectedToList();

            if (!successMsg.isEmpty()) {
                actualResult = "Tao tin thanh cong: " + successMsg;
            } else if (redirected) {
                actualResult = "Tao tin thanh cong - da chuyen ve danh sach";
            } else if (!errorMsg.isEmpty()) {
                actualResult = "Loi validation: " + errorMsg;
            } else {
                actualResult = "Khong co phan hoi ro rang tu he thong";
            }

            // ---- BUOC 5: So sanh ket qua -------------------------
            passed = evaluateResult(tc, successMsg, errorMsg, redirected);
            note   = passed ? "PASS - ket qua dung voi mong doi"
                            : "FAIL - ket qua khong khop mong doi";

        } catch (Exception e) {
            actualResult = "Exception: " + e.getMessage();
            note         = "Ngoai le khi thuc thi: " + e.getClass().getSimpleName();
            passed       = false;
            System.err.printf("[%s] Loi khong xu ly duoc: %s%n", tcId, e.getMessage());
        } finally {
            // ---- BUOC 6: Ghi ket qua vao Excel -------------------
            try {
                excelWriter.writeResult(tc, actualResult, passed, note);
                excelWriter.save(); // Luu ngay sau moi TC (tranh mat du lieu neu crash)
            } catch (Exception ex) {
                System.err.printf("[%s] Khong the ghi ket qua vao Excel: %s%n",
                        tcId, ex.getMessage());
            }
        }

        System.out.printf("// Ket qua thuc te: %s%n", actualResult);
        System.out.printf("// Ket qua: %s%n", passed ? "PASS" : "FAIL");

        if (!passed) {
            Assert.fail(String.format("[%s] FAIL - %s", tcId, actualResult));
        }
    }

    // ---------------------------------------------------------------
    // Helper: dien cac truong bat buoc mac dinh
    // ---------------------------------------------------------------

    /**
     * Dien gia tri mac dinh cho cac truong CHUA CO trong data map.
     *
     * <p>Convention trong Excel: khi input data co dong<br>
     * {@code "Other required fields are filled with valid values of that field"}<br>
     * thi InputDataParser se skip dong do, va method nay se tu dong dien<br>
     * tat ca cac field con lai bang gia tri mac dinh hop le (lay TC-JAP-01 lam mau).</p>
     *
     * <p>Gia tri mac dinh lay theo TC-JAP-01:
     * <ul>
     *   <li>department = "Ky thuat", position = "Game Developer"</li>
     *   <li>level = "Thuc tap sinh", jobType = "Ban thoi gian"</li>
     *   <li>location = "96A Tran Phu, Phuong Ha Dong, TP Ha Noi"</li>
     *   <li>salaryMethod = "Theo khoang" + salaryFrom=5tr, salaryTo=10tr, currency="VND"</li>
     *   <li>deadline = "05/06/2026", numberOfRecruits = 3</li>
     * </ul></p>
     */
    private void fillRequiredDefaults(Map<String, String> data, String tcId) {
        // === Gia tri mac dinh lay theo TC-JAP-01 lam mau ===
        if (!data.containsKey("title"))
            data.put("title", "Test Job " + tcId);
        if (!data.containsKey("department"))
            data.put("department", "K\u1ef9 thu\u1eadt");          // "Kỹ thuật"
        if (!data.containsKey("position"))
            data.put("position", "Game Developer");
        if (!data.containsKey("level"))
            data.put("level", "Thực tập sinh");           // "Thực tập sinh"
        if (!data.containsKey("jobType"))
            data.put("jobType", "B\u00e1n th\u1eddi gian");   // "Bán thời gian" - TC-JAP-01
        if (!data.containsKey("location"))
            data.put("location", "96A Tr\u1ea7n Ph\u00fa, Ph\u01b0\u1eddng H\u00e0 \u0110\u00f4ng, Th\u00e0nh ph\u1ed1 H\u00e0 N\u1ed9i");
        if (!data.containsKey("numberOfRecruits"))
            data.put("numberOfRecruits", "3");               // TC-JAP-01 dung 3
        if (!data.containsKey("salaryMethod"))
            data.put("salaryMethod", "Theo kho\u1ea3ng");     // "Theo khoảng" - TC-JAP-01
        if (!data.containsKey("deadline"))
            data.put("deadline", "05/06/2026");              // TC-JAP-01 deadline
        if (!data.containsKey("description"))
            data.put("description", "Mo ta cong viec mac dinh - test " + tcId);
        if (!data.containsKey("hrPic"))
            data.put("hrPic", "Trung Industry"); // Ten hien thi cua HR phu trach mac dinh
                                             // Neu khong khop, clickSelectorAndChoose se log loi

        // === Logic luong thong minh ===
        String salaryMethod = data.getOrDefault("salaryMethod", "");
        boolean isTheoKhoang = salaryMethod.contains("kho\u1ea3ng")   // "khoảng"
                            || salaryMethod.contains("range")
                            || salaryMethod.contains("khoang");
        boolean isThoaThuan = salaryMethod.contains("Tho\u1ea3")      // "Thoả"
                           || salaryMethod.contains("Th\u1ecf")
                           || salaryMethod.contains("thuận")
                           || salaryMethod.contains("negotiate");

        if (isTheoKhoang) {
            // "Theo khoảng": phai co muc tu-den
            if (!data.containsKey("salaryFrom"))
                data.put("salaryFrom", "5000000");
            if (!data.containsKey("salaryTo"))
                data.put("salaryTo", "10000000");
        } else if (isThoaThuan) {
            // "Thoả thuận": khong can tu-den
            data.remove("salaryFrom");
            data.remove("salaryTo");
        }
        // Loai tien: ap dung cho ca 2 hinh thuc luong
        if (!data.containsKey("currency"))
            data.put("currency", "Việt Nam Đồng"); // "Việt Nam Đồng"

        // Debug: in ra tat ca key da parse duoc
        System.out.printf("[%s] Keys trong data map: %s%n", tcId, data.keySet());
    }


    // ---------------------------------------------------------------
    // Helper: danh gia PASS / FAIL theo logic nghiep vu
    // ---------------------------------------------------------------

    private boolean evaluateResult(TestCase tc,
                                   String successMsg,
                                   String errorMsg,
                                   boolean redirected) {
        String expected = tc.getExpectedResult().toLowerCase();
        boolean expectSuccess  = expected.contains("successful") || expected.contains("th\u00e0nh c\u00f4ng")
                || expected.contains("saved") || expected.contains("l\u01b0u");
        boolean expectError    = expected.contains("error") || expected.contains("l\u1ed7i")
                || expected.contains("invalid") || expected.contains("not saved")
                || expected.contains("kh\u00f4ng h\u1ee3p l\u1ec7");
        boolean expectDisabled = expected.contains("disabled") || expected.contains("disable")
                || expected.contains("kh\u00f4ng k\u00edch ho\u1ea1t");

        if (expectSuccess)  return !successMsg.isEmpty() || redirected;
        if (expectError)    return !errorMsg.isEmpty();
        if (expectDisabled) return !jobAdPage.isPostButtonEnabled();

        // Mac dinh: co phan hoi tu he thong la PASS
        return !successMsg.isEmpty() || !errorMsg.isEmpty() || redirected;
    }
}
