package com.cvconnect.selenium.jobad;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.util.List;

/**
 * JobListPage - Page Object cho man hinh danh sach tin tuyen dung.
 *
 * URL: http://localhost:3000/org/job-ad?pageIndex=0&pageSize=10
 *
 * Luu y: khong dung tieng Viet trong XPath/CSS selector.
 */
public class JobListPage {

    private final WebDriver driver;
    private final WebDriverWait wait;

    // Nut "Tao moi" - tim tat ca button roi loc theo text JS
    // Khong dung XPath chua tieng Viet vi se bi loi encoding tren Windows
    private static final By ALL_BUTTONS = By.cssSelector("button");

    public JobListPage(WebDriver driver, WebDriverWait wait) {
        this.driver = driver;
        this.wait   = wait;
    }

    /**
     * Mo trang danh sach tin tuyen dung va doi page load.
     */
    public void open(String baseUrl) {
        driver.get(baseUrl + "/org/job-ad?pageIndex=0&pageSize=10");
        // Doi bat ky button nao xuat hien (trang da render)
        wait.until(ExpectedConditions.presenceOfElementLocated(ALL_BUTTONS));
        // Cho them 1 giay de SPA render xong
        try { Thread.sleep(1500); } catch (InterruptedException ignored) {}
    }

    /**
     * Nhan nut "Tao moi" (Tim nut co text chua "Tao" hoac "moi" = T\u1ea1o m\u1edbi).
     * Su dung JavaScript getText() de tranh encoding issue trong XPath.
     */
    public void clickCreateNewJob() {
        WebElement createBtn = findCreateButton();
        if (createBtn == null) {
            throw new RuntimeException("Khong tim thay nut Tao moi tren trang danh sach");
        }
        // Scroll into view va click
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].scrollIntoView(true);", createBtn);
        createBtn.click();
        wait.until(ExpectedConditions.urlContains("/job-ad/create"));
    }

    public boolean isOnJobListPage() {
        return driver.getCurrentUrl().contains("/org/job-ad");
    }

    // ----------------------------------------------------------------
    // Helper
    // ----------------------------------------------------------------

    /**
     * Tim nut "Tao moi" bang cach doc text cua tung button qua JavaScript
     * (tranh XPath voi tieng Viet bi loi encoding).
     */
    private WebElement findCreateButton() {
        List<WebElement> buttons = driver.findElements(ALL_BUTTONS);
        for (WebElement btn : buttons) {
            try {
                String text = btn.getText().trim();
                // "T\u1ea1o m\u1edbi" = "Tao moi" - tim nut co text tuong tu
                if (text.contains("m\u1edbi") || text.contains("T\u1ea1o")
                        || text.equalsIgnoreCase("Create")
                        || text.equalsIgnoreCase("New")) {
                    if (btn.isDisplayed() && btn.isEnabled()) {
                        return btn;
                    }
                }
            } catch (Exception ignored) {}
        }
        // Fallback: nut cuoi cung co gia tri (thuong la nut action chinh)
        // Tim nut co class chua "primary" hoac "create" hoac "add"
        List<WebElement> actionBtns = driver.findElements(
                By.cssSelector("button[class*='primary'], button[class*='create']," +
                        " button[class*='add'], button[class*='btn-primary']"));
        for (WebElement btn : actionBtns) {
            if (btn.isDisplayed() && btn.isEnabled()) return btn;
        }
        return null;
    }
}
