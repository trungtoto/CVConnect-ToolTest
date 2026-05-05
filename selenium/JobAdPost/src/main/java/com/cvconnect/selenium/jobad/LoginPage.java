package com.cvconnect.selenium.jobad;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;

/**
 * LoginPage - Page Object cho man hinh dang nhap.
 * URL thuc te cua Nuxt.js app: /auth/login
 *
 * Luu y:
 *  - Khong dung ky tu tieng Viet trong CSS/XPath selector.
 *  - open() xu ly ca truong hop chua dang nhap va da co session.
 *  - Dung wait 30s thay vi 20s de bu cho Nuxt.js hydration time.
 */
public class LoginPage {

    private final WebDriver driver;
    private final WebDriverWait wait;

    // Wait 30s rieng cho login – bu cho Nuxt.js client-side hydration
    private final WebDriverWait loginWait;

    // Password input - chac chan co type='password'
    private final By passwordInput = By.cssSelector("input[type='password']");

    // Login button
    private final By loginButton = By.xpath(
            "//button[@type='submit' or contains(@class,'login') or contains(@class,'Login')]" +
            " | //input[@type='submit']"
    );

    public LoginPage(WebDriver driver, WebDriverWait wait) {
        this.driver    = driver;
        this.wait      = wait;
        this.loginWait = new WebDriverWait(driver, Duration.ofSeconds(30));
    }

    /**
     * Mo trang dang nhap.
     * - Neu app redirect ve dashboard (da co session), method tra ve ngay
     *   ma khong throw exception.
     * - Neu chua dang nhap, cho form render voi timeout 30s.
     */
    public void open(String baseUrl) {
        driver.get(baseUrl + "/auth/login");

        // Buoc 1: Cho document.readyState = 'complete' (page tai xong)
        new WebDriverWait(driver, Duration.ofSeconds(30)).until(d ->
                "complete".equals(((JavascriptExecutor) d)
                        .executeScript("return document.readyState")));

        // Buoc 2: Cho Nuxt.js hydration (SPA can them thoi gian render)
        try { Thread.sleep(2000); } catch (InterruptedException ignored) {}

        // Buoc 3: Kiem tra co bi redirect khong (da dang nhap -> ve dashboard)
        String currentUrl = driver.getCurrentUrl();
        if (!currentUrl.contains("/auth/login") && !currentUrl.contains("/login")) {
            System.out.println("[LoginPage] Da co session, URL hien tai: " + currentUrl);
            return; // Da dang nhap san, khong can hien thi form
        }

        // Buoc 4: Cho password input hien thi (toi da 30s)
        try {
            loginWait.until(ExpectedConditions.visibilityOfElementLocated(passwordInput));
        } catch (Exception e) {
            // Thu lai: co the Nuxt render cham, cho them 3s va thu lai
            try { Thread.sleep(3000); } catch (InterruptedException ignored) {}
            loginWait.until(ExpectedConditions.visibilityOfElementLocated(passwordInput));
        }
    }

    /**
     * Thuc hien dang nhap va doi redirect thanh cong.
     */
    public void login(String username, String password) {
        // Kiem tra lan cuoi co o trang login khong
        if (!driver.getCurrentUrl().contains("/login")) {
            System.out.println("[LoginPage] Khong o trang login, bo qua login. URL: "
                    + driver.getCurrentUrl());
            return;
        }

        // Tim password field (30s timeout)
        WebElement passField = loginWait.until(
                ExpectedConditions.elementToBeClickable(passwordInput));

        // Tim username input
        WebElement userField = findUsernameInput();
        userField.clear();
        userField.sendKeys(username);

        // Nhap password
        passField.clear();
        passField.sendKeys(password);

        // Click nut submit
        WebElement submitBtn = loginWait.until(
                ExpectedConditions.elementToBeClickable(loginButton));
        submitBtn.click();

        // Doi redirect khoi /login (timeout 30s)
        new WebDriverWait(driver, Duration.ofSeconds(30)).until(
                ExpectedConditions.not(ExpectedConditions.urlContains("/login")));
    }

    public boolean isOnLoginPage() {
        return driver.getCurrentUrl().contains("/auth/login")
                || driver.getCurrentUrl().contains("/login");
    }

    // ----------------------------------------------------------------
    // Helper
    // ----------------------------------------------------------------

    /**
     * Tim username input: thu cac type pho bien, fallback sang input hien thi dau tien.
     */
    private WebElement findUsernameInput() {
        String[] types = {"text", "email", "tel", "username"};
        for (String t : types) {
            List<WebElement> els = driver.findElements(
                    By.cssSelector("input[type='" + t + "']"));
            for (WebElement el : els) {
                if (el.isDisplayed() && el.isEnabled()) return el;
            }
        }
        // Fallback: input hien thi bat ky, khong phai password
        List<WebElement> all = driver.findElements(
                By.cssSelector("input:not([type='password']):not([type='hidden'])"));
        for (WebElement el : all) {
            if (el.isDisplayed() && el.isEnabled()) return el;
        }
        throw new RuntimeException("[LoginPage] Khong tim thay username input tren trang login");
    }
}
