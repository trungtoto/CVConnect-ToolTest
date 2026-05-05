package com.cvconnect.selenium.jobad;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * JobAdPage – Page Object cho màn hình tạo tin tuyển dụng.
 *
 * URL: http://localhost:3000/org/job-ad/create
 *
 * ---------------------------------------------------------------
 * DOM thực tế (đã inspect):
 *
 * INPUT thông thường:
 *   - Tiêu đề:       input[placeholder='Mời nhập tiêu đề']
 *   - Số lượng:      input[placeholder='Mời nhập số lượng']
 *   - Lương từ:      input[placeholder='Mời nhập'] (cái đầu tiên trong section lương)
 *   - Lương đến:     input[placeholder='Mời nhập'] (cái thứ hai)
 *   - Hạn nộp HS:    input[aria-label='Datepicker input'] hoặc .dp__input
 *
 * DROPDOWN dạng popup (custom selector):
 *   - Phòng ban, Vị trí, Cấp bậc, Loại hình, Địa điểm, Hình thức lương, Loại tiền:
 *     button.selector[aria-label='Show popup'] – sau khi click sẽ hiện popup list
 *     → tìm item trong popup: li hoặc div có text tương ứng
 *
 * RICH TEXT EDITOR (Tiptap/ProseMirror):
 *   - Mô tả công việc, Quyền lợi, Yêu cầu công việc:
 *     div.tiptap.ProseMirror[role='textbox'] hoặc div.ProseMirror
 *
 * NÚT SUBMIT:
 *   - button.submit-button (text "Lưu và đăng tin")
 *   - Khi form thiếu trường bắt buộc → thêm class "disabled"
 *
 * THÔNG BÁO LỖI:
 *   - Các phần tử có class chứa "error", "invalid", hoặc text đỏ bên dưới field
 *
 * ---------------------------------------------------------------
 * Quy ước Key trong Map<String,String> (InputData):
 * Quy ước Key trong Map<String,String> (InputData):
 *
 * Thứ tự dropdown trên trang thực tế:
 *   Index 0 = Phòng ban
 *   Index 1 = Vị trí     (phụ thuộc Phòng ban – phải chọn Phòng ban trước)
 *   Index 2 = Cấp bậc
 *   Index 3 = Ngành nghề
 *   Index 4 = Địa điểm làm việc
 *   Index 5 = Loại hình công việc
 *   Index 6 = Hình thức lương  (Thoả thuận | Theo khoảng)
 *   Index 7 = Loại tiền
 *   Index 8 = HR phụ trách
 *
 * Key map:
 *   title            – Tiêu đề tin đăng
 *   department       – Phòng ban (index 0)
 *   position         – Vị trí (index 1)
 *   level            – Cấp bậc (index 2)
 *   industry         – Ngành nghề (index 3)
 *   location         – Địa điểm làm việc (index 4)
 *   jobType          – Loại hình công việc (index 5): Toàn thời gian|Bán thời gian|Hợp đồng
 *   salaryMethod     – Hình thức lương (index 6): Thoả thuận|Theo khoảng
 *   salaryFrom       – Mức lương từ (chỉ khi salaryMethod=Theo khoảng)
 *   salaryTo         – Mức lương đến (chỉ khi salaryMethod=Theo khoảng)
 *   numberOfRecruits – Số lượng tuyển
 *   deadline         – Hạn nộp hồ sơ (dd/MM/yyyy)
 *   description      – Mô tả công việc (ProseMirror index 0)
 *   benefits         – Quyền lợi (ProseMirror index 1)
 *   requirements     – Yêu cầu công việc (ProseMirror index 2)
 *   hrPic            – HR phụ trách (index 8)
 */
public class JobAdPage {

    private final WebDriver driver;
    private final WebDriverWait wait;

    // -----------------------------------------------------------------
    // Locators – đã xác minh qua DOM inspection
    // -----------------------------------------------------------------

    // Tiêu đề tin đăng
    private static final By INP_TITLE = By.cssSelector(
            "input[placeholder='Mời nhập tiêu đề']");

    // Số lượng tuyển dụng
    private static final By INP_NUM_RECRUITS = By.cssSelector(
            "input[placeholder='Mời nhập số lượng']");

    // Hạn nộp hồ sơ (Datepicker)
    private static final By INP_DEADLINE = By.cssSelector(
            "input[aria-label='Datepicker input'], .dp__input");

    // Mức lương (placeholder giống nhau, dùng index)
    private static final By INP_SALARY_INPUTS = By.cssSelector(
            "input[placeholder='Mời nhập']");

    // Dropdown popup button – tất cả đều dùng aria-label='Show popup'
    // Phân biệt bằng vị trí (index) hoặc label cha
    private static final By ALL_SELECTOR_BUTTONS = By.cssSelector(
            "button.selector[aria-label='Show popup']");

    // Nut "Luu va dang tin" – dropdown trigger cua Reka DropdownMenu
    // ID thuc te: reka-dropdown-menu-trigger-v-0-0-2
    // Fallback: button co text "Luu va dang tin" hoac aria-haspopup
    private static final By BTN_SUBMIT_TRIGGER = By.cssSelector(
            "#reka-dropdown-menu-trigger-v-0-0-2, "
            + "button[aria-haspopup='menu'], "
            + "button[aria-haspopup='true']");

    // Cac item trong dropdown visibility: role="menuitem"
    private static final By MENU_ITEMS = By.cssSelector("[role='menuitem']");

    // Rich text editor (Tiptap ProseMirror) – tất cả editors
    private static final By ALL_PROSEMIRROR = By.cssSelector(
            "div.tiptap.ProseMirror[role='textbox'], div.ProseMirror[role='textbox']");

    // Thông báo lỗi
    private static final By ERR_MESSAGE = By.cssSelector(
            "[class*='error']:not([style*='display:none']), " +
            "[class*='invalid']:not([style*='display:none']), " +
            "[class*='text-danger']:not([style*='display:none'])");

    // Toast thành công
    private static final By SUCCESS_TOAST = By.cssSelector(
            "[class*='success'], [class*='toast-success'], [class*='swal2-success']");

    // -----------------------------------------------------------------
    // Constructor
    // -----------------------------------------------------------------

    public JobAdPage(WebDriver driver, WebDriverWait wait) {
        this.driver = driver;
        this.wait   = wait;
    }

    // -----------------------------------------------------------------
    // Public API
    // -----------------------------------------------------------------

    /**
     * Điền dữ liệu vào form tạo tin tuyển dụng.
     *
     * @param data Map key=value từ ExcelReader/InputDataParser
     */
    public void fillForm(Map<String, String> data) {
        wait.until(ExpectedConditions.urlContains("/job-ad/create"));

        // -------------------------------------------------------
        // Dien THEO DUNG THU TU:
        // 1) Tieu de
        // 2) Dropdown: Phong ban -> Vitrí (phu thuoc) -> Cap bac -> ...
        // 3) Deadline (datepicker, phai mo popup rieng)
        // 4) So luong
        // 5) Muc luong
        // 6) Rich text
        // -------------------------------------------------------

        // Tieu de
        if (data.containsKey("title")) {
            typeIntoInput(INP_TITLE, data.get("title"));
        }

        // Dropdown index 0: Phong ban
        if (data.containsKey("department")) {
            clickSelectorAndChoose(0, data.get("department"));
            // Cho API tra ve options cho dropdown Vi tri
            // Dung wait thay vi fixed sleep de nhanh hon khi API phan hoi som
            try {
                new WebDriverWait(driver, Duration.ofMillis(1200))
                    .until(d -> {
                        List<WebElement> btns = d.findElements(ALL_SELECTOR_BUTTONS);
                        if (btns.size() < 2) return false;
                        // Vi tri dropdown (index 1) phai co aria-label khac 'Show popup' hoac da click duoc
                        return btns.size() >= 2;
                    });
            } catch (Exception ignored) { sleep(400); }
        }

        // Dropdown index 1: Vi tri (phai sau Phong ban)
        if (data.containsKey("position")) {
            clickSelectorAndChoose(1, data.get("position"));
        }

        // Dropdown index 2: Cap bac
        if (data.containsKey("level")) {
            clickSelectorAndChoose(2, data.get("level"));
        }

        // Dropdown index 3: Nganh nghe (khong bat buoc)
        if (data.containsKey("industry")) {
            clickSelectorAndChoose(3, data.get("industry"));
        }

        // Dropdown index 4: Dia diem lam viec
        if (data.containsKey("location")) {
            clickSelectorAndChoose(4, data.get("location"));
        }

        // Dropdown index 5: Loai hinh cong viec
        if (data.containsKey("jobType")) {
            clickSelectorAndChoose(5, data.get("jobType"));
        }

        // Han nop ho so (datepicker - sau cac dropdown)
        if (data.containsKey("deadline")) {
            closeAnyOpenPopup(); // Dam bao khong co popup nao dang mo
            typeIntoDatepicker(data.get("deadline"));
        }

        // So luong tuyen dung
        if (data.containsKey("numberOfRecruits")) {
            typeIntoInput(INP_NUM_RECRUITS, data.get("numberOfRecruits"));
        }

        // Dropdown index 6: Hinh thuc luong
        if (data.containsKey("salaryMethod")) {
            clickSelectorAndChoose(6, data.get("salaryMethod"));
        }

        // Muc luong tu (chi hien khi salaryMethod = "Theo khoang")
        if (data.containsKey("salaryFrom")) {
            typeSalaryField(0, data.get("salaryFrom"));
        }

        // Muc luong den
        if (data.containsKey("salaryTo")) {
            typeSalaryField(1, data.get("salaryTo"));
        }

        // Dropdown index 7: Loai tien (chi hien khi Theo khoang)
        // Khi Tho thuan: currency an di, HR tro thanh index 7 thay vi 8
        boolean hasCurrency = data.containsKey("currency");
        if (hasCurrency) {
            clickSelectorAndChoose(7, data.get("currency"));
        }

        // Dropdown HR phu trach: index 8 neu co Loai tien, index 7 neu khong
        if (data.containsKey("hrPic")) {
            int hrIndex = hasCurrency ? 8 : 7;
            clickSelectorAndChoose(hrIndex, data.get("hrPic"));
        }

        // Rich text index 0: Mo ta cong viec
        if (data.containsKey("description")) {
            typeProseMirror(0, data.get("description"));
        }

        // Rich text index 1: Quyen loi
        if (data.containsKey("benefits")) {
            typeProseMirror(1, data.get("benefits"));
        }

        // Rich text index 2: Yeu cau cong viec
        if (data.containsKey("requirements")) {
            typeProseMirror(2, data.get("requirements"));
        }
    }

    /**
     * Click nut "Luu va dang tin" (Reka dropdown trigger),
     * sau do chon che do hien thi tu menu (role=menuitem).
     *
     * Flow dung theo DOM thuc te:
     *   1. Click trigger (mo dropdown)
     *   2. Cho [role='menuitem'] hien ra
     *   3. Click item khop text ("Cong khai" / "Noi bo")
     */
    public void submitWithVisibility(String visibilityLabel) {
        try {
            // Tim tat ca button/label co text "Noi bo" hoac "Cong khai"
            // Buoc 1: Click trigger de mo dropdown "Luu va dang tin"
            WebElement trigger = wait.until(
                    ExpectedConditions.elementToBeClickable(BTN_SUBMIT_TRIGGER));
            ((JavascriptExecutor) driver).executeScript(
                    "arguments[0].scrollIntoView({block:'center'});", trigger);
            trigger.click();
            System.out.printf("[JobAdPage] Da click trigger 'Luu va dang tin'%n");

            // Buoc 2: Cho dropdown mo (role='menuitem' hien ra)
            wait.until(ExpectedConditions.visibilityOfElementLocated(MENU_ITEMS));
            // Khong can sleep - wait.until da dam bao element visible

            // Buoc 3: Tim va click menuitem khop text
            List<WebElement> items = driver.findElements(MENU_ITEMS);
            WebElement chosen = null;
            for (WebElement item : items) {
                String txt = item.getText().trim();
                if (txt.equals(visibilityLabel) || txt.contains(visibilityLabel)) {
                    chosen = item;
                    break;
                }
            }

            if (chosen != null) {
                try {
                    chosen.click();
                } catch (ElementClickInterceptedException ex) {
                    ((JavascriptExecutor) driver).executeScript("arguments[0].click();", chosen);
                }
                System.out.printf("[JobAdPage] Da chon visibility: %s%n", visibilityLabel);
            } else {
                // Fallback: JS scan innerText
                Boolean ok = (Boolean) ((JavascriptExecutor) driver).executeScript(
                    "var items = document.querySelectorAll('[role=\"menuitem\"]');"
                    + "for (var i = 0; i < items.length; i++) {"
                    + "  if (items[i].innerText.trim().indexOf(arguments[0]) >= 0) {"
                    + "    items[i].click(); return true;"
                    + "  }"
                    + "}"
                    + "return false;",
                    visibilityLabel);
                System.err.printf("[JobAdPage] %s menuitem '%s'%n",
                        Boolean.TRUE.equals(ok) ? "(JS) Da chon" : "Khong tim thay",
                        visibilityLabel);
            }
            sleep(150);
        } catch (Exception e) {
            System.err.println("[JobAdPage] submitWithVisibility loi: " + e.getMessage());
        }
    }

    /** Shortcut: submit voi "Cong khai" (mac dinh). */
    public void submit() {
        submitWithVisibility("C\u00f4ng khai"); // "Công khai"
    }

    /**
     * Kiem tra nut trigger co duoc kich hoat khong.
     */
    public boolean isPostButtonEnabled() {
        try {
            List<WebElement> btns = driver.findElements(BTN_SUBMIT_TRIGGER);
            if (btns.isEmpty()) return false;
            WebElement btn = btns.get(0);
            String cls = btn.getAttribute("class");
            return !cls.contains("disabled") && btn.isEnabled();
        } catch (Exception e) {
            return false;
        }
    }


    /**
     * Lấy toàn bộ thông báo lỗi hiển thị trên trang.
     */
    public String getAllErrorMessages() {
        try {
            List<WebElement> errors = driver.findElements(ERR_MESSAGE);
            StringBuilder sb = new StringBuilder();
            for (WebElement el : errors) {
                String txt = el.getText().trim();
                if (!txt.isEmpty()) {
                    if (sb.length() > 0) sb.append(" | ");
                    sb.append(txt);
                }
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    /**
     * Lấy thông báo lỗi (phiên bản ngắn, lấy 1 phần tử đầu tiên).
     */
    public String getErrorMessage() {
        try {
            WebDriverWait short5s = new WebDriverWait(driver, Duration.ofSeconds(5));
            WebElement el = short5s.until(
                    ExpectedConditions.visibilityOfElementLocated(ERR_MESSAGE));
            return el.getText().trim();
        } catch (Exception e) {
            return "";
        }
    }

    /**
     * Lấy thông báo thành công (toast / dialog).
     */
    public String getSuccessMessage() {
        try {
            WebDriverWait short8s = new WebDriverWait(driver, Duration.ofSeconds(8));
            WebElement el = short8s.until(
                    ExpectedConditions.visibilityOfElementLocated(SUCCESS_TOAST));
            return el.getText().trim();
        } catch (Exception e) {
            return "";
        }
    }

    /**
     * Kiểm tra có chuyển về trang danh sách sau khi tạo thành công.
     */
    public boolean isRedirectedToList() {
        try {
            WebDriverWait short6s = new WebDriverWait(driver, Duration.ofSeconds(6));
            return short6s.until(d ->
                    d.getCurrentUrl().contains("/org/job-ad")
                    && !d.getCurrentUrl().contains("/create"));
        } catch (Exception e) {
            return false;
        }
    }

    // -----------------------------------------------------------------
    // Private helpers
    // -----------------------------------------------------------------

    /** Nhập văn bản vào input thông thường */
    private void typeIntoInput(By locator, String value) {
        try {
            WebElement el = wait.until(ExpectedConditions.elementToBeClickable(locator));
            el.clear();
            if (value != null) el.sendKeys(value);
        } catch (Exception e) {
            System.err.println("[JobAdPage] typeIntoInput lỗi: " + locator + " – " + e.getMessage());
        }
    }

    /**
     * Nhap ngay vao Datepicker cua vue-datepicker (dp__).
     * Input la READONLY (inputmode='none'), khong the gõ phim.
     * Phai click qua giao dien calendar: mo popup → navigate thang/nam → click ngay → Select.
     *
     * @param dateValue dinh dang "dd/MM/yyyy", vi du "05/06/2026"
     */
    private void typeIntoDatepicker(String dateValue) {
        try {
            if (dateValue == null || dateValue.isEmpty()) return;

            String[] parts = dateValue.trim().split("/");
            if (parts.length != 3) {
                System.err.println("[JobAdPage] Date format sai, expected dd/MM/yyyy: " + dateValue);
                return;
            }
            int targetDay   = Integer.parseInt(parts[0].trim());
            int targetMonth = Integer.parseInt(parts[1].trim()); // 1-based
            int targetYear  = Integer.parseInt(parts[2].trim());

            // 1. Tim input datepicker va click de mo calendar
            WebElement dpInput = wait.until(
                    ExpectedConditions.presenceOfElementLocated(INP_DEADLINE));
            ((JavascriptExecutor) driver).executeScript(
                    "arguments[0].scrollIntoView({block:'center'});", dpInput);
            sleep(100);
            // Input la readonly -> phai click via JS de mo calendar
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", dpInput);

            // 2. Doi calendar menu hien ra
            By calMenu = By.cssSelector(".dp__menu");
            wait.until(ExpectedConditions.visibilityOfElementLocated(calMenu));
            sleep(100);

            // 3. Navigate den dung thang/nam (toi da 48 lan click mui ten)
            // QUAN TRONG: vue-datepicker hien thi thang viet tat (Jan, Feb...) khong phai full name!
            String[] MONTHS_FULL  = {"January","February","March","April","May","June",
                                     "July","August","September","October","November","December"};
            String[] MONTHS_SHORT = {"Jan","Feb","Mar","Apr","May","Jun",
                                     "Jul","Aug","Sep","Oct","Nov","Dec"};

            for (int nav = 0; nav < 48; nav++) {
                // Doc thang/nam hien tai tu header
                // QUAN TRONG: Dung '.dp__month_year_select' (khong phai tat ca button
                // trong wrap, vi se bao gom ca nut mui ten <- ->)
                List<WebElement> monthYearSelects = driver.findElements(
                        By.cssSelector(".dp__month_year_select"));
                if (monthYearSelects.size() < 2) {
                    // Fallback: doc tat ca button va tim theo pattern
                    List<WebElement> allBtns = driver.findElements(
                            By.cssSelector(".dp__month_year_wrap button"));
                    // Tim button co text la ten thang (khong phai so va khong phai ky tu)
                    monthYearSelects = allBtns.stream()
                            .filter(b -> {
                                String t = b.getText().trim();
                                return !t.isEmpty() && !t.matches("\\d+")
                                        && t.length() > 2; // thang co it nhat 3 ky tu
                            })
                            .collect(java.util.stream.Collectors.toList());
                    if (monthYearSelects.isEmpty()) break;
                }

                String monthText = monthYearSelects.get(0).getText().trim();
                int currentMonth = -1;
                for (int m = 0; m < MONTHS_FULL.length; m++) {
                    // So sanh ca full name lan abbreviated (Jan/January, Feb/February...)
                    if (MONTHS_FULL[m].equalsIgnoreCase(monthText)
                            || MONTHS_SHORT[m].equalsIgnoreCase(monthText)) {
                        currentMonth = m + 1;
                        break;
                    }
                }

                // Doc nam: button thu 2 trong month_year_select hoac button co text la so 4 chu so
                int currentYear = -1;
                if (monthYearSelects.size() >= 2) {
                    try {
                        currentYear = Integer.parseInt(monthYearSelects.get(1).getText().trim());
                    } catch (NumberFormatException ignored2) {}
                }
                if (currentYear == -1) {
                    // Fallback: tim button co text la 4 chu so trong wrap
                    for (WebElement b : driver.findElements(
                            By.cssSelector(".dp__month_year_wrap button"))) {
                        try {
                            int y = Integer.parseInt(b.getText().trim());
                            if (y > 2000 && y < 2100) { currentYear = y; break; }
                        } catch (NumberFormatException ignored3) {}
                    }
                }
                if (currentYear == -1) break;

                System.out.printf("[Datepicker] Hien tai: %s (%d) %d | Muc tieu: thang %d nam %d%n",
                        monthText, currentMonth, currentYear, targetMonth, targetYear);

                if (currentYear == targetYear && currentMonth == targetMonth) break;

                // Guard: neu currentMonth = -1 (khong match) -> khong navigate, break
                if (currentMonth == -1) {
                    System.err.println("[Datepicker] Khong nhan dien duoc ten thang: '" + monthText + "'");
                    break;
                }

                boolean goNext = (currentYear < targetYear)
                        || (currentYear == targetYear && currentMonth < targetMonth);

                // Nut mui ten: [aria-label='Next month'] hoac [aria-label='Previous month']
                String navLabel = goNext ? "Next month" : "Previous month";
                List<WebElement> navBtns = driver.findElements(
                        By.cssSelector("[aria-label='" + navLabel + "']"));
                if (!navBtns.isEmpty()) {
                    navBtns.get(0).click();
                } else {
                    // Fallback: tim theo class hoac vi tri trong header
                    List<WebElement> arrows = driver.findElements(
                            By.cssSelector(".dp__calendar_header_arrow, .dp__inner_nav"));
                    if (arrows.size() >= 2) {
                        (goNext ? arrows.get(arrows.size() - 1) : arrows.get(0)).click();
                    } else {
                        System.err.println("[Datepicker] Khong tim thay nut navigate!");
                        break;
                    }
                }
                sleep(150); // Giam tu 400ms
            }

            // 4. Click ngay dung trong calendar
            // Cac o ngay hien tai: .dp__calendar_item:not(.dp__cell_offset):not(.dp__cell_disabled)
            String dayStr = String.valueOf(targetDay);
            List<WebElement> dayCells = driver.findElements(
                    By.cssSelector(".dp__calendar_item:not(.dp__cell_offset)"));
            boolean dayClicked = false;
            for (WebElement cell : dayCells) {
                List<WebElement> inner = cell.findElements(
                        By.cssSelector(".dp__cell_inner"));
                String cellText = inner.isEmpty() ? cell.getText().trim()
                                                  : inner.get(0).getText().trim();
                if (cellText.equals(dayStr)
                        && !cell.getAttribute("class").contains("dp__cell_disabled")) {
                    cell.click();
                    dayClicked = true;
                    break;
                }
            }
            if (!dayClicked) {
                System.err.println("[JobAdPage] Khong tim thay ngay " + targetDay
                        + " trong calendar.");
            }
            sleep(100);

            // 5. Click nut "Select" de xac nhan
            // Uu tien CSS class cua vue-datepicker, fallback sang tim theo text
            boolean selectClicked = false;
            List<WebElement> selectBtns = driver.findElements(
                    By.cssSelector(".dp__action_select"));
            if (!selectBtns.isEmpty()) {
                selectBtns.get(0).click();
                selectClicked = true;
            } else {
                List<WebElement> actionBtns = driver.findElements(
                        By.cssSelector(".dp__action_buttons button"));
                for (WebElement btn : actionBtns) {
                    String txt = btn.getText().trim();
                    if (txt.equalsIgnoreCase("Select") || txt.equalsIgnoreCase("OK")
                            || txt.equalsIgnoreCase("Chon")) {
                        btn.click();
                        selectClicked = true;
                        break;
                    }
                }
            }
            if (!selectClicked) {
                System.err.println("[Datepicker] Khong tim thay nut Select/OK!");
            }
            sleep(100);

            // Doi calendar dong lai
            try {
                new WebDriverWait(driver, Duration.ofSeconds(2))
                        .until(ExpectedConditions.invisibilityOfElementLocated(
                                By.cssSelector(".dp__menu")));
            } catch (Exception ignored) {
                // Neu calendar chua dong, gui ESC
                driver.findElement(By.cssSelector("body")).sendKeys(Keys.ESCAPE);
                sleep(100);
            }

        } catch (Exception e) {
            System.err.println("[JobAdPage] typeIntoDatepicker loi: " + e.getMessage());
        }
    }

    /** Dong bat ky popup nao dang mo (ESC + click body) */
    private void closeAnyOpenPopup() {
        try {
            driver.findElement(By.cssSelector("body")).sendKeys(Keys.ESCAPE);
            sleep(100);
        } catch (Exception ignored) {}
    }

    /** Sleep an toan (khong throw checked exception) */
    private static void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException ignored) {}
    }

    /**
     * Click vao dropdown popup (button.selector) theo index,
     * sau do chon item co text tuong ung trong popup.
     *
     * App dung Reka UI Combobox, cac item co attribute:
     *   role="option"  va  data-reka-collection-item=""
     *
     * @param selectorIndex index cua button trong danh sach ALL_SELECTOR_BUTTONS
     * @param optionText    text hien thi cua option can chon
     */
    private void clickSelectorAndChoose(int selectorIndex, String optionText) {
        try {
            // Lay danh sach tat ca nut selector va click vao cai can
            List<WebElement> selectors = wait.until(
                    ExpectedConditions.presenceOfAllElementsLocatedBy(ALL_SELECTOR_BUTTONS));

            if (selectorIndex >= selectors.size()) {
                System.err.println("[JobAdPage] Khong tim thay selector index " + selectorIndex
                        + " (tong so: " + selectors.size() + ")");
                return;
            }

            // Scroll + click nut mo dropdown
            WebElement selectorBtn = selectors.get(selectorIndex);
            ((JavascriptExecutor) driver).executeScript(
                    "arguments[0].scrollIntoView({block:'center'});", selectorBtn);
            selectorBtn.click();

            // Cho popup hien ra (Reka UI dung role='option' cho tung item)
            // Thu 2 chien luoc:
            // 1. Tim boi role='option' + text khop chinh xac
            // 2. Tim boi id bat dau bang 'reka-combobox-item'
            WebElement option = null;
            try {
                // Chien luoc 1: role='option' visible
                By roleOptionLocator = By.cssSelector("[role='option']");
                wait.until(ExpectedConditions.visibilityOfElementLocated(roleOptionLocator));
                List<WebElement> options = driver.findElements(roleOptionLocator);
                for (WebElement opt : options) {
                    if (opt.isDisplayed() && opt.getText().trim().equals(optionText)) {
                        option = opt;
                        break;
                    }
                }
                // Fallback: contains (neu text co leading/trailing space)
                if (option == null) {
                    for (WebElement opt : options) {
                        if (opt.isDisplayed() && opt.getText().trim().contains(optionText)) {
                            option = opt;
                            break;
                        }
                    }
                }
            } catch (Exception ignored) {}

            if (option == null) {
                // Fallback: Thu type-to-search (danh cho searchable combobox nhu HR picker)
                // Tim input trong popup va go text de filter ket qua
                try {
                    List<WebElement> searchInputs = driver.findElements(
                            By.cssSelector("[role='combobox'] input, [role='listbox'] input, " +
                                           ".reka-combobox-input, input[type='text']:not([readonly])"));
                    if (!searchInputs.isEmpty()) {
                        WebElement searchInput = searchInputs.get(searchInputs.size() - 1);
                        searchInput.clear();
                        // Go tung ky tu de trigger search event
                        String searchText = optionText.split(" ")[0]; // Lay tu dau tien de tim kiem
                        searchInput.sendKeys(searchText);
                        sleep(300); // Cho debounce search

                        // Kiem tra lai options sau khi search
                        List<WebElement> filtered = driver.findElements(By.cssSelector("[role='option']"));
                        for (WebElement opt : filtered) {
                            if (opt.isDisplayed() && opt.getText().trim().contains(searchText)) {
                                option = opt;
                                break;
                            }
                        }
                        // Neu van khong tim duoc, thu full text
                        if (option == null) {
                            searchInput.clear();
                            searchInput.sendKeys(optionText);
                            sleep(300);
                            filtered = driver.findElements(By.cssSelector("[role='option']"));
                            if (!filtered.isEmpty() && filtered.get(0).isDisplayed()) {
                                option = filtered.get(0);
                            }
                        }
                    }
                } catch (Exception searchEx) { /* ignore */ }
            }

            if (option == null) {
                System.err.println("[JobAdPage] Khong tim thay option '" + optionText
                        + "' trong dropdown " + selectorIndex);
                driver.findElement(By.cssSelector("body")).sendKeys(Keys.ESCAPE);
                return;
            }

            // Click option (dung JS neu bi che khuat)
            try {
                option.click();
            } catch (ElementClickInterceptedException e) {
                ((JavascriptExecutor) driver).executeScript("arguments[0].click();", option);
            }

            // Doi popup dong lai (timeout 500ms - du nhanh)
            try {
                new WebDriverWait(driver, Duration.ofMillis(500))
                        .until(ExpectedConditions.invisibilityOfElementLocated(
                                By.cssSelector("[role='option']")));
            } catch (Exception ignored) {
                try {
                    driver.findElement(By.cssSelector("body")).sendKeys(Keys.ESCAPE);
                    sleep(100);
                } catch (Exception e2) { /* ignore */ }
            }

        } catch (Exception e) {
            System.err.println("[JobAdPage] clickSelectorAndChoose(" + selectorIndex
                    + ", '" + optionText + "') loi: " + e.getMessage());
        }
    }


    /**
     * Nhập giá trị vào ô lương (dùng index trong danh sách input[placeholder='Mời nhập']).
     *
     * @param inputIndex 0 = lương từ, 1 = lương đến
     * @param value      giá trị cần nhập
     */
    private void typeSalaryField(int inputIndex, String value) {
        try {
            List<WebElement> salaryInputs = wait.until(
                    ExpectedConditions.presenceOfAllElementsLocatedBy(INP_SALARY_INPUTS));
            if (inputIndex >= salaryInputs.size()) {
                System.err.println("[JobAdPage] Không tìm thấy salary input index " + inputIndex);
                return;
            }
            WebElement el = salaryInputs.get(inputIndex);
            el.clear();
            if (value != null) el.sendKeys(value);
        } catch (Exception e) {
            System.err.println("[JobAdPage] typeSalaryField(" + inputIndex
                    + ") lỗi: " + e.getMessage());
        }
    }

    /**
    /**
     * Nhap noi dung vao Tiptap/ProseMirror editor bang JavaScript.
     * Nhanh hon sendKeys ~5-10x, tranh loi "element not interactable".
     *
     * @param editorIndex 0 = Mo ta, 1 = Quyen loi, 2 = Yeu cau
     * @param text        noi dung can nhap
     */
    private void typeProseMirror(int editorIndex, String text) {
        if (text == null || text.isEmpty()) return;
        try {
            List<WebElement> editors = wait.until(
                    ExpectedConditions.presenceOfAllElementsLocatedBy(ALL_PROSEMIRROR));
            if (editorIndex >= editors.size()) {
                System.err.println("[JobAdPage] Khong tim thay ProseMirror index " + editorIndex);
                return;
            }
            WebElement editor = editors.get(editorIndex);
            ((JavascriptExecutor) driver).executeScript(
                    "arguments[0].scrollIntoView({block:'center'});", editor);

            // Phuong phap 1: focus + execCommand (nhanh, hoat dong voi contenteditable)
            try {
                ((JavascriptExecutor) driver).executeScript(
                    "arguments[0].focus();" +
                    "document.execCommand('selectAll', false, null);" +
                    "document.execCommand('insertText', false, arguments[1]);",
                    editor, text);
                // Trigger input event de Tiptap cap nhat internal state
                ((JavascriptExecutor) driver).executeScript(
                    "arguments[0].dispatchEvent(new Event('input', {bubbles: true}));",
                    editor);
                return;
            } catch (Exception ignored) {}

            // Phuong phap 2: set innerHTML truc tiep (fallback)
            try {
                String escaped = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
                ((JavascriptExecutor) driver).executeScript(
                    "var el = arguments[0]; el.focus();" +
                    "el.innerHTML = '<p>' + arguments[1] + '</p>';" +
                    "el.dispatchEvent(new Event('input', {bubbles:true}));" +
                    "el.dispatchEvent(new Event('change', {bubbles:true}));",
                    editor, escaped);
                return;
            } catch (Exception ignored2) {}

            // Phuong phap 3: sendKeys (fallback cuoi cung)
            editor.click();
            editor.sendKeys(Keys.CONTROL + "a");
            editor.sendKeys(text);

        } catch (Exception e) {
            System.err.println("[JobAdPage] typeProseMirror(" + editorIndex
                    + ") loi: " + e.getMessage());
        }
    }
}
