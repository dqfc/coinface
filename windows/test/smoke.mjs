// Opens the real app and uses every screen, including one real ad. Pass the installed .exe to test that instead.
//   node test/smoke.mjs [path to exe]     HEADLESS=1 opens no window (Linux only)
import assert from 'node:assert/strict';
import { mkdirSync, mkdtempSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { _electron } from 'playwright-core';

const exe = process.argv[2];
const shots = new URL('../out/shots/', import.meta.url).pathname.replace(/^\/([A-Za-z]:)/, '$1');
mkdirSync(shots, { recursive: true });
const args = [`--user-data-dir=${mkdtempSync(join(tmpdir(), 'coinface-'))}`];
if (process.env.HEADLESS) args.push('--ozone-platform=headless', '--mute-audio', '--disable-gpu');
if (!exe) args.unshift('.');

const app = await _electron.launch({ executablePath: exe, args });
const page = await app.firstWindow();
const problems = [];
page.on('pageerror', (e) => problems.push(e.message));
page.on('console', (m) => { if (['error', 'warning'].includes(m.type())) problems.push(`${m.text()} ${m.location().url}`); });
page.setDefaultTimeout(15000);
// Links must reach the browser, but the test shouldn't really open one.
await app.evaluate(({ shell }) => { globalThis.opened = []; shell.openExternal = async (url) => { globalThis.opened.push(url); }; });

// Off-screen windows start tiny, so give it the size players see.
await app.evaluate(({ BrowserWindow }) => BrowserWindow.getAllWindows()[0].setContentSize(1000, 720));

const button = (text) => page.getByRole('button', { name: text, exact: true });
const picture = (name) => page.screenshot({ path: join(shots, name + '.png') });
const saved = (key) => page.evaluate((k) => localStorage.getItem(k), key);
const step = async (name, run) => { await run(); console.log('PASS', name); };

/** Waits for the ad to finish its 5 seconds, then closes it the way a player would. */
async function closeAd() {
  await page.locator('iframe.ad').waitFor();
  const frame = page.frames().find((f) => f.url().includes('/ad?')) ?? page.frames().at(-1);
  const close = frame.getByRole('button', { name: /close/i });
  await close.waitFor({ state: 'visible' });
  await picture('ad');
  await close.click();
  await page.locator('iframe.ad').waitFor({ state: 'detached' });
}

try {
  await step('menu', async () => {
    await button('Play').waitFor();
    await page.evaluate(() => document.fonts.ready);
    await picture('menu');
    for (const name of ['Badog', 'Shop', 'Settings', 'Privacy policy', 'COIN']) assert.ok(await button(name).isVisible(), name);
  });
  await step('privacy policy opens in the app, without links', async () => {
    await button('Privacy policy').click();
    const text = await page.locator('.privacy article').innerText();
    assert.match(text, /^Privacy Policy for Mr\.CoinFace App/);
    assert.match(text, /don't include personal information\.$/);
    assert.doesNotMatch(text, /http|\*\*|\]\(|#/);
    assert.equal(await page.locator('.privacy a').count(), 0);
    assert.deepEqual(await app.evaluate(() => globalThis.opened), []);
    await picture('privacy');
    await button('Back').click();
  });
  await step('badog face jumps', async () => {
    await button('Badog').click();
    const face = page.locator('.face');
    const before = await face.boundingBox();
    await face.click();
    assert.notDeepEqual(await face.boundingBox(), before);
    await picture('badog');
    await page.keyboard.press('Escape');
  });
  await step('coin', async () => {
    await button('COIN').click();
    await picture('coin');
    await button('Back').click();
  });
  await step('settings', async () => {
    await button('Settings').click();
    await page.getByRole('switch').click();
    assert.equal(await saved('music'), 'off');
    await page.getByRole('switch').click();
    assert.equal(await saved('music'), 'on');
    await picture('settings');
    await page.evaluate(() => localStorage.setItem('coins', '10'));
    await button('Back').click();
    await button('Settings').click();
    await button('AD').waitFor();
    await page.evaluate(() => localStorage.setItem('coins', '0'));
    await button('Back').click();
  });
  await step('shop: a watched ad unlocks and equips an icon', async () => {
    await button('Shop').click();
    assert.equal(await page.locator('.card').count(), 11);
    const [bar, back] = [await page.locator('header').boundingBox(), await button('Back').boundingBox()];
    assert.ok(back.width < bar.width / 2, 'Back button fills the bar');
    await picture('shop');
    await button('Watch ad 0/1').click();
    await closeAd();
    await button('Equipped').waitFor();
    assert.equal(await saved('icon'), 'DOOR');
    await button('Back').click();
  });
  await step('settings: a watched ad gives a coin', async () => {
    await button('Settings').click();
    await button('Watch ad').click();
    await closeAd();
    await page.waitForFunction(() => localStorage.getItem('coins') === '1');
    await button('Back').click();
  });
  await step('flying game, and an ad after the 4th crash', async () => {
    for (let round = 1; round <= 4; round++) {
      // Flaps in the same instant the game opens, which must not get lost.
      await button('Play').evaluate((play) => {
        play.click();
        dispatchEvent(new KeyboardEvent('keydown', { code: 'Space' }));
      });
      await page.waitForTimeout(350);
      if (round === 1) await picture('fly');
      if (round === 4) await closeAd();
      await button('Share').waitFor();
      if (round === 1) {
        await button('Share').click();
        await page.getByText('Copied.').waitFor();
        const copied = await app.evaluate(({ clipboard }) => clipboard.readText());
        assert.match(copied, /^I just scored 0 on the Mr\.CoinFace App/);
        await picture('score');
      }
      await button('Back').click();
    }
  });
  await step('no ad when offline, and the game goes on', async () => {
    await page.context().setOffline(true);
    await button('Settings').click();
    await button('Watch ad').click();
    await page.getByText("The ad couldn't play.").waitFor({ timeout: 20000 });
    assert.equal(await saved('coins'), '1');
  });
  const own = problems.filter((p) => !/bro-app-ads|ERR_INTERNET_DISCONNECTED/.test(p));
  assert.deepEqual(own, [], 'errors in the app');
  console.log('ALL PASSED');
} catch (e) {
  await picture('failure').catch(() => {});
  console.error('Messages:', problems);
  throw e;
} finally {
  await app.close();
}
