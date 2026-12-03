// Script 2: open the site, click Sign In, pick the first username and first password from the
// dropdowns, log in and confirm the site returns to the home page. The SDK scans the page for this test.
const { Builder, By, until } = require('selenium-webdriver');
const { expect } = require('chai');
const sr = require('../helpers/screenReader');

describe('2 - Sign in with the first username and password', function () {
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

  // react-select: clicking the visible control opens the menu, the first option is focused, Enter selects it.
  async function pickFirstOption(containerId, expectedText) {
    const container = await driver.findElement(By.css(containerId));
    await container.click();
    await driver.actions().sendKeys('\uE007').perform(); // Enter
    await driver.wait(until.elementTextContains(container, expectedText), 10000);
  }

  it('Sign In -> first username + first password -> back on the home page', async () => {
    await driver.findElement(By.css('#signin')).click();
    await driver.wait(until.urlContains('/signin'), 20000);
    await driver.wait(until.elementLocated(By.css('#login-btn')), 15000);

    await pickFirstOption('#username', 'demouser');
    await pickFirstOption('#password', 'testingisfun99');
    await driver.findElement(By.css('#login-btn')).click();

    // Logged in without a pending checkout: the site returns to the home page (?signin=true).
    await driver.wait(until.urlContains('signin=true'), 30000);
    await driver.wait(until.elementLocated(By.css('.shelf-item')), 20000);
    expect(await driver.getCurrentUrl()).to.not.contain('/signin?');
    // Logged in: the header control that said "Sign In" now says "Logout".
    const header = await driver.findElement(By.css('#signin')).getText();
    expect(header).to.match(/logout/i);
  });
});
