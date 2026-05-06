package com.cvconnect.selenium.jobad;

import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.annotations.*;

import java.io.IOException;
import java.time.Duration;

/**
 * BaseTest – lớp cơ sở của toàn bộ test suite.
 *
 * Trách nhiệm:
 *  - Khởi tạo EdgeDriver với cấu hình tối ưu
 *  - Cung cấp WebDriverWait dùng chung (không dùng Thread.sleep)
 *  - Khởi tạo ExcelReader và ExcelWriter
 *  - Teardown: đóng trình duyệt và lưu file kết quả
 */
public class BaseTest {

    protected EdgeDriver driver;
    protected WebDriverWait wait;
    protected ExcelReader excelReader;
    protected ExcelWriter excelWriter;

    // Nhận tham số từ testng.xml
    protected String edgeDriverPath;
    protected String baseUrl;
    protected String inputExcelPath;
    protected String outputExcelPath;

    /** Thời gian chờ tối đa mặc định (giây) */
    protected static final int TIMEOUT_SECONDS = 20;

    // -----------------------------------------------------------------
    // Nhận tham số từ TestNG suite
    // -----------------------------------------------------------------

    @Parameters({"edgeDriverPath", "baseUrl", "inputExcel", "outputExcel"})
    @BeforeSuite(alwaysRun = true)
    public void setupSuite(String edgeDriverPath, String baseUrl,
                           String inputExcel, String outputExcel) throws IOException {
        this.edgeDriverPath   = edgeDriverPath;
        this.baseUrl          = baseUrl;
        this.inputExcelPath   = inputExcel;
        this.outputExcelPath  = outputExcel;

        // Khởi tạo ExcelWriter (mở file một lần cho toàn suite)
        excelWriter = new ExcelWriter(outputExcelPath);
        excelWriter.open();
    }

    // -----------------------------------------------------------------
    // Khởi tạo driver cho mỗi test method (reuse không cần thiết vì
    // BaseTest sử dụng session login riêng qua @BeforeClass)
    // -----------------------------------------------------------------

    @BeforeClass(alwaysRun = true)
    public void setupDriver() {
        // Chỉ định đường dẫn msedgedriver.exe
        System.setProperty("webdriver.edge.driver", edgeDriverPath);

        EdgeOptions options = new EdgeOptions();
        options.addArguments("--start-maximized");
        options.addArguments("--disable-notifications");
        options.addArguments("--disable-popup-blocking");
        options.addArguments("--no-first-run");
        options.addArguments("--no-default-browser-check");
        // InPrivate: moi lan chay la browser moi, khong co cookie/session cu
        // QUAN TRONG: --inprivate KHONG tuong thich voi setExperimentalOption
        // nen bo het cac setExperimentalOption khi dung InPrivate.
        options.addArguments("--inprivate");

        driver = new EdgeDriver(options);
        wait   = new WebDriverWait(driver, Duration.ofSeconds(TIMEOUT_SECONDS));

        driver.manage().window().maximize();
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(5));

    }

    // -----------------------------------------------------------------
    // Đóng driver sau mỗi test class
    // -----------------------------------------------------------------

    @AfterClass(alwaysRun = true)
    public void teardownDriver() {
        if (driver != null) {
            driver.quit();
        }
    }

    // -----------------------------------------------------------------
    // Lưu file Excel sau khi toàn bộ suite chạy xong
    // -----------------------------------------------------------------

    @AfterSuite(alwaysRun = true)
    public void teardownSuite() {
        if (excelWriter != null) {
            try {
                excelWriter.save();
                excelWriter.close();
                System.out.println("[BaseTest] Đã lưu kết quả vào: " + outputExcelPath);
            } catch (IOException e) {
                System.err.println("[BaseTest] Lỗi khi lưu file kết quả: " + e.getMessage());
            }
        }
    }
}
