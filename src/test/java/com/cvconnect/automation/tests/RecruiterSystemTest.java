package com.cvconnect.automation.tests;

import com.cvconnect.automation.pages.CandidatePage;
import com.cvconnect.automation.pages.LoginPage;
import io.github.bonigarcia.wdm.WebDriverManager;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.testng.Assert;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

public class RecruiterSystemTest {
    private WebDriver driver;
    private LoginPage loginPage;
    private CandidatePage candidatePage;

    @BeforeClass
    public void setup() {
        WebDriverManager.chromedriver().setup();
        driver = new ChromeDriver();
        driver.manage().window().maximize();
        driver.get("http://localhost:3000/");
        
        loginPage = new LoginPage(driver);
        candidatePage = new CandidatePage(driver);
    }

    @Test(priority = 1)
    public void testLoginAndRoleSwitch() {
        loginPage.login("admin_test", "Password123!");
        loginPage.switchRoleToRecruiter();
        Assert.assertTrue(driver.getCurrentUrl().contains("dashboard"), "Login failed or role not switched");
    }

    @Test(priority = 2, dependsOnMethods = "testLoginAndRoleSwitch")
    public void testCandidateListDisplay() {
        candidatePage.goToCandidateList();
        Assert.assertTrue(candidatePage.getCandidateCount() > 0, "Candidate list is empty");
    }

    @Test(priority = 3, dependsOnMethods = "testCandidateListDisplay")
    public void testSearchCandidate() {
        candidatePage.searchByName("Nguyễn Văn A");
        // Verify result contains the name
        Assert.assertTrue(driver.getPageSource().contains("Nguyễn Văn A"), "Search failed");
    }

    @Test(priority = 4, dependsOnMethods = "testSearchCandidate")
    public void testTabNavigation() {
        candidatePage.viewFirstCandidateDetail();
        candidatePage.switchTab("Đánh giá");
        Assert.assertTrue(driver.getCurrentUrl().contains("tab=evaluation"), "Tab switch failed");
        
        candidatePage.switchTab("Lịch");
        Assert.assertTrue(driver.getCurrentUrl().contains("tab=schedule"), "Tab switch failed");
    }

    @AfterClass
    public void tearDown() {
        if (driver != null) {
            driver.quit();
        }
    }
}
