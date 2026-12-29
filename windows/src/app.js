import '@material/web/button/filled-button.js';
import '@material/web/button/filled-tonal-button.js';
import '@material/web/button/text-button.js';
import '@material/web/progress/linear-progress.js';
import '@material/web/switch/switch.js';
import './app.css';
import policy from '../../PRIVACY.md';
import { afterCrash, adActive, showAd } from './ads.js';
import { Game } from './game.js';
import * as music from './music.js';
import * as store from './store.js';

const screen = document.getElementById('screen');
const snackbar = document.getElementById('snackbar');

let leave = () => {}; // stops whatever the current screen is running
let back = null; // where Back and Esc go
let snackbarTimer = 0;

/** Makes an element: el('p', { className: 'x' }, 'text', child). */
function el(tag, props = {}, ...children) {
  const node = Object.assign(document.createElement(tag), props);
  node.append(...children);
  return node;
}

const button = (kind, text, onclick, props) => el(`md-${kind}-button`, { onclick, ...props }, text);

function say(text) {
  snackbar.textContent = text;
  snackbar.classList.add('open');
  clearTimeout(snackbarTimer);
  snackbarTimer = setTimeout(() => snackbar.classList.remove('open'), 4000);
}

function show(name, { parent = null, sound = 'menu', onLeave = () => {} }, ...children) {
  leave();
  leave = onLeave;
  back = parent;
  screen.className = name;
  screen.replaceChildren(...children);
  screen.scrollTop = 0;
  music.play(sound);
}

const backButton = () => button('filled-tonal', 'Back', () => back?.(), { className: 'back' });
const coinCount = () =>
  el('div', { className: 'coins' }, el('img', { src: 'assets/coin.png', alt: '' }), el('span', {}, String(store.coins())));
const topBar = (title, ...extra) => el('header', {}, backButton(), el('h1', {}, title), ...extra);

/** Plays an ad with the music off. */
async function watchAd() {
  music.play(null);
  const played = await showAd();
  music.play('menu');
  return played;
}

function menu() {
  show('menu', {},
    coinCount(),
    el('img', { className: 'hero', src: store.picture(store.equipped()), alt: '' }),
    el('h1', {}, 'Mr.CoinFace App'),
    button('filled', 'Play', fly),
    button('filled-tonal', 'Badog', badog),
    button('filled-tonal', 'Shop', shop),
    button('filled-tonal', 'Settings', settings),
    button('text', 'Privacy policy', privacy),
    button('filled-tonal', 'COIN', coin),
  );
}

function badog() {
  const face = el('img', { className: 'face', src: store.picture(store.equipped()), alt: '', draggable: false });
  const area = el('div', { className: 'area' }, face);
  face.onpointerdown = () => {
    face.style.left = Math.random() * (area.clientWidth - face.offsetWidth) + 'px';
    face.style.top = Math.random() * (area.clientHeight - face.offsetHeight) + 'px';
    face.style.translate = 'none';
  };
  show('badog', { parent: menu }, area, backButton());
}

function coin() {
  show('coin', { parent: menu }, el('img', { src: store.picture(store.equipped()), alt: '' }), backButton());
}

function shop() {
  const list = el('div', { className: 'icons' });
  const refresh = () => list.replaceChildren(...store.ICONS.map(card));

  function card(icon) {
    const unlocked = store.isUnlocked(icon);
    const watched = store.adsWatched(icon);
    const current = icon === store.equipped();
    return el('article', { className: current ? 'card current' : 'card' },
      el('img', { src: store.picture(icon), alt: '' }),
      el('h2', {}, icon.name),
      el('p', { style: `color:${icon.color}` }, icon.rarity),
      unlocked
        ? button('filled-tonal', current ? 'Equipped' : 'Equip', () => { store.equip(icon); refresh(); }, { disabled: current })
        : button('filled', `Watch ad ${watched}/${icon.price}`, () => buy(icon)),
      el('md-linear-progress', { value: unlocked ? 1 : watched / icon.price, ariaLabel: `${icon.name} progress` }),
    );
  }

  async function buy(icon) {
    if (adActive()) return;
    if (!(await watchAd())) say("The ad couldn't play, so it didn't count. Please try again.");
    else if (store.addAd(icon)) say(`${icon.name} unlocked!`);
    refresh();
  }

  refresh();
  show('shop', { parent: menu }, topBar('Shop'), list);
}

/** Shows PRIVACY.md. Its links become plain text, because the app must not link to GitHub. */
function privacy() {
  const blocks = policy.replaceAll('\r', '').trim().split(/\n{2,}/).map((block) => {
    const text = block.replaceAll('\n', ' ').replace(/\[(.+?)]\(.+?\)/g, '$1');
    if (text.startsWith('## ')) return el('h2', {}, text.slice(3));
    if (text.startsWith('# ')) return el('h2', { className: 'title' }, text.slice(2));
    // Every second piece was between ** marks.
    return el('p', {}, ...text.split('**').map((piece, i) => (i % 2 ? el('b', {}, piece) : piece)));
  });
  show('privacy', { parent: menu }, topBar('Privacy policy'), el('article', {}, ...blocks));
}

function settings() {
  const toggle = el('md-switch', { selected: store.musicOn(), icons: true, ariaLabel: 'Music' });
  toggle.addEventListener('change', () => {
    store.setMusicOn(toggle.selected);
    music.play('menu');
  });

  /** Coins only change once the ad has played, so a failed ad costs nothing. */
  const watch = async (amount) => {
    if (adActive()) return;
    if (await watchAd()) store.addCoins(amount);
    else say("The ad couldn't play. Please try again.");
    settings();
  };

  show('settings', { parent: menu },
    topBar('Settings', coinCount()),
    el('section', {},
      el('label', { className: 'row' }, 'Music', toggle),
      button('filled', 'Watch ad', () => watch(1)),
      ...(store.coins() >= store.AD_PRICE ? [button('filled-tonal', 'AD', () => watch(-store.AD_PRICE))] : []),
    ),
  );
}

function fly() {
  const game = new Game();
  const canvas = el('canvas');
  const draw = canvas.getContext('2d');
  const face = el('img', { src: store.picture(store.equipped()) });
  const pipe = el('img', { src: 'assets/pipe.jpg' });
  let last = 0;
  let frame = 0;
  let paused = false;

  function paint() {
    const { width, height, birdSize, birdX, birdY } = game;
    draw.clearRect(0, 0, width, height);
    if (pipe.complete) {
      for (const p of game.pipes) {
        for (const part of game.parts(p)) if (part.h > 0) draw.drawImage(pipe, part.x, part.y, part.w, part.h);
      }
    }
    draw.save();
    draw.translate(birdX + birdSize / 2, birdY + birdSize / 2);
    draw.rotate((game.angle * Math.PI) / 180);
    if (face.complete) draw.drawImage(face, -birdSize / 2, -birdSize / 2, birdSize, birdSize);
    draw.restore();
    if (game.started) {
      const size = Math.min(width, height) * 0.16;
      draw.font = `700 ${size}px Roboto, sans-serif`;
      draw.textAlign = 'center';
      draw.lineJoin = 'round';
      draw.lineWidth = size * 0.1;
      draw.strokeStyle = '#000';
      draw.fillStyle = '#fff';
      draw.strokeText(game.score, width / 2, height * 0.18);
      draw.fillText(game.score, width / 2, height * 0.18);
    }
  }

  function tick(now) {
    // Pausing drops the time that passed, so the game goes on from the same spot.
    if (!paused) game.update(last ? Math.min((now - last) / 1000, 0.05) : 0);
    last = now;
    paint();
    if (game.crashed) over();
    else frame = requestAnimationFrame(tick);
  }

  async function over() {
    music.play(null);
    stop();
    back = null;
    await afterCrash();
    score(game.score);
  }

  const onKey = (e) => {
    if ((e.code !== 'Space' && e.code !== 'ArrowUp') || e.repeat) return;
    e.preventDefault();
    game.flap();
  };
  const onBlur = () => { paused = true; };
  const onFocus = () => { paused = false; };
  const onHide = () => { paused = document.hidden; }; // iPhones don't always send blur and focus
  const fit = () => {
    if (game.width === canvas.clientWidth && game.height === canvas.clientHeight) return;
    const scale = devicePixelRatio;
    canvas.width = Math.round(canvas.clientWidth * scale);
    canvas.height = Math.round(canvas.clientHeight * scale);
    draw.setTransform(scale, 0, 0, scale, 0, 0);
    game.resize(canvas.clientWidth, canvas.clientHeight);
  };
  const sizes = new ResizeObserver(fit);

  function stop() {
    cancelAnimationFrame(frame);
    sizes.disconnect();
    removeEventListener('keydown', onKey);
    removeEventListener('blur', onBlur);
    removeEventListener('focus', onFocus);
    document.removeEventListener('visibilitychange', onHide);
  }

  canvas.onpointerdown = () => game.flap();
  addEventListener('keydown', onKey);
  addEventListener('blur', onBlur);
  addEventListener('focus', onFocus);
  document.addEventListener('visibilitychange', onHide);
  show('fly', { parent: menu, sound: 'game', onLeave: stop }, canvas, backButton());
  fit(); // now, because fitting later would restart the game and lose a quick first flap
  sizes.observe(canvas);
  frame = requestAnimationFrame(tick);
}

function score(points) {
  const share = async () => {
    const text = `I just scored ${points} on the Mr.CoinFace App. #BadogTime #MrCoinFace #WhatsApp`;
    const sheet = globalThis.webkit?.messageHandlers?.share; // only in the iOS app
    if (sheet) return sheet.postMessage(text);
    await navigator.clipboard.writeText(text);
    say('Copied. Paste it anywhere to share.');
  };
  show('score', { parent: menu, sound: null },
    el('p', { className: 'points' }, String(points)),
    button('filled', 'Share', share),
    backButton(),
  );
}

addEventListener('keydown', (e) => {
  if (e.key === 'Escape' && !adActive()) back?.();
});
addEventListener('contextmenu', (e) => e.preventDefault());

document.fonts.load('700 20px Roboto'); // the canvas can't ask for it itself
menu();
