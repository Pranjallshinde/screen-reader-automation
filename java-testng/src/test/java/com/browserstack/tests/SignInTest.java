package com.browserstack.tests;

import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

import com.browserstack.utils.ScreenReader;
import java.time.Duration;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

/**
 * Script 2: open the site, click Sign In, pick the first username and first password from the
 * dropdowns, log in and confirm the site returns to the home page. The SDK scans the page for this test.
 */
public class SignInTest {

    private static final String URL = "https://bstackdemo.com/";

    private WebDriver driver;
    private WebDriverWait wait;
    private ScreenReader sr;

    @BeforeMethod
    public void setUp() {
        // No DevTools window and no automation infobar, so NVDA starts on the page, not on browser chrome.
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--auto-open-devtools-for-tabs=false", "--disable-infobars", "--start-maximized");
        options.setExperimentalOption("excludeSwitches", new String[] {"enable-automation"});
        driver = new org.openqa.selenium.chrome.ChromeDriver(options);
        wait = new WebDriverWait(driver, Duration.ofSeconds(30));
        driver.get(URL);
        wait.until(ExpectedConditions.presenceOfElementLocated(By.cssSelector(".shelf-item")));
        sr = new ScreenReader(driver);
        sr.enable();
    }

    @AfterMethod(alwaysRun = true)
    public void tearDown() {
        if (driver != null) {
            try {
                sr.disable();
            } finally {
                driver.quit();
            }
        }
    }

    // react-select: clicking the visible control opens the menu, the first option is focused, Enter selects it.
    private void pickFirstOption(String containerCss, String expectedText) {
        WebElement container = driver.findElement(By.cssSelector(containerCss));
        container.click();
        new Actions(driver).sendKeys(Keys.ENTER).perform();
        wait.until(ExpectedConditions.textToBePresentInElement(container, expectedText));
    }

    @Test(description = "2 - Sign In -> first username + first password -> back on the home page")
    public void signInWithFirstUsernameAndPassword() {
        driver.findElement(By.cssSelector("#signin")).click();
        wait.until(ExpectedConditions.urlContains("/signin"));
        wait.until(ExpectedConditions.presenceOfElementLocated(By.cssSelector("#login-btn")));

        pickFirstOption("#username", "demouser");
        pickFirstOption("#password", "testingisfun99");
        driver.findElement(By.cssSelector("#login-btn")).click();

        // Logged in without a pending checkout: the site returns to the home page (?signin=true).
        wait.until(ExpectedConditions.urlContains("signin=true"));
        wait.until(ExpectedConditions.presenceOfElementLocated(By.cssSelector(".shelf-item")));
        assertFalse(driver.getCurrentUrl().contains("/signin?"), "still on the sign-in page");
        // Logged in: the header control that said "Sign In" now says "Logout".
        String header = driver.findElement(By.cssSelector("#signin")).getText();
        assertTrue(header.toLowerCase().contains("logout"), "header says: " + header);
    }
}
