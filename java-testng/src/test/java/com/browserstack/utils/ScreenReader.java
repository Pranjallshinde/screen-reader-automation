package com.browserstack.utils;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;

/** Thin wrapper around the BrowserStack screen reader executor commands (NVDA / VoiceOver). */
public class ScreenReader {

    public static final String NEXT = "next_focusable_item";
    public static final String PREVIOUS = "previous_focusable_item";
    public static final String ACTIVATE = "activate";

    public static class NavResult {
        public final boolean found;
        public final List<String> trail;

        NavResult(boolean found, List<String> trail) {
            this.found = found;
            this.trail = trail;
        }
    }

    private final JavascriptExecutor js;

    public ScreenReader(WebDriver driver) {
        this.js = (JavascriptExecutor) driver;
    }

    public void enable() {
        js.executeScript("browserstack_executor: {\"action\": \"screenReader\", \"arguments\": {\"enable\": \"true\"}}");
    }

    public void disable() {
        js.executeScript("browserstack_executor: {\"action\": \"screenReader\", \"arguments\": {\"enable\": \"false\"}}");
    }

    /** Presses a screen reader shortcut and returns the text NVDA spoke for it. */
    public String perform(String shortcut) {
        Object out = js.executeScript(
                "browserstack_executor: {\"action\": \"screenReaderAction\", \"arguments\": {\"command\": \""
                        + shortcut + "\"}}");
        return out == null ? "" : out.toString();
    }

    public String spoken() {
        Object out = js.executeScript("browserstack_executor: {\"action\": \"screenReaderSpokenDescription\"}");
        return out == null ? "" : out.toString();
    }

    /** Seconds of silence (spoken text unchanged) that count as "NVDA has finished the whole sentence". */
    private static final int STABLE_CHECKS_REQUIRED = 3;
    private static final long CHECK_INTERVAL_MS = 2000;
    private static final long MAX_WAIT_MS = 30000;
    private static final long WORDS_PER_SECOND_PAUSE_MS = 400;

    /**
     * Moves to the next element and waits until NVDA has finished reading it out completely: the wait lasts at
     * least as long as the text needs to be spoken (about 400 ms per word), and then until the spoken text has
     * stayed the same for {@value #STABLE_CHECKS_REQUIRED} checks in a row, so the next move never cuts a
     * sentence off halfway.
     */
    public String performAndWaitForFullRead(String shortcut) {
        String text = perform(shortcut);
        long start = System.currentTimeMillis();
        int stable = 0;
        while (System.currentTimeMillis() - start < MAX_WAIT_MS) {
            long speakingTime = words(text) * WORDS_PER_SECOND_PAUSE_MS;
            pause(Math.max(CHECK_INTERVAL_MS, speakingTime));
            String latest = spoken();
            if (latest.isEmpty() || latest.equals(text)) {
                stable++;
                if (stable >= STABLE_CHECKS_REQUIRED) {
                    break;
                }
            } else {
                text = latest;
                stable = 0;
            }
        }
        return text;
    }

    private static int words(String text) {
        String trimmed = text == null ? "" : text.trim();
        return trimmed.isEmpty() ? 0 : trimmed.split("\\s+").length;
    }

    private static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Presses "next" until the spoken output matches, or maxSteps is reached. */
    public NavResult navigateUntil(Predicate<String> matcher, int maxSteps) {
        List<String> trail = new ArrayList<>();
        for (int i = 0; i < maxSteps; i++) {
            String text = perform(NEXT);
            trail.add(text);
            if (matcher.test(text)) {
                return new NavResult(true, trail);
            }
        }
        return new NavResult(false, trail);
    }
}
