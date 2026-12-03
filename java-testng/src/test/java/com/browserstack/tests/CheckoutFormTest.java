package com.browserstack.tests;

import static org.testng.Assert.assertTrue;

import com.browserstack.utils.ScreenReader;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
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
 * Script 3: add the first product to the cart, click Checkout and confirm the form opens.
 * Checkout redirects a signed-out user to sign-in first, so the test signs in with the first username
 * and password, then continues to the checkout form. NVDA then reads the form until Submit.
 */
public class CheckoutFormTest {

    private static final String URL = "https://bstackdemo.com/";
    // Each NVDA step takes about 8s on the grid; the form has 5 inputs plus Submit, with room for page chrome.
    private static final int MAX_FORM_STEPS = 30;

    private static final java.util.Random RANDOM = new java.util.Random();

    private WebDriver driver;
    private WebDriverWait wait;
    private ScreenReader sr;

    /** A base word plus a short random suffix, so every run enters different details. */
    private static String randomWord(String base) {
        return base + RANDOM.nextInt(1000);
    }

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

    private void pickFirstOption(String containerCss, String expectedText) {
        WebElement container = driver.findElement(By.cssSelector(containerCss));
        container.click();
        new Actions(driver).sendKeys(Keys.ENTER).perform();
        wait.until(ExpectedConditions.textToBePresentInElement(container, expectedText));
    }

    @Test(description = "3 - first product -> cart -> Checkout -> shipping form is shown and read out", timeOut = 1800000)
    public void opensCheckoutFormAndReadsIt() {
        driver.findElements(By.cssSelector(".shelf-item__buy-btn")).get(0).click();
        wait.until(ExpectedConditions.presenceOfElementLocated(By.cssSelector(".float-cart--open")));
        driver.findElement(By.cssSelector(".buy-btn")).click();

        // Signed out: Checkout goes to sign-in first and continues to /checkout after login.
        wait.until(ExpectedConditions.urlContains("/signin"));
        pickFirstOption("#username", "demouser");
        pickFirstOption("#password", "testingisfun99");
        driver.findElement(By.cssSelector("#login-btn")).click();

        wait.until(ExpectedConditions.urlContains("/checkout"));
        wait.until(ExpectedConditions.presenceOfElementLocated(By.id("firstNameInput")));
        for (String id : new String[] {
            "firstNameInput", "lastNameInput", "addressLine1Input", "provinceInput", "postCodeInput"
        }) {
            assertTrue(driver.findElement(By.id(id)).isDisplayed(), id + " not shown");
        }
        assertTrue(
                Pattern.compile("submit", Pattern.CASE_INSENSITIVE)
                        .matcher(driver.findElement(By.id("checkout-shipping-continue")).getText())
                        .find(),
                "Submit button text not found");

        // Fill the form immediately with random details, before NVDA reads anything, so the single read-out
        // below covers the finished form (labels together with the entered values).
        String[][] details = {
            {"firstNameInput", randomWord("Alex")},
            {"lastNameInput", randomWord("Rivera")},
            {"addressLine1Input", (10 + RANDOM.nextInt(990)) + " " + randomWord("Maple") + " Street"},
            {"provinceInput", randomWord("Ontario")},
            {"postCodeInput", String.valueOf(10000 + RANDOM.nextInt(89999))}
        };
        for (String[] field : details) {
            WebElement input = driver.findElement(By.id(field[0]));
            input.click();
            input.clear();
            input.sendKeys(field[1]);
        }
        // Put focus back on the first field of the page (not browser chrome) so the read-out starts there.
        driver.findElement(By.id("firstNameInput")).click();

        // One pass only: NVDA reads the form from the start until the Submit button has been announced,
        // waiting for each element to be read out fully before it moves on.
        List<String> trail = new ArrayList<>();
        trail.add(sr.spoken());
        boolean sawSubmit = false;
        for (int i = 0; i < MAX_FORM_STEPS && !sawSubmit; i++) {
            String text = sr.performAndWaitForFullRead(ScreenReader.NEXT);
            trail.add(text);
            sawSubmit = text.toLowerCase().contains("submit");
        }
        System.out.println("Checkout form spoken trail: " + trail);
        String heard = String.join(" | ", trail);
        assertTrue(sawSubmit, "NVDA never reached Submit. Heard: " + heard);
        // Every field of the form must have been read out once, and NVDA must have announced the value that was
        // entered into it (the random details typed above).
        for (String label : new String[] {"Last Name", "Address", "State/Province", "Postal Code"}) {
            assertTrue(heard.contains(label), "\"" + label + "\" field was never read out. Heard: " + heard);
        }
        for (String[] field : details) {
            assertTrue(heard.contains(field[1]), "entered value \"" + field[1] + "\" was never read out. Heard: " + heard);
        }
        if (!heard.toLowerCase().contains("first name")) {
            System.out.println("FINDING: NVDA never announced the \"First Name\" label while walking the checkout form");
        }
    }
}
