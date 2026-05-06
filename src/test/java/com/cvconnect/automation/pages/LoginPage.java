package com.cvconnect.automation.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;

public class LoginPage extends BasePage {

    @FindBy(css = "input[placeholder='Tên đăng nhập']")
    private WebElement usernameInput;

    @FindBy(css = "input[placeholder='Mật khẩu']")
    private WebElement passwordInput;

    @FindBy(css = "button.login-btn")
    private WebElement loginButton;

    public LoginPage(WebDriver driver) {
        super(driver);
    }

    public void login(String username, String password) {
        usernameInput.sendKeys(username);
        passwordInput.sendKeys(password);
        loginButton.click();
    }

    public void switchRoleToRecruiter() {
        // Selector based on browser inspection
        driver.findElement(By.xpath("//span[contains(text(),'Chuyển đổi vai trò')]")).click();
        driver.findElement(By.xpath("//div[contains(text(),'Nhân viên tuyển dụng')]")).click();
        driver.findElement(By.xpath("//button[span[contains(text(),'Đổi vai trò')]]")).click();
    }
}
