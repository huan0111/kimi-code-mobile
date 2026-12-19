const path = require('path');
const { pathToFileURL } = require('url');
const { chromium } = require('playwright');

const root = path.resolve(__dirname, '..');

(async () => {
  const browser = await chromium.launch({ headless: true });
  try {
    const page = await browser.newPage({ viewport: { width: 1024, height: 1024 }, deviceScaleFactor: 1 });
    await page.goto(pathToFileURL(path.join(root, 'artwork/phone.svg')).href);
    await page.screenshot({ path: path.join(root, 'artwork/phone-1024.png'), omitBackground: true });
  } finally {
    await browser.close();
  }
})();
