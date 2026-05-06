package com.cvconnect.automation.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import java.util.List;

public class CandidatePage extends BasePage {

    @FindBy(css = "a[href='/org/candidate']")
    private WebElement candidateMenu;

    @FindBy(css = "input[placeholder='Mời nhập tên']")
    private WebElement searchNameInput;

    @FindBy(css = "button.submit-button")
    private WebElement filterButton;

    @FindBy(css = "button.view-detail-btn")
    private List<WebElement> viewDetailButtons;

    @FindBy(css = "div.candidate-card")
    private List<WebElement> candidateCards;

    public CandidatePage(WebDriver driver) {
        super(driver);
    }

    public void goToCandidateList() {
        candidateMenu.click();
    }

    public void searchByName(String name) {
        searchNameInput.clear();
        searchNameInput.sendKeys(name);
        filterButton.click();
    }

    public int getCandidateCount() {
        return candidateCards.size();
    }

    public void viewFirstCandidateDetail() {
        if (!viewDetailButtons.isEmpty()) {
            viewDetailButtons.get(0).click();
        }
    }

    public void switchTab(String tabName) {
        // Tab names: Hồ sơ, Đánh giá, Lịch, Trò chuyện, Email đã gửi
        driver.findElement(By.xpath("//div[contains(text(),'" + tabName + "')]")).click();
    }
}
