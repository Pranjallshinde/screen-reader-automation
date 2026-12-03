# Screen reader automation: Java TestNG + BrowserStack (NVDA)

Screen reader automation for https://bstackdemo.com using Java 11, TestNG and Selenium, run through the
BrowserStack Java SDK (`browserstack.yml` + javaagent).

- Screen reader: NVDA on Windows 11 + Chrome (the grid currently rejects screen reader commands on macOS/VoiceOver).
- Commands are sent as `browserstack_executor` payloads (see `ScreenReader.java`):
  - enable / disable: `{"action":"screenReader","arguments":{"enable":"true"|"false"}}`
  - shortcut (returns the spoken text): `{"action":"screenReaderAction","arguments":{"command":"next_focusable_item"}}`
  - last spoken output: `{"action":"screenReaderSpokenDescription"}`
- `srAutomation: true` and `accessibility: true` are set in `browserstack.yml`. BrowserStack documents the Screen Reader
  scan report for the Node.js and C# SDKs, so for the Screen Reader > Automation report use the JavaScript Mocha project
  (`js-mocha/`) in this repo; this project shows in Automate and Accessibility "Automated tests".

## Setup
```bash
export BROWSERSTACK_USERNAME=<your username>
export BROWSERSTACK_ACCESS_KEY=<your access key>
mvn test
```

## Tests (`testng.xml` runs these three classes, in this order)
Each test runs in its own NVDA session, starts Chrome without a DevTools window or automation infobar, and gets its
own accessibility scan in Automate and Accessibility "Automated tests".
- **`PageNavigationTest`:** walks the home page with NVDA (`next_focusable_item`, the only supported traversal
  shortcut) and records what is read. The page's readable text (headings, product titles, prices, Add to cart) is made
  focusable in the test browser, because NVDA otherwise skips plain text. Capped at 30 elements.
- **`SignInTest`:** clicks Sign In, picks the first username and first password from the dropdowns, logs in and checks
  the site returns to the home page with "Logout" in the header.
- **`CheckoutFormTest`:** adds the first product, clicks Checkout, signs in, fills the shipping form with random details
  and has NVDA read the finished form once, from the first field to the Submit button. It asserts that each entered
  value was announced.

`ScreenReaderTest` (the original page traversal and alt text check) is still in the project but is no longer listed in
`testng.xml`, so it does not run.

### Waiting for each element to be read out
`ScreenReader.performAndWaitForFullRead(shortcut)` moves to the next element and waits until NVDA has finished the whole
sentence before the next move: at least 400 ms per spoken word, then until the spoken text has stayed the same for 3
checks in a row (at least 6s of silence), up to 30s per element. Because of this a run takes several minutes. If an
element still sounds cut off in the session video, raise `STABLE_CHECKS_REQUIRED` in `ScreenReader.java`.

## Spoken description CSV (for frameworks without the Screen Reader report)
BrowserStack's Screen Reader > Automation report is not available for Java, but the spoken description can still be
captured. The original `ScreenReaderTest` traversal (not listed in `testng.xml`, so it only writes the file when you add
it back to the suite) writes every step NVDA spoke to `target/spoken-output/spoken-description.csv`
(`step,shortcut,spoken_text`), using `SpokenCsv` in `src/test/java/com/browserstack/utils`. Attach it to your CI build
artifacts or open it in a spreadsheet for offline review. A real captured run (45 steps) is committed at
`sample-output/spoken-description.csv`. Example rows:

```
step,shortcut,spoken_text
2,"next_focusable_item","Favourites link"
8,"next_focusable_item","Vendors: heading level 4"
9,"next_focusable_item","Apple check box not checked"
```

## Notes
- Credentials come only from environment variables; nothing secret is committed.
