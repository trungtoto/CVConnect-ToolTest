package com.cvconnect.qa.tooltest;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

import static com.cvconnect.qa.tooltest.Json.MAPPER;

final class HarnessPage {
    private final WebDriver driver;
    private final WebDriverWait wait;

    HarnessPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(20));
    }

    void open() {
        driver.get(PathsConfig.HARNESS_URL + "/");
        wait.until(d -> d.findElement(By.cssSelector("[data-testid='page-title']")).isDisplayed());
    }

    String login() {
        setValue("login-username", "orgadmin1");
        setValue("login-password", "123456");
        driver.findElement(By.cssSelector("[data-testid='login-button']")).click();
        wait.until(d -> text("auth-status").contains("Authenticated as"));
        return text("auth-status");
    }

    HarnessResponse sendRequest(String method, String endpoint) {
        return sendRequest(method, endpoint, null);
    }

    HarnessResponse sendRequest(String method, String endpoint, JsonNode body) {
        setSelect("request-method", method);
        setValue("request-endpoint", endpoint);
        try {
            setValue("request-body", body == null ? "{}" : MAPPER.writeValueAsString(body));
        } catch (JsonProcessingException exception) {
            throw new RuntimeException("Unable to serialize request body", exception);
        }
        driver.findElement(By.cssSelector("[data-testid='send-button']")).click();
        wait.until(d -> {
            String status = text("request-status");
            return status.contains("Request completed") || status.contains("Request error") || status.contains("Invalid JSON");
        });
        String rawBody = driver.findElement(By.cssSelector("[data-testid='response-body']")).getAttribute("value");
        JsonNode parsedBody;
        try {
            parsedBody = rawBody == null || rawBody.isBlank() ? MAPPER.nullNode() : MAPPER.readTree(rawBody);
        } catch (JsonProcessingException exception) {
            parsedBody = MAPPER.getNodeFactory().textNode(rawBody);
        }
        return new HarnessResponse(
                text("request-status"),
                parseInt(text("response-http-status")),
                text("response-business-code"),
                parseInt(text("response-elapsed")),
                parsedBody
        );
    }

    void screenshot(Path path) {
        try {
            Files.createDirectories(path.getParent());
            Files.copy(((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE).toPath(), path,
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException exception) {
            throw new RuntimeException("Unable to write screenshot: " + path, exception);
        }
    }

    private void setValue(String testId, String value) {
        WebElement element = driver.findElement(By.cssSelector("[data-testid='" + testId + "']"));
        ((JavascriptExecutor) driver).executeScript("arguments[0].value = '';", element);
        element.clear();
        element.sendKeys(value);
    }

    private void setSelect(String testId, String value) {
        WebElement element = driver.findElement(By.cssSelector("[data-testid='" + testId + "']"));
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].value = arguments[1]; arguments[0].dispatchEvent(new Event('change', { bubbles: true }));",
                element,
                value
        );
    }

    private String text(String testId) {
        return driver.findElement(By.cssSelector("[data-testid='" + testId + "']")).getText().trim();
    }

    private static int parseInt(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            return 0;
        }
    }
}
