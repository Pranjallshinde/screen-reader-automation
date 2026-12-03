// Script 1: navigate the whole home page with the screen reader (NVDA, Windows 11 + Chrome).
// browserstack.yml has accessibility + srAutomation on, so the SDK records every spoken step and
// runs an accessibility scan for this test.
const { Builder, By, until } = require('selenium-webdriver');
const { expect } = require('chai');
const sr = require('../helpers/screenReader');

describe('1 - NVDA navigates the whole home page', function () {
  this.timeout(20 * 60 * 1000);
  let driver;

  before(async () => {
    driver = await new Builder().forBrowser('chrome').build();
    await driver.get('https://bstackdemo.com/');
    await driver.wait(until.elementLocated(By.css('.shelf-item')), 20000);
    await sr.enable(driver);
  });

  after(async () => {
    if (!driver) return;
    try {
      await sr.disable(driver);
    } finally {
      await driver.quit();
    }
  });

  it('walks header, vendor filters, products and footer and records what NVDA says', async () => {
    // next_focusable_item skips plain text, so make readable text focusable (test-side only).
    await driver.executeScript(
      'document.querySelectorAll("h3, h4, .shelf-item__title, .shelf-item__price, .shelf-item__buy-btn")' +
        '.forEach(function (e) { if (!e.hasAttribute("tabindex")) e.setAttribute("tabindex", "0"); });'
    );

    const trail = [];
    const MAX_STEPS = 60;
    for (let i = 0; i < MAX_STEPS; i++) {
      const text = await sr.perform(driver, 'next_focusable_item');
      trail.push(text);
      // Stop once the reader wraps back to an element it already announced at the start.
      if (i > 5 && text && text === trail[1]) break;
    }
    console.log(`Traversal recorded ${trail.length} elements`);
    console.log('Full spoken trail:', trail);

    const joined = trail.join(' | ');
    expect(trail.length, 'screen reader reached too few elements').to.be.greaterThan(10);
    ['Favourites', 'Orders', 'Offers', 'Apple', 'Samsung', 'Product\\(s\\) found', 'iPhone 12', '799', 'Add to cart'].forEach((name) => {
      expect(joined, `"${name}" never announced`).to.match(new RegExp(name, 'i'));
    });
  });
});
