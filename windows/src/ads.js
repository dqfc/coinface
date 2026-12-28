// Bro Ads (https://bro-app-ads.adsmopaiv.workers.dev/llms.txt). This follows their web SDK, but is kept here
// so that the game never runs a script from the internet. The ad itself stays inside its own frame.
const ORIGIN = 'https://bro-app-ads.adsmopaiv.workers.dev';
const TIMEOUT_MS = 12000;
const CRASHES_PER_AD = 4;

let active = false;
let crashes = 0;

/** Resolves to true once a shown ad is closed, or false if no ad could play. Never rejects. */
export function showAd() {
  if (active) return Promise.resolve(false);
  active = true;
  return new Promise((resolve) => {
    const frame = document.createElement('iframe');
    frame.src = `${ORIGIN}/ad?type=any`;
    frame.allow = 'autoplay';
    frame.title = 'Ad';
    frame.className = 'ad';
    const finish = (played) => {
      clearTimeout(timer);
      removeEventListener('message', onMessage);
      frame.remove();
      active = false;
      window.focus();
      resolve(played);
    };
    const onMessage = (e) => {
      if (e.source !== frame.contentWindow || e.origin !== ORIGIN || e.data?.source !== 'bro-ads') return;
      if (e.data.event === 'shown') {
        clearTimeout(timer);
        frame.focus();
      }
      if (e.data.event === 'closed') finish(true);
      if (e.data.event === 'failed') finish(false);
    };
    const timer = setTimeout(() => finish(false), TIMEOUT_MS);
    addEventListener('message', onMessage);
    document.body.append(frame);
  });
}

export const adActive = () => active;

/** Counts a crash, and shows an ad after every few of them. */
export async function afterCrash() {
  crashes++;
  if (crashes < CRASHES_PER_AD) return;
  crashes = 0;
  await showAd();
}
