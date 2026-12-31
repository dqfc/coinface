// Background music, which picks up where it stopped.
import { musicOn } from './store.js';

const VOLUME = 0.5;
const MENU_SECONDS = 10; // The menu music repeats exactly every 10 seconds. The file runs slightly longer.

// On iPhones: follow the silent switch, and don't stop the player's own music.
if (navigator.audioSession) navigator.audioSession.type = 'ambient';

const context = new AudioContext();
const volume = new GainNode(context, { gain: VOLUME });
volume.connect(context.destination);

let wanted = null; // 'menu', 'game' or null
let menuSound = null;
let menuSource = null;
let menuStarted = 0;
let menuOffset = 0;

const tracks = ['bgm1', 'bgm2', 'bgm3'];
let track = 0;
const player = new Audio(`assets/${tracks[track]}.${GAME_TYPE}`);
player.volume = VOLUME;
player.addEventListener('ended', () => {
  track = (track + 1) % tracks.length;
  player.src = `assets/${tracks[track]}.${GAME_TYPE}`;
  if (wanted === 'game') player.play().catch(console.warn);
});

async function startMenu() {
  menuSound ??= fetch(`assets/menu.${MENU_TYPE}`).then((r) => r.arrayBuffer()).then((data) => context.decodeAudioData(data));
  const buffer = await menuSound;
  if (wanted !== 'menu' || menuSource) return;
  menuSource = new AudioBufferSourceNode(context, { buffer, loop: true, loopStart: 0, loopEnd: MENU_SECONDS });
  menuSource.connect(volume);
  menuSource.start(0, menuOffset);
  menuStarted = context.currentTime;
}

/** Plays 'menu' or 'game' music, or nothing. Asking for what is already playing changes nothing. */
export function play(kind) {
  const next = musicOn() ? kind : null;
  if (next === wanted) return;
  wanted = next;
  if (next !== 'menu' && menuSource) {
    menuOffset = (menuOffset + context.currentTime - menuStarted) % MENU_SECONDS;
    menuSource.stop();
    menuSource = null;
  }
  if (next !== 'game') player.pause();
  if (next === 'menu') startMenu().catch(console.warn);
  if (next === 'game') player.play().catch(console.warn);
}

// iPhones stop all sound while the app is in the background, and during calls. Browsers wait for the first tap or key.
function wake() {
  if (document.hidden) return;
  if (context.state !== 'running') context.resume().catch(console.warn);
  if (wanted === 'game' && player.paused) player.play().catch(console.warn);
}
document.addEventListener('visibilitychange', () => {
  if (!document.hidden) return wake();
  // A browser would keep playing in a tab nobody sees.
  if (TARGET === 'web') {
    context.suspend().catch(console.warn);
    player.pause();
  }
});
addEventListener('pointerup', wake);
addEventListener('keydown', wake);

export const playing = () => ({ kind: wanted, menu: menuSource !== null, game: !player.paused });
