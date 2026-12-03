package com.browserstack.tests;

import static org.testng.Assert.assertTrue;

import com.browserstack.utils.ScreenReader;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

/**
 * Script 1: navigate the whole home page with the screen reader (NVDA, Windows 11 + Chrome).
 * browserstack.yml has accessibility + srAutomation on, so the SDK scans the page for this test.
 */
public class PageNavigationTest {

    private static final String URL = "https://bstackdemo.com/";
    private static final int MAX_STEPS = 60;

    private WebDriver driver;
    private ScreenReader sr;

    private static boolean has(String text, String regex) {
        return Pattern.compile(regex, Pattern.CASE_INSENSITIVE).matcher(text).find();
    }

    @BeforeMethod
    public void setUp() {
        driver = new org.openqa.selenium.chrome.ChromeDriver(new ChromeOptions());
        driver.get(URL);
        new WebDriverWait(driver, Duration.ofSeconds(20))
                .until(ExpectedConditions.presenceOfElementLocated(By.cssSelector(".shelf-item")));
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

    @Test(description = "1 - NVDA navigates the whole home page", timeOut = 1200000)
    public void walksWholeHomePage() {
        // next_focusable_item skips plain text, so make readable text focusable (test-side only).
        ((JavascriptExecutor) driver).executeScript(
                "document.querySelectorAll('h3, h4, .shelf-item__title, .shelf-item__price, .shelf-item__buy-btn')"
                        + ".forEach(function (e) { if (!e.hasAttribute('tabindex')) e.setAttribute('tabindex', '0'); });");

        List<String> trail = new ArrayList<>();
        for (int i = 0; i < MAX_STEPS; i++) {
            String text = sr.perform(ScreenReader.NEXT);
            trail.add(text);
            // Stop once the reader wraps back to an element it already announced at the start.
            if (i > 5 && !text.isEmpty() && text.equals(trail.get(1))) {
                break;
            }
        }
        System.out.println("Traversal recorded " + trail.size() + " elements");
        System.out.println("Full spoken trail: " + trail);

        String joined = String.join(" | ", trail);
        assertTrue(trail.size() > 10, "screen reader reached too few elements");
        for (String expected : new String[] {
            "Favourites", "Orders", "Offers", "Apple", "Samsung", "Product\\(s\\) found", "iPhone 12", "799", "Add to cart"
        }) {
            assertTrue(has(joined, expected), "\"" + expected + "\" never announced. Trail: " + joined);
        }
    }
}
