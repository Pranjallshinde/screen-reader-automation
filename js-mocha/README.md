# Screen reader automation: Mocha + BrowserStack (NVDA)

Screen reader automation for https://bstackdemo.com using Mocha and selenium-webdriver, run through the
BrowserStack Node SDK so results appear in the Accessibility Testing dashboard (Screen Reader > Automation).

- Screen reader: NVDA on Windows 11 + Chrome (the grid currently rejects screen reader commands on macOS/VoiceOver).
- The tests use the SDK's driver methods (`enableScreenReader`, `performScreenReaderAction`, `getSpokenDescription`,
  `disableScreenReader`). Raw `browserstack_executor` payloads bypass the SDK and are not reported.

## Setup
```bash
export BROWSERSTACK_USERNAME=<your username>
export BROWSERSTACK_ACCESS_KEY=<your access key>
npm install
npm test        # browserstack-node-sdk mocha
```

## Tests (`test/specs/`)
Each spec runs in its own NVDA session and gets its own accessibility scan on the dashboard.
- **`01-page-navigation.spec.js`:** walks the home page with NVDA (`next_focusable_item`, the only supported traversal
  shortcut) and records what is read (header links, vendor filters, products, prices, Add to cart). The page's readable
  text is made focusable in the test browser, because NVDA otherwise skips plain text. Capped at 60 steps (about 8s per
  step on the grid).
- **`02-sign-in.spec.js`:** clicks Sign In, picks the first username and first password from the dropdowns, logs in and
  checks the site returns to the home page with "Logout" in the header.
- **`03-checkout-form.spec.js`:** adds the first product, clicks Checkout, signs in, and has NVDA read the shipping form
  until the Submit button. NVDA currently skips the "First Name" field in this walk, which the test logs as a finding.

Run all three in one build:
```bash
npx browserstack-node-sdk mocha test/specs/01-page-navigation.spec.js test/specs/02-sign-in.spec.js test/specs/03-checkout-form.spec.js --timeout 900000 --retries 0
```

## Notes
- `projectName` and `buildName` in `browserstack.yml` must stay fixed across runs (Accessibility "Automated tests").
- Credentials come only from environment variables; nothing secret is committed.
